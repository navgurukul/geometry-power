package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.min

/**
 * Beads on a pane of glass, seen by an eye that can be lowered to its edge ([low] from 0 to 1). The row then points away from the eye and is
 * squashed to about an eighth, while whatever sticks out sideways keeps its size: a bend of 1.5° shows as 11°. Nothing is faked, only looked at from elsewhere.
 */
internal class Pane(size: Size, dp: Float, deg: Double, private val low: Float) { private val e = ramp(low, 0f, 1f)
    // The row turns the short way until it points away from the eye.
    private val away = if (deg % 360 < 180) 90.0 else 270.0; private val way = deg % 360 + (away - deg % 360) * e; val u = ray(way); val n = u.left
    val long = min(300 * dp, min(size.width, size.height) - 72 * dp).coerceAtLeast(200 * dp); val squash = 1 - 0.87f * low; val near = 1 + 2.7f * low; private val mid = Offset(size.width / 2, size.height / 2)
    fun at(t: Double, off: Double) = mid + u * ((t - 0.5) * long * squash * near) + n * (off * long * near)
    /** Where a finger touches, as a place beside the row at [t]. */
    fun off(t: Double, p: Offset): Double = ((p - at(t, 0.0)).dot(n) / (long * near)).toDouble()
    val turn get() = -way.toFloat() }

/** The pane itself, with the light on it. */
private fun DrawScope.glass(v: Pane) { val dp = density; val a = v.at(-0.09, 0.17); val b = v.at(1.09, 0.17); val c = v.at(1.09, -0.17); val e = v.at(-0.09, -0.17); fun plane(s: Offset) = shape { moveTo(a.x + s.x, a.y + s.y); lineTo(b.x + s.x, b.y + s.y); lineTo(c.x + s.x, c.y + s.y); lineTo(e.x + s.x, e.y + s.y); close() }
    drawPath(plane(Offset(3 * dp, 8 * dp)), Salt.shade.copy(alpha = 0.16f)); drawPath(plane(Offset.Zero), Brush.linearGradient(listOf(Color(0xFFF7FCFD), Color(0xFFDDECF0), Color(0xFFF2F9FA)), a, c))
    for (x in GLINTS) drawLine(Color.White.copy(alpha = 0.85f), v.at(x, 0.17), v.at(x + 0.12, -0.17), (if (x == 0.27) 2 else 5) * dp); drawPath(plane(Offset.Zero), Color(0xFF8FB2BD), style = Stroke(2 * dp, join = StrokeJoin.Round)) }
private val GLINTS = doubleArrayOf(0.18, 0.27, 0.72)
private fun DrawScope.bead(v: Pane, at: Offset, r: Float, c: Color) = rotate(v.turn, at) { val z = Size(2 * r * v.squash.coerceAtLeast(0.16f), 2 * r); val o = at - Offset(z.width / 2, z.height / 2); drawOval(Salt.shade, o + Offset(0f, 2 * density), z); drawOval(c, o, z); drawOval(Color.White.copy(alpha = 0.55f), at - Offset(z.width * 0.3f, z.height * 0.34f), Size(z.width * 0.3f, z.height * 0.3f)) }

