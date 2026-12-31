package org.navgurukul.geometry.g03

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos

// Proof of learning: a crane's log, with no picture until it is answered, and two flat plastic triangles. No fan, no tool, no garden.

private val DAWN = Brush.verticalGradient(listOf(Color(0xFFFFE9DC), Color(0xFFE8C7CF)))
private val STEEL = Color(0xFFE09A12); private val PLASTIC1 = Color(0xFF6BB6E0); private val PLASTIC2 = Color(0xFFF08FA6)

@Composable
internal fun ProveIt(stage: Stage) { val crane = remember { Crane.make(stage.rng) }; val sizes = remember { Plastic.riddle(stage.rng) }; var at by remember { mutableIntStateOf(0) }
    key(at) { if (at == 0) Log(stage, crane) { at = 1 } else Triangles(stage, sizes) { stage.done(Keepsake("It's the gap that counts. Corners side by side 'add'; laid over each other, they 'take away'.", takeAway(crane.start, crane.stop), "The crane stopped ${crane.between}° from where it began.")) } } }

/** Two questions about a log in words. Then the crane does what the log says. */
@Composable
private fun Log(stage: Stage, c: Crane, onNext: () -> Unit) { var typed by remember { mutableStateOf("") }; val got = remember { mutableStateListOf<Int>() }; val swing = rememberGlide(0.0); val snd = LocalSounds.current; LaunchedEffect(got.size) { if (got.size < 2) stage.asked() }
    fun take(n: Int) { val i = got.size; got += n; typed = ""; val q = if (i == 0) c.all else c.gap; stage.answered(q, q.told(n), n == q.truth, stage = q.need, turned = 0.0); if (i == 1) swing.to(1.0, 2600) { snd.pop() } }
    val done = got.size == 2; val a = got.getOrNull(0) == c.turned; val b = got.getOrNull(1) == c.between
    val say = when { !done -> if (got.isEmpty()) "How many degrees did the crane turn 'altogether'?" else "How wide is the corner between where it 'started' and where it 'stopped'?"; swing.busy -> "Watch the arm do what the log says."; a && b -> "Both right. It turned ${c.turned}°, and stopped only ${c.between}° from its start."
        !a && b -> "It turned there and back: ${c.top - c.start}° and then ${c.back}°, so ${c.turned}°."; a -> if (got[1] == c.stop) "It stopped 'at mark' ${c.stop}. From mark ${c.start}, that is ${c.between}°." else "It stopped at mark ${c.stop}. From mark ${c.start}, that is ${c.between}°."; else -> "It turned ${c.turned}° in all, and stopped ${c.between}° from its start." }
    Page(say, DAWN, line = if (!done) null else if (swing.busy) "" else if (!a) "${c.top - c.start}° + ${c.back}° = ${c.turned}°" else takeAway(c.start, c.stop), pad = { if (!done) NumberPad(typed, { typed = it }, go = if (got.isEmpty()) "That many" else "That wide") { take(it) } else Keys { Go("One more", !swing.busy, onClick = onNext) } }) {
        if (!done) Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = SIDE).background(Hue.cream, RoundedCornerShape(5.dp)).padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(8.dp)) { Say("Crane log", style = sans(15.sp, Hue.soft, FontWeight.Bold)); for (l in listOf("The arm points at mark ${c.start}", "It swings on to mark ${c.top}", "It comes back ${c.back}°")) Say(l, style = sans(20.sp, Hue.ink, FontWeight.SemiBold)) }
        else Scene("A crane's arm that swings from mark ${c.start} to ${c.top} and comes back ${c.back} degrees", cy = 0.72f, tall = 270f) { v, pen -> val k = swing.v; val up = c.top - c.start; val gone = k * c.turned; val now = if (gone <= up) c.start + gone else c.top - (gone - up)
            drawRect(Color(0xFFB98C94), Offset(0f, v.c.y + 26 * v.u), androidx.compose.ui.geometry.Size(size.width, 5 * v.u)); drawRect(Color(0xFF5B4B66), v.c - Offset(17 * v.u, 0f), androidx.compose.ui.geometry.Size(34 * v.u, 28 * v.u))
            for (m in 0..180 step 10) { arm(v, m.toDouble(), 154.0, Hue.soft.copy(alpha = 0.6f), if (m % 30 == 0) 2f else 1f, from = 148.0) }
            arm(v, c.start.toDouble(), 146.0, Hue.first, 2.4f, dash = true); bow(v, c.start.toDouble(), minOf(gone, up.toDouble()), 118.0, Hue.second, 5f); if (gone > up) { arm(v, c.top.toDouble(), 146.0, Hue.soft, 1.6f, dash = true); bow(v, c.top.toDouble(), -(gone - up), 104.0, Hue.you, 5f) }
            if (k >= 1) { slice(v, c.start.toDouble(), c.between.toDouble(), 78.0, Hue.slat.copy(alpha = 0.8f)); label(pen, "${c.between}°", v.at(c.start + c.between / 2.0, 56.0), 15 * v.u, Hue.ink); label(pen, "$up°", v.keep(v.at(if (c.back > c.between) (c.top + c.stop) / 2.0 else c.start + c.between / 2.0, 134.0)), 13 * v.u, Hue.second); label(pen, "${c.back}°", v.at(c.top - c.back / 2.0, 88.0), 13 * v.u, Hue.you) }
            jib(v, now); label(pen, "${c.start}", v.keep(v.at(c.start.toDouble(), 156.0)), 13 * v.u, Hue.first); if (k >= 1) label(pen, "${c.stop}", v.keep(v.at(c.stop.toDouble(), 156.0)), 13 * v.u, Hue.first) } } }
