package org.navgurukul.geometry.g08

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

// Two bamboo poles stand on level ground. 18 paper slices, 10° each, lie in the corners: every slice that leaves a foot goes to the top, and none is ever lost.

/** The poles' corners at the ground, in degrees, always in tens; how far apart the feet are. The top gets what is left of 180. */
internal class Poles(left: Int = 90, right: Int = 90, val least: Int = 10) { var left by mutableIntStateOf(left); var right by mutableIntStateOf(right); /** How far apart the feet are: 1 as far as the picture allows, 0.5 half as far, 0 as suits the poles. */ var wide by mutableStateOf(0.0); var most = 140; val top get() = 180 - left - right
    /** The nearest corner to [want] that this pole may have: the poles either never meet, or meet at a top that is not too sharp to see. */
    fun fit(want: Double, other: Int): Int { val n = (want / 10).roundToInt() * 10; val ok = (30..min(most, 180 - other) step 10).filter { (180 - other - it).let { t -> t == 0 || t >= least } }; return ok.minByOrNull { abs(it - n) } ?: 90 }
    fun set(i: Int, want: Double): Boolean { val was = if (i == 0) left else right; val now = fit(want, if (i == 0) right else left); if (i == 0) left = now else right = now; return was != now }
    /** Which corner a slice lies in (0 left foot, 1 top, 2 right foot) and its place there. Slices 0 to 8 started at the left foot. */
    fun seat(slice: Int): Pair<Int, Int> { val l = left / 10; val r = right / 10; return if (slice < l) 0 to slice else if (slice < 18 - r) 1 to slice - l else 2 to slice - (18 - r) } }

private val FIELD = Brush.verticalGradient(0f to Color(0xFFCFE9F6), 0.72f to Color(0xFFF7F3DF), 1f to Color(0xFFF1E4C2)); private val EARTH = Color(0xFFB98F5E); private val BAMBOO = Color(0xFFD9BF6A); private val KNOT = Color(0xFF8F7226)