@Composable
internal fun Beads(at: List<Double>, off: List<Double>, deg: Double, low: Float, size: Size, pick: Int = -2, out: Int? = null, loose: Int = -1, letters: (Int) -> Char = { 'A' + it }, thread: Float = 0f, onLoose: ((Double) -> Unit)? = null, onLoosed: () -> Unit = {}, onTap: ((Int) -> Unit)? = null) { val set = rememberGeo(); val dp = LocalDensity.current.density; val v = Pane(size, dp, deg, low); val b = at.indices.map { v.at(at[it], off[it]) }
    Canvas(Modifier.fillMaxSize().testTag("beads").semantics { shows(off); contentDescription = "${at.size} beads in a pane of glass" + if (low > 0.85f) ", seen along the row" else "" }.finger(onDown = { p -> if (onLoose != null) (p - b[loose]).getDistance() < 60 * dp || low > 0.5f && abs((p - b[loose]).dot(v.u)) < 60 * dp else onTap != null }, onMove = { _, by -> onLoose?.invoke(off[loose] + by.dot(v.n) / (v.long * v.near)) },
        onUp = { p, _ -> if (onLoose != null) onLoosed() else b.indices.minBy { (b[it] - p).getDistance() }.let { if ((b[it] - p).getDistance() < 34 * dp) onTap?.invoke(it) } })) {
        glass(v)
        // A tight thread from the first bead to the last, pulled only once the eye has judged: joined from bead to bead it would give the bend away.
        if (thread > 0f) thin(b.first(), mix(b.first(), b.last(), thread), Salt.red, 2.4f * dp)
        val r = 5.2f * dp * v.near; for (i in b.indices) { bead(v, b[i], r, if (i == loose) Salt.sun else if (out != null && i == out) Salt.red else Salt.blue)
            if (i == loose) drawCircle(Salt.sunDark, r + 7 * dp, b[i], style = Stroke(2.5f * dp)); if (i == pick || i == out) drawCircle(if (i == out) Salt.red else Salt.ink, r + 8 * dp, b[i], style = Stroke(3 * dp))
            // All letters stand on one side, so that none of them gives a bead away. Only the bead that is shown to be out has its letter further out, off the thread.
            val side = if (i == out && off[i] != 0.0) (if (off[i] > 0) 1f else -1f) else if (loose < 0 && off.any { it > 0 }) -1f else 1f; plate(set, "${letters(i)}", b[i] + v.n * (side * (r + (if (i == loose || i == out || i == pick) 27 else 17) * dp + (if (low > 0.5f && i % 2 == 1) 32 * dp * ramp(low, 0.5f, 0.95f) else 0f))), 14f, ground = Color.White.copy(alpha = 0.85f)) } }
    if (onTap != null) Here { for (i in b.indices) Hush("Bead ${letters(i)}", b[i]) { onTap(i) } } }

