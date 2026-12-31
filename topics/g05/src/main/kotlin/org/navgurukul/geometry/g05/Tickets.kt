package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val COUNTER = Brush.verticalGradient(listOf(Color(0xFF1C4A3A), Color(0xFF12352A))); private val OLD = Color(0xFFF3E3BC); private val OLDER = Color(0xFFE3CD98); private val PRINTED = Color(0xFF4A2A14); private val STAMP = Color(0xFFB4232A)

/** A small job at the counter: what is known ([know]) and what follows ([so]), both by number. */
internal class Job(val t1: Int, val t2: Int, val from: Place, val to: Place, val know: Int, val so: Int) { val c1 = corner(from, t1); val c2 = corner(to, t2); val marks = know == 0
    val quest: Quest = if (know == 1) EverMeet(from, c1, to, c2, 88, 88) else EnoughToKnow(c1, from, to, marks, false, t2)
    companion object { val KNOW = listOf("I was 'promised' parallel lines", "I measured: the corners 'match'", "I measured only 'one' corner"); val SO = listOf("so the corners 'match'", "so the lines are 'parallel'", "so 'nothing' follows yet")
        fun four(rng: kotlin.random.Random): List<Job> { fun t() = if (rng.nextBoolean()) rng.nextInt(56, 76) else rng.nextInt(106, 124)
            val a = t(); val b = t(); val c = t(); val d = t(); return listOf(Job(a, a, Place.AL, Place.AL, 0, 0), Job(b, b, Place.AR, Place.AR, 1, 1), Job(c, c + (if (rng.nextBoolean()) 1 else -1) * rng.nextInt(5, 10), Place.AL, Place.AL, 2, 2)).shuffled(rng) + Job(d, d, Place.AL, Place.BR, 1, 1) } } }