/** The scene. [free]: which poles a finger may move. [thread]: a plumb line from the top, and dashes where each pole stood. [feet]: the corners at the ground are written. [cloud] hides the top until it is blown away. */
@Composable
internal fun BoxWithConstraintsScope.PoleField(p: Poles, still: Boolean, free: Set<Int> = setOf(0, 1), numbers: Boolean = true, thread: Boolean = false, hideTop: Boolean = false, feet: Boolean = numbers, cloud: Boolean = false, moved: (Int) -> Unit = {}) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val awake = rememberAwake(); val set = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val ground = h - 40 * d
    val now = remember { doubleArrayOf(p.left.toDouble(), p.right.toDouble(), p.wide, 150.0 * d) }; val tips = remember { Array(18) { Offset.Unspecified } }; val dirs = remember { DoubleArray(18) }; val pick = remember { intArrayOf(-1) }; val leaf = remember { Path() }; val clouded = remember { cloud }; val blown by rememberRun(cloud, still || cloud, 900)
    // Drawn again only while something moves.
    var beat by remember { mutableIntStateOf(0) }
    /** How far along the ground the top stands, from the left foot (0) to the right one (1), or past either. */
    fun topShare(): Double { val t = (180 - now[0] - now[1]).coerceAtLeast(3.0); return sinOf(now[1]) * cos(now[0] * PI / 180) / sinOf(t) }
    /** Feet so far apart that the top fits in the picture. */
    fun span(): Double { if (p.top == 0) return 150.0 * d; val t = (180 - now[0] - now[1]).coerceAtLeast(0.01); val high = sinOf(now[0]) * sinOf(now[1]) / sinOf(t); val q = topShare(); val most = minOf((ground - 58 * d) / high, w - 96.0 * d, (w - 84.0 * d) / (maxOf(1.0, q) - minOf(0.0, q))); return if (p.wide == 0.0) min(190.0 * d, most).coerceAtLeast(74.0 * d) else most * now[2] }
    /** The feet stand in the middle, unless the top would then leave the picture. */
    fun foot(i: Int): Offset { val s = now[3]; val top = w / 2 - s / 2 + s * topShare(); val room = ((w - s) / 2 - 40 * d).coerceAtLeast(0.0); val by = (if (top > w - 40 * d) top - (w - 40 * d) else if (top < 40 * d) top - 40 * d else 0.0).coerceIn(-room, room); return Offset((w / 2 - by + (if (i == 0) -1 else 1) * s / 2).toFloat(), ground) }
    fun dirOf(i: Int) = if (i == 0) now[0] else 180 - now[1]
    fun topAt(): Offset? { val a = foot(0); val b = foot(1); val t = 180 - now[0] - now[1]; if (t < 3) return null; val k = now[3] * sinOf(now[1]) / sinOf(t); return a + ray(now[0]) * k.toFloat() }
    /** Where a slice belongs: the point of its corner, and the direction of its middle. */
    fun place(slice: Int): Pair<Offset, Double> { val (c, i) = p.seat(slice); val a = when (c) { 0 -> now[0] / (p.left / 10); 2 -> now[1] / (p.right / 10); else -> (180 - now[0] - now[1]) / (p.top / 10) } * (i + 0.5); return when (c) { 0 -> foot(0) to a; 2 -> foot(1) to 180 - now[1] + a; else -> (topAt() ?: Offset(w / 2, -90 * d)) to 180 + now[0] + a } }
    rememberFrames(awake = awake) { dt -> val a0 = now[0]; val b0 = now[1]; val s0 = now[3]; var stir = 0.0; val k = if (still) 1.0 else 1 - exp(-dt * 9.0); now[0] += (p.left - now[0]) * k; now[1] += (p.right - now[1]) * k; now[2] += (p.wide - now[2]) * k * 0.6; now[3] += (span() - now[3]) * k; if (still) now[3] = span()
        for (i in 0 until 18) { val (to, dir) = place(i); if (tips[i] == Offset.Unspecified || still) { if (tips[i] != to || dirs[i] != dir) stir = 1.0; tips[i] = to; dirs[i] = dir } else { val g = 1 - exp(-dt * (6.0 + i % 4)); stir = maxOf(stir, (to - tips[i]).getDistance() / d.toDouble(), abs(dir - dirs[i])); tips[i] += (to - tips[i]) * g.toFloat(); dirs[i] += (dir - dirs[i]) * g } }
        if (maxOf(abs(now[0] - a0), abs(now[1] - b0), abs(now[3] - s0) / d) > 0.002 || stir > 0.05) beat++ }
    LaunchedEffect(p.left, p.right, p.wide) { awake.stir() }
    fun grab(at: Offset): Int = free.minByOrNull { i -> val f = foot(i); val u = ray(dirOf(i)); val v = at - f; val along = (v.x * u.x + v.y * u.y).coerceAtLeast(0f); (v - u * along).getDistance() }?.takeIf { i -> val f = foot(i); val u = ray(dirOf(i)); val v = at - f; val along = (v.x * u.x + v.y * u.y).coerceAtLeast(0f); (v - u * along).getDistance() < 46 * d } ?: -1
    Canvas(Modifier.fillMaxSize().clipToBounds().testTag("poles").wakes(awake).semantics { contentDescription = "Two poles on level ground. " + (if (feet) "The left foot makes ${p.left} degrees, the right foot ${p.right}. " else "The left pole leans ${abs(90 - p.left)} degrees from upright, the right one ${abs(90 - p.right)}. ") + if (p.top == 0) "They stand side by side and never meet." else if (hideTop || cloud) "They meet at the top, and nobody knows yet how wide." else "They meet at ${p.top} degrees." }.finger(onDown = { at -> pick[0] = grab(at); pick[0] >= 0 },
        onMove = { at, _ -> val i = pick[0]; if (i >= 0) { val v = at - foot(i); if (v.getDistance() > 24 * d) { val a = atan2(-v.y, v.x) * 180 / PI; if (a > -20) { val b = if (a < 0) 0.0 else a; if (p.set(i, if (i == 0) b else 180 - b)) { sounds.note(500.0 + p.top * 4, 60, 0.12f); buzz(); moved(i) } } } } })) { beat; val u = d
        drawRect(EARTH, Offset(0f, ground), Size(size.width, size.height - ground)); for (k in 0..14) drawLine(Color(0xFF7DA35A), Offset(size.width * (k * 0.071f + 0.01f), ground), Offset(size.width * (k * 0.071f + 0.01f) + (k % 3 - 1) * 3 * u, ground - (5 + k % 4 * 2) * u), 2 * u, StrokeCap.Round); drawLine(Color(0xFF7B5B33), Offset(0f, ground), Offset(size.width, ground), 2.4f * u)
        val r = min(54.0 * u, now[3] * 0.46).toFloat(); for (i in 0 until 18) { val b = tips[i]; if (b == Offset.Unspecified || b.y < -80 * u) continue; val c = if (i < 9) Tint.AMBER else Tint.ROSE; val q = leaf; q.rewind(); q.moveTo(b.x, b.y); q.arcTo(box(b, r), (5 - dirs[i]).toFloat(), -10f, false); q.close(); drawPath(q, if (i % 2 == 0) c.glass else c.light); drawPath(q, c.deep.copy(alpha = 0.75f), style = Stroke(1.1f * u)) }
        val top = topAt(); val long = (h * 1.4f); for (i in 0..1) { val f = foot(i); val reach = if (top == null) long else min(long, (top - f).getDistance() + 26 * u); bamboo(f, ray(dirOf(i)), reach, u, if (i == 0) Tint.AMBER else Tint.ROSE) }
        // Where each pole stood at first, and how far it leans from there: the same lean as from the thread.
        if (thread && top != null) for (i in 0..1) { val f = foot(i); val lean = 90 - now[i]; val told = abs(90 - (if (i == 0) p.left else p.right)); val c = if (i == 0) Tint.AMBER else Tint.ROSE; val side = if (i == 0) 1 else -1; val long2 = min(150 * u, f.y - top.y); pencil(f, f - Offset(0f, long2), u, Hue.ink, 1.8f); if (abs(lean) > 1) { val r2 = 58 * u; drawArc(c.deep, -90f, (side * lean).toFloat(), false, f - Offset(r2, r2), Size(2 * r2, 2 * r2), style = Stroke(2.6f * u)); if (told > 0) stamp(set, deg(told), if (lean in 0.0..32.0) f + Offset(-side * 19 * u, -74 * u) else f + ray(90 - side * lean / 2) * (90 * u), u, c.deep, size = 15f) } }
        if (thread && top != null && !cloud) { val g = Offset(top.x, ground); drawLine(Hue.ink, top, g, 1.6f * u); drawCircle(Hue.lead, 6 * u, g - Offset(0f, 9 * u)); val l0 = 90 - p.left; val l1 = 90 - p.right
            // Both poles on one side of the thread: each lean has its own arc from the thread, the wider one further out.
            if (l0 < 0 || l1 < 0) { for (i in 0..1) { val lean = if (i == 0) l0 else l1; if (lean == 0) continue; val c = if (i == 0) Tint.AMBER.deep else Tint.ROSE.deep; val r3 = (if (abs(lean) > abs(if (i == 0) l1 else l0)) 118 else 62) * u; val turn = if (i == 0) -lean else lean; drawArc(c, 90f, -turn.toFloat(), false, top - Offset(r3, r3), Size(2 * r3, 2 * r3), style = Stroke(2.6f * u)); stamp(set, deg(abs(lean)), top + ray(270.0 + turn / 2.0) * (r3 + 15 * u), u, c, size = 15f) } }
            else for (i in 0..1) { val lean = (90 - (if (i == 0) p.left else p.right)); if (lean != 0) stamp(set, deg(abs(lean)), top + ray(if (i == 0) 270.0 - lean * 0.5 else 270.0 + lean * 0.5) * (82 * u) + Offset((if ((i == 0) == (lean > 0)) -10 else 10) * u, 0f), u, if (i == 0) Tint.AMBER.deep else Tint.ROSE.deep, size = 15f) } }
        if (feet) { stamp(set, deg(p.left), foot(0) + Offset(-26 * u, 19 * u), u); stamp(set, deg(p.right), foot(1) + Offset(26 * u, 19 * u), u) }
        // The cloud lies over the crossing and all that is in it. Blown away, it drifts off and thins out.
        if (clouded && (cloud || blown < 1f)) { val go = if (cloud) 0f else ease(blown); val c = (top ?: Offset(w / 2, 46 * u)) + Offset(go * w * 0.6f, 20 * u); val a = 1 - go; val puff = u * if (top == null) 1f else ((ground - top.y) / (190 * u)).coerceIn(0.72f, 1f); translate(c.x, c.y) { scale(puff, puff, Offset.Zero) { translate(3f, 6f) { drawPath(CLOUD, Color(0xFF6D8FA3).copy(alpha = 0.28f * a)) }; drawPath(CLOUD, Color.White.copy(alpha = a)) } }; if (cloud && top != null) stamp(set, "?", c, u, Hue.ruby, Color.White, 24f) }
        if (numbers && top != null && p.top > 0 && !cloud && (!thread || clouded)) stamp(set, if (hideTop) "?" else deg(p.top), top + Offset(0f, -24 * u), u, if (hideTop) Hue.ruby else Hue.ink, size = 19f) } }