/** A row that goes on under a cloth: which bead beyond is in it? Eyes are poor at this, because the cloth makes a slanted row seem to jump. Lowered to the glass, the eye sees which bead stands behind A and B. */
@Composable
private fun Under(stage: Stage, p: Covered, onNext: () -> Unit) { val set = rememberGeo(); val sounds = LocalSounds.current; val dp = LocalDensity.current.density; val deg = remember { slant(stage.pose(), stage.rng) }; var pick by remember { mutableIntStateOf(-1) }; var low by remember { mutableFloatStateOf(0f) }; var saw by remember { mutableStateOf(false) }; val who = p.letter(p.who); val middle = remember { p.off.drop(2).sorted()[1] }
    if (low > 0.92f && !saw && pick >= 0) saw = true
    fun choose(i: Int) { if (pick >= 0) return; pick = i; sounds.pop() }
    val say = when { pick < 0 -> "Row AB runs on under the cloth. Which of P, Q and R is 'in' it?"; !saw -> "Now lower your eye to the glass, and look 'along' A and B."; pick == p.who -> "Yes, $who. From low down you see it 'in a row' with A and B."; else -> "From above ${p.letter(pick)} looked right. But $who is 'in a row' with A and B." }
    Place(say, null, Land.TABLE, pad = { if (pick < 0) Bar { for (i in 2..4) Tag("${p.letter(i)}", modifier = Modifier.widthIn(min = 72.dp), size = 20f) { choose(i) } } else { Slide("eye", "Lower your eye", low, thumb = { eye(it, Offset(0f, -1f), 11.dp.toPx()) }) { low = it }; Go("Next", saw) { onNext() } } }) { size -> val v = Pane(size, dp, deg, low); val b = p.at.indices.map { v.at(p.at[it], p.off[it]) }
        Canvas(Modifier.fillMaxSize().testTag("covered").semantics { shows(p); contentDescription = "Beads A and B, then a cloth over the row, then beads P, Q and R" + if (saw) ". Seen along the row, $who is in a row with A and B" else "" }.finger(onDown = { pick < 0 }, onUp = { o, _ -> (2..4).minBy { (b[it] - o).getDistance() }.let { if ((b[it] - o).getDistance() < 40 * dp) choose(it) } })) {
            glass(v); val r = 5.2f * dp * v.near; val s = Covered.FROM; val e = Covered.TO
            for (i in b.indices) { bead(v, b[i], r, if (saw && i == p.who) Salt.sweet else Salt.blue); }
            // The cloth lies over the glass from edge to edge, with its stripes across the row, so that none of them points the way.
            fun strip(x: Double, y: Double, c: Color) { val q = v.at(x, 0.2); val f = v.at(y, 0.2); val g = v.at(y, -0.2); val h = v.at(x, -0.2); drawPath(shape { moveTo(q.x, q.y); lineTo(f.x, f.y); lineTo(g.x, g.y); lineTo(h.x, h.y); close() }, c) }
            strip(s, e, Color(0xFFC2336B)); for (x in STRIPES) strip(s + (e - s) * x, s + (e - s) * (x + 0.09), Color(0xFFF6C1D2)); strip(s, s + 0.012, Color(0xFF8E1F4C)); strip(e - 0.012, e, Color(0xFF8E1F4C))
            if (saw) thin(b[0], b[p.who], Salt.red, 2.4f * dp)
            if (pick >= 0) drawCircle(Salt.ink, r + 8 * dp, b[pick], style = Stroke(3 * dp))
            // Letters stand beside the row, outside the beads next to them; the middle one keeps clear of the bead with the ring.
            for (i in b.indices) { val side = if (i < 2 || p.off[i] > middle) 1 else if (p.off[i] < middle) -1 else if (pick >= 0 && p.off[pick] > middle) -1 else 1; plate(set, "${p.letter(i)}", b[i] + v.n * (side * (r + (if (i == pick) 27 else 17) * dp)), 14f, ground = Color.White.copy(alpha = 0.85f)) } }
        Here { if (pick < 0) for (i in 2..4) Hush("Bead ${p.letter(i)}", b[i]) { choose(i) } } } }
private val STRIPES = doubleArrayOf(0.14, 0.46, 0.78)

/** Way 4: is it in a row? Your eye guesses; then it goes down to the edge of the glass and sees. Last, set a bead yourself. Whoever has looked along a row before starts with one that goes on under a cloth. */
@Composable
internal fun EdgeEye(stage: Stage) { var beat by remember { mutableIntStateOf(0) }; val r = stage.rng
    val easy = stage.depth <= 1; val cloth = remember { Make.covered(r) }; val first = remember { Make.whoOut(r, 2, 4) }; val second = remember { if (easy) Make.whoOut(r, 0, 4) else Make.whoOut(r, r.nextInt(2), 5) }; val third = remember { Make.whoOut(r, if (stage.level() > 0.5) 1 else 2, if (easy) 5 else 6) }
    when (beat) { 0 -> if (easy) Guess(stage, first, "Four beads on glass. Are they 'in a row'?", true) { beat = 1 } else Under(stage, cloth) { beat = 1 }; 1 -> Guess(stage, second, if (easy) "And these four?" else "Five beads, and no cloth. Are they 'in a row'?", false) { beat = 2 }; 2 -> AskWhoOut(stage, third, "Set one yourself") { beat = 3 }
        else -> SetOne(stage) { stage.done(Keepsake("Look 'along' a row to see whether it is straight. 'Nearly' in a row is not in a row.", "A–B–C", "You set a bead in its row by looking along it.")) } } }