private fun DrawScope.jib(v: View, deg: Double) { val n = ray(deg + 90) * (6.0 * v.u); val p = 10; for (s in listOf(-1.0, 1.0)) drawLine(STEEL, v.at(deg, -8.0) + n * s, v.at(deg, 142.0) + n * (0.4 * s), 3 * v.u); for (i in 0 until p) { val a = v.at(deg, 142.0 * i / p); val b = v.at(deg, 142.0 * (i + 1) / p); val s = if (i % 2 == 0) 1.0 else -1.0; drawLine(STEEL, a + n * (s * (1 - 0.06 * i)), b - n * (s * (1 - 0.06 * (i + 1))), 2 * v.u) }; drawCircle(Color(0xFF5B4B66), 9 * v.u, v.c); val tip = v.at(deg, 142.0); drawLine(Hue.ink, tip, tip + Offset(0f, 26 * v.u), 1.6f * v.u); drawCircle(Hue.ink, 4 * v.u, tip + Offset(0f, 28 * v.u), style = Stroke(2 * v.u)) }

/** A flat triangle with its corner [deg] at the view's point, one side along [from], and the corner next to it [next] degrees. [side] 1 lies anticlockwise of that side. */
private fun DrawScope.plate(v: View, from: Double, deg: Int, next: Int, len: Double, color: Color, side: Int = 1): Path { val far = len * kotlin.math.sin(next * PI / 180) / kotlin.math.sin((180 - deg - next) * PI / 180); val a = v.at(from, len); val b = v.at(from + side * deg, far); val p = Path().apply { moveTo(v.c.x, v.c.y); lineTo(a.x, a.y); lineTo(b.x, b.y); close() }; drawPath(p, color); drawPath(p, Hue.ink, style = Stroke(2.2f * v.u, join = androidx.compose.ui.graphics.StrokeJoin.Round)); return p }