private val CLOUD = Path().apply { for ((x, y, r) in listOf(Triple(-46f, 14f, 30f), Triple(-16f, -14f, 36f), Triple(22f, -8f, 34f), Triple(50f, 16f, 28f), Triple(-22f, 34f, 34f), Triple(20f, 36f, 34f))) addOval(androidx.compose.ui.geometry.Rect(x - r, y - r, x + r, y + r)) }
private fun DrawScope.bamboo(f: Offset, dir: Offset, long: Float, u: Float, band: Tint) { val e = f + dir * long; drawLine(Color.Black.copy(alpha = 0.12f), f + Offset(4 * u, 3 * u), e + Offset(4 * u, 3 * u), 11 * u); drawLine(KNOT, f, e, 11 * u, StrokeCap.Round); drawLine(BAMBOO, f, e, 8.5f * u, StrokeCap.Round); val n = Offset(-dir.y, dir.x); drawLine(Color(0xFFF4E3A2), f + n * (1.8f * u), e + n * (1.8f * u), 2.2f * u)
    var x = 24 * u; while (x < long) { val c = f + dir * x; drawLine(KNOT, c - n * (5.4f * u), c + n * (5.4f * u), 2.2f * u); x += 34 * u }; for (k in 0..1) { val c = f + dir * ((66 + k * 7) * u); drawLine(band.deep, c - n * (5 * u), c + n * (5 * u), 4.6f * u) } }