/** Way 5: at a ticket counter, join what you know to what follows from it. A claim that nothing holds up falls off, and the line behind it swings. */
@Composable
internal fun TwoTickets(stage: Stage) { val jobs = remember { Job.four(stage.rng) }; var n by remember { mutableIntStateOf(0) }; val job = jobs[n]; val b = remember(n) { stage.bearing(job.t1.toDouble(), job.t2.toDouble(), 34.0) }; var left by remember(n) { mutableStateOf<Int?>(null) }; var right by remember(n) { mutableStateOf<Int?>(null) }
    var note by remember(n) { mutableStateOf<Pair<String, String?>?>(null) }; var told by remember(n) { mutableStateOf(false) }; var stamped by remember(n) { mutableStateOf(false) }; /** Tickets that did not hold here. */ var slips by remember(n) { mutableIntStateOf(0) }; val fall = rememberEase(0.0, stage.still, n); val swing = rememberEase(0.0, stage.still, n); val go = rememberEase(0.0, stage.still, n)
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); remember(n) { stage.asked(); 0 }
    fun tell(given: String, ok: Boolean) { if (told) return; told = true; stage.answered(job.quest, given, ok, hints = slips, guess = 0.15, look = lookOf(b, job.t1.toDouble(), job.t2.toDouble(), marked = job.marks), stage = 3, turned = 0.0) }
    /** What the other corner would be if a line that nobody promised were taken for parallel. */
    val free = "${if (job.from.kind == job.to.kind) job.c1 else 180 - job.c1}"
    fun punch() { val l = left ?: return; val r = right ?: return
        if (l != job.know) { if (job.know == 2 && r != 2) tell(free, false) /* "nothing follows" is no claim, whatever stands before it */; slips++; sounds.pop(); left = null; note = when { l == 0 -> "No arrows here, so nobody 'promised' that." to "What do you know, then?"; l == 1 -> "Only 'one' corner was measured here." to "What do you know, then?"; job.know == 0 -> "True, but you know more: look at the 'arrows'." to null; else -> "Two corners were measured here." to "Does one of them fit on the other?" }; return }
        if (r == job.so) { stamped = true; buzz(); sounds.good(); tell(job.quest.answer, true); note = when (job.know) { 0 -> "Promised 'parallel', so the other corner is '${job.c2}°' too." to null; 1 -> "The corners match, so these lines 'never' meet." to null; else -> "Right: that line may still turn, so nothing is sure." to null }; if (job.know == 2) swing.walk(1.0, 2400) else go.walk(1.0, 900); return }
        if (job.know == 0 && r == 1 || job.know == 1 && r == 0) { slips++; sounds.pop(); right = null; note = "True, but you knew that already." to "What is 'new'?"; return }
        sounds.thud(); tell(if (r == 2) (if (job.know == 0) EnoughToKnow.CANT else "can't tell") else free, false)
        if (r == 2) { right = null; note = "You can say more than that." to if (job.know == 0) "How wide is the other corner?" else "Both corners are the same size." }
        else { note = "No promise, so that line can turn." to "Your ${job.c1}° never changed."; fall.walk(1.0, 1300) { right = null; fall.set(0.0) }; swing.walk(1.0, 2400) { swing.set(0.0) } } }
    val say = note ?: ((if (n == 0) "A ticket says what you 'know', and what 'follows'." else if (n == 3) "The last job. Join the two halves that belong here." else "Next job. What do you 'know' here, and what 'follows'?") to if (n == 0) "Join the two halves that fit here." else null)
    Vale(say.first, say.second, COUNTER, Color(0xFFFFF6E0), Color(0xFFFFD36B), tight = true, pad = {
        // The ticket itself: two halves that meet at a row of holes.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 58.dp).testTag("ticket")) { for (k in 0..1) { val v = if (k == 0) left else right; Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer { if (k == 1) { rotationZ = fall.f * 38; translationY = fall.f * 260 * density; alpha = 1 - fall.f * 0.9f } }.drawBehind { half(k == 0, v != null) }.padding(horizontal = if (big()) 6.dp else 14.dp, vertical = 4.dp), Alignment.Center) {
            if (v == null) T(if (k == 0) "I know …" else "so …", sans(16.sp, Color(0xB3FFF6E0), FontWeight.SemiBold)) else Say((if (k == 0) Job.KNOW else Job.SO)[v], style = sans(if (big()) 14.sp else 15.sp, PRINTED, FontWeight.Bold, TextAlign.Center), glow = STAMP) } } }
        if (stamped) Go(if (n < 3) "Next job" else "Keep this", !go.busy && !swing.busy, true) { if (n < 3) n++ else stage.done(Keepsake("'Parallel' first, then corners match. Or corners match first, then 'parallel'. With neither, nothing follows.", "a ∥ b ⇒ ∠1 = ∠2,   ∠1 = ∠2 ⇒ a ∥ b", "One corner alone never holds the other line still.")) }
        else { for (i in 0..2) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { for (k in 0..1) Box(Modifier.weight(1f).fillMaxHeight()) { Stub(k == 0, (if (k == 0) Job.KNOW else Job.SO)[i], (if (k == 0) left else right) == i, !fall.busy) { sounds.pop(); note = null; if (k == 0) left = i else right = i } } }
            Go("Punch it", left != null && right != null && !fall.busy, true) { punch() } } }) { w, h -> val den = LocalDensity.current; val u = den.density * minOf(1f, h.value / 300).coerceAtLeast(0.62f); val size = with(den) { Size(w.toPx(), h.toPx()) }
        Canvas(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp).semantics { shows(job) }) { val round = CornerRadius(18 * u); drawRoundRect(Color(0xFFB98A3A), cornerRadius = round); val i = 6 * u; val clip = shaped { addRoundRect(androidx.compose.ui.geometry.RoundRect(i, i, this@Canvas.size.width - i, this@Canvas.size.height - i, CornerRadius(13 * u))) }
            drawContext.canvas.save(); drawContext.canvas.clipPath(clip); drawRect(Dawn.ground); val v = View(P.O, minOf(158 * u, this.size.height * 0.46f) / 40)
            val now = job.t2 + (if (job.know == 2 || fall.f > 0) 11 * sin(swing.at * 2 * PI) else 0.0); val known = job.know == 1 || stamped && job.know == 0
            land(Skin.TRACKS, v, b, listOf(Lane(-20.0, job.t1.toDouble(), promised = job.marks || stamped && job.know == 1), Lane(20.0, now, promised = job.marks || stamped && job.know == 1)), listOf(Lamp(0, job.from, "${job.c1}°"), Lamp(1, job.to, if (known) "${job.c2}°" else "?", ask = !known)), u, set, size = 17f)
            if (stamped && job.know != 2) { val p = v.plot(this.size); val s = go.f; val a = p.at(P.polar(-20.0, b)); val e = p.at(P.polar(20.0, b)); carried(mix(a, e, minOf(1f, s * 1.4f)), b, job.from, job.t1.toDouble(), u, if (job.from.ahead != job.to.ahead) 1 - 2 * s else 1f, if (job.from.left != job.to.left) 1 - 2 * s else 1f, long = 54f) }
            drawContext.canvas.restore(); drawRoundRect(Color(0xFF6B4A14), Offset(i, i), Size(this.size.width - 2 * i, this.size.height - 2 * i), CornerRadius(13 * u), style = Stroke(1.6f * u))
            if (stamped) { val c = Offset(this.size.width - 58 * u, 34 * u); drawRoundRect(Color(0xE6FFFFFF), c - Offset(44 * u, 17 * u), Size(88 * u, 34 * u), CornerRadius(8 * u)); drawRoundRect(STAMP, c - Offset(44 * u, 17 * u), Size(88 * u, 34 * u), CornerRadius(8 * u), style = Stroke(2.6f * u)); plateless(set, "HOLDS", c, 17f, STAMP) } } } }