@Composable
private fun Triangles(stage: Stage, sizes: List<Int>, onDone: () -> Unit) { val picks = remember { mutableStateListOf<Int>() }; var sent by remember { mutableStateOf(false) }; val q = remember { PlasticAsk(sizes) }; val missed = sizes.filter { (it in picks) != (it in Plastic.can) }; var show by remember { mutableIntStateOf(0) }; val slide = rememberGlide(1.0, show); LaunchedEffect(Unit) { stage.asked() }; LaunchedEffect(show) { if (show > 0) { slide.set(0.0); slide.to(1.0, 700) } }
    val way = Plastic.ways(show).let { w -> w.firstOrNull { it.third } ?: w.firstOrNull() }
    val say = if (!sent) "Join a corner of each, side by side or 'overlapped'. Which sizes can you make?" else if (way == null) "$show° cannot be made. Every sum or difference here is a multiple of 15." else if (way.third) "Side by side: ${way.first}° and ${way.second}° make $show°." else "One over the other: ${maxOf(way.first, way.second)}° less ${minOf(way.first, way.second)}° leaves $show°."
    Page(say, DAWN, line = if (!sent) "" else if (way == null) "$show ÷ 15 is not whole" else if (way.third) "${way.first}° + ${way.second}° = $show°" else takeAway(way.first, way.second), pad = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (s in sizes) Slip("$s°" + if (sent) (if (s in Plastic.can) "✓" else " –") else "", Modifier.weight(1f), if (sent) s == show else s in picks, size = 17f, says = "$s degrees" + (if (s in picks) ", chosen" else "")) { if (sent) show = s else if (s in picks) picks.remove(s) else picks += s } }
        Keys { Go(if (sent) "Done" else "Only these", picks.isNotEmpty()) { if (sent) onDone() else { sent = true; val text = Plastic.text(picks); stage.answered(q, text, text == q.answer, stage = 2, turned = 0.0); show = missed.firstOrNull() ?: 15 } } } }) {
        Scene(if (!sent) "Two flat plastic triangles. One has corners of 30, 60 and 90 degrees, the other of 45, 45 and 90 degrees." else if (way == null) "$show degrees cannot be made" else "The corners ${way.first} and ${way.second} laid ${if (way.third) "side by side" else "one over the other"}", tall = 300f) { v, pen ->
            if (!sent) { val p = v.on(Offset(v.w / 2 - 128 * v.u, v.h / 2 - 22 * v.u)); plate(p, 0.0, 30, 60 + 30, 172.0, PLASTIC1); label(pen, "30°", p.at(15.0, 64.0), 14 * v.u, Hue.ink); label(pen, "90°", p.at(0.0, 150.0) - Offset(0f, 18 * v.u), 14 * v.u, Hue.ink); label(pen, "60°", p.at(24.0, 158.0), 14 * v.u, Hue.ink)
                val o = v.on(Offset(v.w / 2 - 20 * v.u, v.h / 2 + 140 * v.u)); val l = 118.0; plate(o, 0.0, 90, 45, l, PLASTIC2); label(pen, "90°", o.at(45.0, 24.0), 14 * v.u, Hue.ink); label(pen, "45°", o.at(9.0, 86.0), 14 * v.u, Hue.ink); label(pen, "45°", o.at(81.0, 86.0), 14 * v.u, Hue.ink) }
            else if (way != null) { val (one, two, beside) = way; val from = 90 - (if (beside) one + two else maxOf(one, two)) / 2.0; val w = v.on(Offset(v.w / 2, v.h * 0.74f), if (show > 120) 0.85f else 1f); val k = slide.v; val n1 = if (one == 90) 30 else 90; val n2 = if (two == 90) 45 else 90
                fun len(d: Int, half: Boolean) = if (half) (if (d == 90) 122.0 else 122.0) else if (d == 30) 150.0 else if (d == 60) 88.0 else 150.0
                val off = ray(from) * ((1 - k) * 70 * v.u); if (beside) { plate(w, from, one, n1, len(one, false), PLASTIC1.copy(alpha = 0.9f)); plate(w.on(w.c - off), from + one, two, n2, len(two, true), PLASTIC2.copy(alpha = 0.85f)) }
                else { val big = maxOf(one, two); val small = minOf(one, two); val bigOne = one == big; plate(w, from, big, if (bigOne) n1 else n2, len(big, !bigOne), if (bigOne) PLASTIC1 else PLASTIC2); plate(w.on(w.c - off), from, small, if (bigOne) n2 else n1, len(small, bigOne), (if (bigOne) PLASTIC2 else PLASTIC1).copy(alpha = 0.8f)) }
                if (k >= 1) { val lo = if (beside) from else from + minOf(one, two); bow(w, lo, show.toDouble(), 44.0, Hue.over, 5f); label(pen, "$show°", w.at(lo + show / 2.0, if (show < 25) 100.0 else 66.0), 16 * v.u, Hue.over) } }
            else { for (m in 15..180 step 15) { arm(v.on(Offset(v.w / 2, v.h * 0.74f)), m.toDouble(), 140.0, Hue.soft, 1.6f, dash = true) }; val w = v.on(Offset(v.w / 2, v.h * 0.74f)); arm(w, 0.0, 146.0); arm(w, show.toDouble(), 146.0, Hue.over, 4f); label(pen, "$show°", w.keep(w.at(show.toDouble(), 158.0)), 16 * v.u, Hue.over); val lo = show / 15 * 15; for ((m, by) in listOf(lo to -3.0, lo + 15 to 3.0)) if (m > 0) label(pen, "$m°", w.at(m + by, 104.0), 12 * v.u, Hue.soft) } } } }

/** The poster: a paper fan breathes in a tilted corner. */
@Composable
internal fun FanPoster(modifier: Modifier) { val still = LocalStill.current; val awake = rememberAwake(); val t = rememberFrames(!still, awake)
    Box(modifier.background(Hue.ground)) { Scene("A paper fan that opens to fill a corner", Modifier.fillMaxSize().wakes(awake), span = 300f, tall = 300f, cx = 0.46f, cy = 0.58f) { v, pen -> val c = Corner(104, 14.0, 142, 142); val k = if (still) 1.0 else (1 - cos(t.value * 0.55 + 1.9)) / 2; slice(v, c.from, c.t.toDouble(), 140.0, Color(0x33FFFFFF)); fan(v, pen, c.from, c.t * k, numbers = false, pleats = if (k > 0.985) 1f else 0f); corner(v, c); grip(v, c.from + c.t * k) } } }