/** Buttons that lean the poles without a drag. */
@Composable internal fun Leans(p: Poles, free: Set<Int> = setOf(0, 1), moved: (Int) -> Unit = {}) { val sounds = LocalSounds.current; fun go(i: Int, by: Int) { val c = if (i == 0) p.left else p.right; var k = 1; while (k <= 2) { if (p.set(i, (c + by * k).toDouble())) { sounds.note(500.0 + p.top * 4, 60, 0.12f); moved(i); return }; k++ } }
    Bar { if (0 in free) { Tab("Out", says = "Lean the left pole out 10 degrees") { go(0, 10) }; Tab("In", says = "Lean the left pole in 10 degrees") { go(0, -10) } }; if (free.size == 2) Spacer(Modifier.width(26.dp)); if (1 in free) { Tab("In", says = "Lean the right pole in 10 degrees") { go(1, -10) }; Tab("Out", says = "Lean the right pole out 10 degrees") { go(1, 10) } } } }

private fun count(n: Int) = if (n == 1) "1 slice" else "$n slices"
/** What happens, one after the other. Depth 2 finds that no slice is lost; depth 3 must set a top it cannot see; depth 4 is told only how far each pole leans. */
private enum class Now { LEAN, GOAL, OUT, BET, WIDER, CLOUD, BOTH, THREAD, LEANS, AWAY, LAST }
private fun plan(depth: Int) = if (depth >= 4) listOf(Now.LEANS, Now.AWAY, Now.LAST) else if (depth == 3) listOf(Now.CLOUD, Now.BOTH, Now.THREAD, Now.LAST) else listOf(Now.LEAN, Now.GOAL, Now.OUT, Now.BET, Now.WIDER, Now.LAST)