/** A guess by eye, then the look along the row, which settles it. */
@Composable
private fun Guess(stage: Stage, p: WhoOut, ask: String, first: Boolean, onNext: () -> Unit) { val sounds = LocalSounds.current; val deg = remember { slant(stage.pose(), stage.rng) }; var guess by remember { mutableStateOf<Boolean?>(null) }; var low by remember { mutableFloatStateOf(0f) }; var saw by remember { mutableStateOf(false) }; val row = p.who < 0
    if (low > 0.92f && !saw) saw = true
    val say = when { guess == null -> ask; !saw -> if (first) "Now lower your eye to the edge of the glass, and look 'along' the row." else "Go and look 'along' the row."; row -> if (guess == true) "Yes, 'in a row'. From low down each bead stands behind the next." else "They 'are' in a row. From low down each bead stands behind the next."; else -> if (guess == true) "${p.letter(p.who)} sticks 'out': from above it hardly shows." else "You saw it: ${p.letter(p.who)} sticks 'out'." }
    val lift = if (guess != null && !saw && first && !stage.moving) "Or lift the phone flat to your eye." else if (saw && !row && stage.depth >= 2) "The row looks shorter, but not the gap." else null
    Place(say, lift, Land.TABLE, pad = { if (guess == null) Bar { Tag("In a row") { guess = true; sounds.pop() }; Tag("Not quite") { guess = false; sounds.pop() } } else { Slide("eye", "Lower your eye", low, thumb = { eye(it, Offset(0f, -1f), 11.dp.toPx()) }) { low = it }; Go("Next", saw) { onNext() } } }) { size -> Beads(p.at, p.at.indices.map { p.off(it) }, deg, low, size, out = if (saw && !row) p.who else null, letters = p::letter, thread = if (saw) 1f else 0f) } }

/** Now the learner builds the row: one loose bead, and an eye that can go down to check. */
@Composable
private fun SetOne(stage: Stage, onDone: () -> Unit) { val sounds = LocalSounds.current; val buzz = rememberBuzz(); val deg = remember { slant(stage.pose(), stage.rng) }; val at = listOf(0.0, 0.26, 0.55, 0.78, 1.0); var off by remember { mutableDoubleStateOf(if (stage.rng.nextBoolean()) 0.11 else -0.12) }; var low by remember { mutableFloatStateOf(0f) }; var done by remember { mutableStateOf(false) }
    // From low down three thousandths of the row can be seen, so that is asked for. From above only a rough place is.
    fun check() { if (!done && abs(off) < 0.0045 && low > 0.8f) { off = 0.0; done = true; buzz(); sounds.good() } }
    fun nudge(way: Int) { if (done) return; off += way * (if (abs(off) > 0.03) 0.02 else if (abs(off) > 0.008) 0.006 else abs(off).coerceAtLeast(0.002)); check() }
    val fair = abs(off) < 0.03; val say = when { done -> "'In a row', as true as a builder's thread."; !fair -> "Now you. Slide the yellow bead C 'into the row'."; low < 0.8f -> "It looks right. Now lower your eye and 'check'."; else -> "From here you see that it is still a bit 'off'. Move it in." }
    Place(say, null, Land.TABLE, pad = { if (done) Go("Keep this", onClick = onDone) else { Slide("eye", "Lower your eye", low, onEnd = { check() }, thumb = { eye(it, Offset(0f, -1f), 11.dp.toPx()) }) { low = it; if (it > 0.95f) check() }
        val v = if (deg % 360 < 180) 90.0 else 270.0; val side = deg % 360 + (v - deg % 360) * ramp(low, 0f, 1f) + 90; 
        // The arrow that points left (or, in a level row, up) stands on the left.
        Bar(gap = 44.dp) { for (way in if (ray(side).x < -0.05f || ray(side).x <= 0.05f && ray(side).y < 0) listOf(1, -1) else listOf(-1, 1)) Way(if (way > 0) "Move C one way" else "Move C the other way", (if (way > 0) side else side + 180) % 360) { nudge(way) } } } }) { size -> Beads(at, listOf(0.0, 0.0, off, 0.0, 0.0), deg, low, size, loose = if (done) -1 else 2, thread = if (done) 1f else 0f, onLoose = if (done) null else { o -> off = o.coerceIn(-0.16, 0.16) }, onLoosed = { check() }) } }