/** Letters set large on the phone: a ticket then gives up its margins, so that its words still stand on two lines. */
@Composable private fun big() = LocalDensity.current.fontScale > 1.15f
private fun DrawScope.half(left: Boolean, full: Boolean) { val r = CornerRadius(9.dp.toPx()); val w = size.width; val h = size.height; if (!full) { drawRoundRect(Color(0x26FFFFFF), cornerRadius = r); drawRoundRect(Color(0x80FFF6E0), cornerRadius = r, style = Stroke(1.6.dp.toPx(), pathEffect = dashes(6.dp.toPx(), 5.dp.toPx()))); return }
    drawRoundRect(OLD, cornerRadius = r); drawRoundRect(OLDER, Offset(4.dp.toPx(), 4.dp.toPx()), Size(w - 8.dp.toPx(), h - 8.dp.toPx()), CornerRadius(6.dp.toPx()), style = Stroke(1.2.dp.toPx())); val x = if (left) w else 0f; val n = 5; for (i in 0 until n) drawCircle(Color(0xFF17402F), 3.4.dp.toPx(), Offset(x, h * (i + 0.5f) / n)) }

/** Half a ticket in the rack. Drag it up to the counter, or tap it. */
@Composable
private fun Stub(left: Boolean, words: String, used: Boolean, on: Boolean, take: () -> Unit) { var by by remember { mutableStateOf(Offset.Zero) }; val lift = with(LocalDensity.current) { 34.dp.toPx() }
    Box(Modifier.fillMaxWidth().fillMaxHeight().zIndex(if (by == Offset.Zero) 0f else 1f).offset { IntOffset(by.x.roundToInt(), by.y.roundToInt()) }.heightIn(min = 50.dp).alpha(if (used) 0.35f else 1f).semantics(mergeDescendants = true) { contentDescription = words.replace("'", ""); onClick { if (on) take(); true } }
        .finger({ on && !used }, { _, d -> by += d }, { _, tapped -> if (tapped || by.y < -lift) take(); by = Offset.Zero }).drawBehind { half(left, true) }.padding(horizontal = if (big()) 6.dp else 12.dp, vertical = 7.dp), Alignment.Center) { Say(words, style = sans(if (big()) 14.sp else 15.sp, PRINTED, FontWeight.SemiBold, TextAlign.Center), glow = STAMP) } }