@Composable
internal fun PolesWay(stage: Stage) { val plan = remember { plan(stage.depth) }; var at by remember { mutableIntStateOf(0) }; val step = plan[at]; val told = remember { Make.leans(stage.rng) }; val p = remember { if (step == Now.LEANS) Poles(90 - told.first, 90 - told.second).also { it.wide = 1.0 } else Poles() }; val goal = remember { listOf(40, 50, 60, 70).random(stage.rng) }; val sharp = remember { listOf(20, 30, 40).random(stage.rng) }
    var said by remember { mutableStateOf<String?>(null) }; var q by remember { mutableStateOf<Trade?>(null) }; var moved by remember { mutableStateOf(false) }; var open by remember { mutableStateOf(false) }; var met by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val lean = told.first + told.second
    if (step == Now.LAST) { val last = remember { when (stage.depth) { 4 -> Make.share(stage.rng, stage.rng.nextInt(1, 3), words = false); 3 -> Make.trade(stage.rng, number = true, big = false, both = true); else -> Make.third(stage.rng) } }; val sum = remember { "${p.left}° + ${p.right}° + ${p.top}° = 180°" }; AskView(stage, last) { stage.done(Keep.trade(sum)) }; return }
    val hit = when (step) { Now.LEAN -> p.top >= 10; Now.GOAL -> p.top == goal && p.left < 90 && p.right < 90; Now.CLOUD -> open && p.top == goal; Now.OUT, Now.AWAY -> (p.left > 90 || p.right > 90) && p.top == sharp; else -> false }
    LaunchedEffect(step, hit) { if (hit && step != Now.LEAN) sounds.good() }
    fun ask(t: Trade) { q = t; said = null; stage.asked() }
    fun reply(text: String) { val t = q!!; said = text; if (text == t.answer) sounds.good() else sounds.thud(); stage.answered(t, text, guess = 1.0 / 3, look = looks(triangle(t.a, t.b, 235.0)), stage = t.stage, turned = 0.0); if (t.times > 1) p.wide = 1.0 else { p.left = t.a + t.p; p.right = t.b + t.q } }
    fun next() { at++; moved = false; when (plan[at]) { Now.BET -> { p.left = listOf(40, 50).random(stage.rng); p.right = listOf(60, 70).random(stage.rng); p.wide = 0.5; ask(Trade(p.left, p.right, listOf(10, 20, 30).random(stage.rng), 0)) }
        Now.BOTH -> { val t = Make.slices(stage.rng); p.left = t.a; p.right = t.b; ask(t) }; Now.WIDER -> ask(Trade(p.left, p.right, 0, 0, 2)); Now.THREAD -> { said = null; p.wide = 1.0; p.most = 80; p.left = 60; p.right = 50 }; Now.AWAY -> said = null; else -> {} } }
    val t = q; val right = said != null && said == t?.answer
    val say = when (step) { Now.LEAN -> if (hit) "${if (p.top == 10) "One slice" else "${p.top / 10} slices"} of 10° left the foot. The top is '${p.top}°'." else "Both poles stand 'square', so they never meet. Lean one 'in'."
        Now.GOAL -> if (hit) "The top is '$goal°'. What the feet lose, the top 'gets'." else "Lean 'both' poles in, and make a top of exactly '$goal°'."; Now.OUT -> if (hit) "Past 90°, that foot took slices 'back'. Still 18: 180°." else "Now let one pole lean 'out', past upright. Make a top of '$sharp°'."
        Now.BET -> if (said == null) "The left foot will open by '${t!!.p}°'. What will the 'top' do?" else if (right) "Yes, it 'shrinks' by ${t!!.p}°: ${count(t.p / 10)} went to the foot." else "Look: ${count(t!!.p / 10)} went to the foot. The top 'shrank' by ${t.p}°."
        Now.WIDER -> if (said == null) "Feet 'twice' as far apart, the same leans. What will the top do?" else if (right) "Yes, the 'same'. No slice moved, so no corner changed." else "It is higher, but 'no slice moved'. The top is still ${p.top}°."
        Now.CLOUD -> if (hit) (if (met) "Now it is '$goal°': the feet hold the other ${180 - goal}°." else "'$goal°', and you never saw it! The feet hold ${180 - goal}°.") else if (open) "It is '${p.top}°', not $goal°. Lean a pole until it is." else if (moved && p.top == 0) "Like this they 'never' meet. Lean one in." else "A cloud hides the top. Make that corner exactly '$goal°'."
        Now.BOTH -> if (said == null) "The left foot opens '${t!!.p}°', the right ${if (t.q > 0) "opens" else "closes"} '${abs(t.q)}°'. And the 'top'?" else (if (right) "Yes: " else "Look: ") + (if (t!!.p + t.q == 0) "what one foot took, the other gave." else "together the feet ${if (t.p + t.q > 0) "took" else "gave back"} '${abs(t.p + t.q)}°'.")
        Now.THREAD -> if (moved) "Each lean at a foot shows 'again' at the top." else "The thread is 'upright', like the dashes. Lean a pole: what matches?"
        Now.LEANS -> if (said == null) "The poles lean '${told.first}°' and '${told.second}°' from upright. How big is the top?" else if (said == "$lean") "Yes, '$lean°': the thread shows both leans at the top." else "The thread shows both leans at the top: '$lean°', not $said°."
        else -> if (hit) "One pole leans out, so its lean is 'taken away'." else "Now let one pole lean 'out', past upright. Make a top of '$sharp°'." }
    val a = 90 - p.left; val b = 90 - p.right; val sum = if (step == Now.THREAD || step == Now.LEANS || step == Now.AWAY) (if (a < 0) "$b° − ${-a}°" else if (b < 0) "$a° − ${-b}°" else "$a° + $b°") + " = ${p.top}°" else "${p.left}° + ${p.right}° + ${p.top}° = 180°"
    Floor(say, FIELD, high = if (step == Now.THREAD) THREE else TWO, pad = { when (step) { Now.LEAN, Now.GOAL, Now.OUT, Now.AWAY -> { if (step != Now.LEAN || hit) Sum(sum); if (hit) Go("Go on", onClick = ::next) else Leans(p) }
        Now.CLOUD -> { if (hit) Sum(sum) else Leans(p) { moved = true }; if (hit) Go("Go on", onClick = ::next) else if (!open) Go("Blow the cloud away", moved && p.top > 0) { open = true; met = p.top != goal } }
        Now.BET, Now.WIDER, Now.BOTH -> if (said == null) Bar { for ((id, x) in t!!.choices) Tab(x, wide = 84.dp) { reply(id) } } else { Sum(sum); Go("Go on", onClick = ::next) }
        Now.LEANS -> if (said == null) Bar { for (n in listOf(lean, 180 - lean, 90 - lean).distinct().sorted()) Tab(deg(n), wide = 84.dp) { said = "$n"; if (n == lean) sounds.good() else sounds.thud() } } else { Sum(sum); Go("Go on", onClick = ::next) }
        else -> { Sum(sum); Leans(p) { moved = true }; Go("Go on", moved, onClick = ::next) } } }) {
        key(step == Now.CLOUD, step == Now.LEANS) { PoleField(p, stage.still, free = when (step) { Now.LEAN, Now.GOAL, Now.OUT, Now.THREAD, Now.AWAY -> setOf(0, 1); Now.CLOUD -> if (hit) emptySet() else setOf(0, 1); else -> emptySet() }, thread = step == Now.THREAD || step == Now.LEANS || step == Now.AWAY, hideTop = said == null && step in listOf(Now.BET, Now.WIDER, Now.BOTH),
            feet = step != Now.LEANS && step != Now.AWAY, cloud = step == Now.CLOUD && !open || step == Now.LEANS && said == null) { moved = true } } } }

/** Where two sides from the ground meet, for tests and other scenes: null when they never do. */
internal fun meeting(left: Int, right: Int, base: Double): P? = if (left + right >= 180) null else meet(P.O, P.polar(1.0, left.toDouble()), P(base, 0.0), P(base, 0.0) + P.polar(1.0, 180.0 - right))
