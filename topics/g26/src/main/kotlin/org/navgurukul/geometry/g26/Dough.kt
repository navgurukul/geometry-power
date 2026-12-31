package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// Twice as much, by eye. The learner draws how big a round must be to take so many times the dough; then the dough itself is spread into it, one ball after another.

private enum class Roll { DRAW, FILL, BOX, RULE, ASK }
private val COUNTER = down(Color(0xFF4A3F3B), Color(0xFF3A302E), Color(0xFF2A2222))
private val DOUGH = Tone(Color(0xFFFBEFD5), Color(0xFFCBA873)); private val DOUGH2 = Tone(Color(0xFFEBD3A2), Color(0xFFB78E52))
/** The small dough reaches this far, in dp. */
private const val BALL = 42f
/** How far a round reaches that takes [k] times the dough. */
internal fun spread(k: Double, r: Double = 1.0) = r * sqrt(k)

@Composable
internal fun DoughWay(stage: Stage) { val deep = stage.depth >= 2; val goals = remember { if (deep) listOf(4, 9) else listOf(2, 4) }; val order = remember { listOf(Roll.DRAW to 0, Roll.FILL to 0) + (if (deep) listOf(Roll.BOX to 0) else emptyList()) + listOf(Roll.DRAW to 1, Roll.FILL to 1, Roll.BOX to 1) + (if (deep) listOf(Roll.RULE to 1) else emptyList()) + listOf(Roll.ASK to 1) }
    var at by remember { mutableIntStateOf(0) }; val (roll, g) = order[at]; val k = goals[g]; val side = sqrt(k.toDouble()).toInt(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); var reach by remember { mutableFloatStateOf(0f) }; var odd by remember { mutableStateOf(false) }; val got = remember { mutableStateListOf<Pair<Int, Double>>() }; var laid by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf("") }; var near by remember { mutableStateOf(false) }
    LaunchedEffect(roll, g) { stage.asked() }
    if (roll == Roll.ASK) { val q = remember { Make.showing(Bug.DOUBLE, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.dough(got.toList())) }; return }
    fun next() { at++; laid = 0; odd = false; if (order[at].first == Roll.DRAW) reach = 0f }
    val times = (reach / BALL).toDouble().let { it * it }; val most = if (k == 2) 126f else 172f
    fun size(r: Float) { reach = r.coerceIn(BALL + 2, most) }
    fun hand() { near = stage.estimated(Sense.AREA, times, k.toDouble()); got += k to times; val wrong = if (k <= 4) mapOf(Bug.DOUBLE to "${k * k}") else emptyMap(); val q = Q(Make.TIMES, if (k == 2) 0.3 else 0.4, "$k", wrong, Task.Times(k.toDouble(), false, false, 4, 360), "", "times", emptyList(), 2)
        stage.answered(q, if (near) "$k" else if (k <= 4 && abs(reach / BALL - k) < 0.12f * k) "${k * k}" else nice(times), near, stage = 2); next() }
    val wide = nice(sqrt(k.toDouble()))
    val say = when (roll) {
        Roll.DRAW -> if (odd) "That was not a closed 'round'. Draw all the way about the dough." else if (reach > 0) "Would '$k balls' just fill it? Draw again, or use − and +." else if (deep) "One ball makes the 'small roti'. Draw the round that '$k balls' would fill, just as thick." else if (g == 0) "One ball of 'dough' makes this roti. Draw the round that 'twice' as much would fill." else "Just as thick, but '4 balls' of dough now. How big a round will they fill?"
        Roll.FILL -> if (near) (if (k == 2) "'2 balls', well seen! Twice the dough is only '$wide times' as wide." else "'$k balls', well seen! And it is just '$wide times' as wide.") else if (times > k) "Yours takes '${nice(times)} balls'. $k stop at the dashed line: every new ring is 'thinner'." else "Yours is full with '${nice(times)} balls'. $k need the dashed line: '$wide times' as wide."
        Roll.BOX -> if (laid == 0) "Both laid 'straight'. How many small boxes fill the big one? Lay them in." else if (laid < k) "It is '$side times' as long, and also '$side times' as 'wide'." else "'$k boxes': $side along and $side across. That is $side × $side."
        Roll.RULE -> if (given.isEmpty()) "Now a giant roti, '5 times' as wide. How many balls of 'dough' does it take?" else if (given == "25") "Yes, '25 balls': 5 along and 5 across." else "You said '${pretty(given)}'. But it grows 5 along and 5 across: '25 balls'."
        Roll.ASK -> "" }
    Place(say, COUNTER, light = true, high = if (roll == Roll.RULE) 236 else 76, pad = { when (roll) {
        Roll.DRAW -> Reach { Pick("−", enabled = reach > BALL + 2, says = "Smaller round") { odd = false; size(reach - 5) }; Pick("+", enabled = reach < most, says = "Bigger round") { odd = false; size(if (reach == 0f) BALL + 5 else reach + 5) }; Go("Fill it", reach > 0) { hand() } }
        Roll.FILL -> Go("Go on") { next() }
        Roll.BOX -> if (laid < k) Pick(if (laid >= side) "Lay the rest" else "Lay one in") { laid = if (laid >= side) k else laid + 1; if (laid == k) sounds.good() else sounds.pop(); buzz() } else Go("Go on") { next() }
        Roll.RULE -> if (given.isEmpty()) Keys(typed, { typed = it }, "balls") { x -> val q = Q(Make.TIMES, 0.4, "25", mapOf(Bug.DOUBLE to "5"), Task.Times(5.0, false, false, 4, 360), "", "times", emptyList(), 3); given = q.heard(x); stage.answered(q, given, stage = 3); if (given == "25") sounds.good() else sounds.pop() } else { Sum("'k times' as wide: k × k balls"); Go("Go on") { next() } }
        Roll.ASK -> {} } }) {
        if (roll == Roll.BOX || roll == Roll.RULE) TrayScene(stage.still, if (roll == Roll.RULE) 5 else side, if (roll == Roll.RULE) (if (given.isEmpty()) -1 else 25) else laid) { if (roll == Roll.BOX && laid < k) { laid++; if (laid == k) sounds.good() else sounds.pop(); buzz() } }
        else CounterScene(stage.still, roll, g, k, reach, onRound = { r -> if (r == null) odd = true else { odd = false; size(r); buzz() } }) } }

@Composable
private fun BoxWithConstraintsScope.CounterScene(still: Boolean, roll: Roll, g: Int, k: Int, reach: Float, onRound: (Float?) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val fits = min(1f, min(w, h - 56 * d) / (2 * 176 * d)) * (if (k == 2) 1.35f else 1f); val c = Offset(w / 2, min(h / 2, (h - 56 * d) / 2)); val u = d * fits
    val times = (reach / BALL) * (reach / BALL); val run by rememberRun(if (roll == Roll.FILL) g else null, still, (500 * times).toInt().coerceIn(900, 4200)); val sketch = rememberSketch()
    val says = if (roll == Roll.DRAW) "A round of dough on a dark counter" + (if (reach > 0) ", and your round about it, ${nice((reach / BALL).toDouble())} times as wide." else ".") else "Your round holds ${nice(times.toDouble())} balls of dough, ring after ring. The dashed line is where $k balls end."
    Canvas(Modifier.fillMaxSize().testTag("counter").semantics { contentDescription = says }) { flour(w, h, d); pin(Offset(w * 0.5f, h - 22 * d), w * 0.62f, d)
        val full = 1 + (times - 1) * run; if (roll == Roll.FILL) { for (i in ceil(full.toDouble() - 1e-4).toInt() downTo 1) { val r = BALL * sqrt(min(full, i.toFloat())) * u; val t = if (i % 2 == 1) DOUGH else DOUGH2; drawCircle(t.fill, r, c); drawCircle(t.edge, r, c, style = Stroke(1.6f * d)) }
                for (i in 1..min(full.toInt(), 9)) { val a = BALL * sqrt(i - 1f) * u; val b = BALL * sqrt(i.toFloat()) * u; if (b - a > 11 * d) plate(set, "$i", c + way(270f + 47 * (i - 1)) * (if (i == 1) 0f else (a + b) / 2 - 1.5f * d), Hue.cover, d, if (b - a > 20 * d) 16f else 13f, Color.Transparent) } }
        else dough(c, BALL * u, d)
        if (reach > 0) drawCircle(Color.White, reach * u, c, style = Stroke(3.4f * d))
        if (roll == Roll.FILL && run > 0.98f) { val r = BALL * sqrt(k.toFloat()) * u; drawCircle(Hue.rim, r, c, style = Stroke(5 * d)); drawCircle(Color.White, r, c, style = Stroke(5 * d, pathEffect = pens.long)); plate(set, "$k balls", c + way(90f) * r, Hue.rim, d, 15f) } }
    if (roll == Roll.DRAW) SketchPad({ x -> val r = when (x) { is Drawn.Round -> x.circle.r; is Drawn.Arc -> if (abs(x.sweep) > 270) x.circle.r else null; is Drawn.Poly -> if (x.closed && x.ps.size >= 4) x.ps.let { p -> val m = p.reduce { a, b -> a + b } / p.size.toDouble(); p.sumOf { (it - m).len } / p.size } else null; else -> null }; sketch.clear(); onRound(r?.let { (it / fits).toFloat() }) }, Modifier.fillMaxSize(), sketch, one = true, color = Color.White, says = "Counter to draw on") }

@Composable
private fun BoxWithConstraintsScope.TrayScene(still: Boolean, side: Int, laid: Int, onLay: () -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val p = PI.toFloat(); val told = laid >= 0
    // Everything here is to one scale: the small round and its box, the big round and its box.
    val r = min((w - 44 * d) / (p * side), (h - 70 * d) / (if (told) 3.2f * side + 0.3f else 2.2f * side)); val big = r * side; val y0 = (if (told) (h - 3 * big - 44 * d).coerceAtLeast(0f) * 0.42f else 0f) + 14 * d + big; val x0 = (w - p * big) / 2; val yb = y0 + big + 30 * d; val cb = Offset(w - 22 * d - big, y0); val cs = Offset(max(22 * d + r, (cb.x - big) / 2), y0 + big - r); val run by rememberRun(if (laid > 0) laid else null, still, 320)
    Canvas(Modifier.fillMaxSize().testTag("tray").semantics { contentDescription = if (told) "A box of dough, $side times as long and $side times as wide as the small one. $laid small boxes lie in it." else "A small roti, and one $side times as wide." }.finger(onDown = { told }, onUp = { _, tapped -> if (tapped) onLay() })) { flour(w, h, d); val lift = if (told) 0f else (h - 2 * big) / 2 - 14 * d
        dough(cs + Offset(0f, lift), r, d); dough(cb + Offset(0f, lift), big, d); plate(set, "$side times as wide", cb + Offset(0f, lift - big * 0.05f), Hue.reach, d, 15f); if (!told) return@Canvas
        val a = Offset(x0, yb); drawRoundRect(Color(0xFF1F1918), a - Offset(6 * d, 6 * d), Size(p * big + 12 * d, big + 12 * d), CornerRadius(8 * d)); drawRect(Color(0xFF5B4B44), a, Size(p * big, big))
        val all = laid == side * side; for (i in 0 until laid) { val to = a + Offset(i % side * p * r, (i / side) * r); val o = if (i == laid - 1 && !all) mix(Offset(cs.x - p * r / 2, cs.y), to, ease(run)) else to; val t = if ((i % side + i / side) % 2 == 0) DOUGH else DOUGH2; drawRect(t.fill, o, Size(p * r, r)); drawRect(t.edge, o, Size(p * r, r), style = Stroke(1.8f * d)); if (r > 20 * d) plate(set, "${i + 1}", o + Offset(p * r / 2, r / 2), Hue.cover, d, 14f, Color.Transparent) } }
    if (told && laid < side * side) QuietSpot("The big box", Offset(w / 2, yb + big / 2)) { onLay() } }

private fun DrawScope.dough(c: Offset, r: Float, d: Float) { drawCircle(Color(0x55000000), r + 2 * d, c + Offset(2 * d, 5 * d)); drawCircle(DOUGH.edge, r, c); drawCircle(DOUGH.fill, r - 2.4f * d, c - Offset(0.8f * d, 1.2f * d)); for (i in 0 until 9) { val (k, t) = petal(i, 9); drawCircle(DOUGH2.fill.copy(alpha = 0.6f), (2 + i % 3) * d * min(1f, r / (40 * d)), c + way((t * 360).toFloat()) * (0.82f * r * sqrt(k).toFloat())) } }
private fun DrawScope.flour(w: Float, h: Float, d: Float) { for (i in 0 until 90) { val (a, b) = petal(i, 90); drawCircle(Color.White.copy(alpha = 0.05f + 0.05f * (i % 4)), (0.7f + i % 5 * 0.4f) * d, Offset((b * w).toFloat(), (a * h).toFloat())) } }
private fun DrawScope.pin(c: Offset, long: Float, d: Float) = rotate(-4f, c) { val wood = Color(0xFFC08A4E); drawRoundRect(Color(0x55000000), c - Offset(long / 2, 5 * d), Size(long, 22 * d), CornerRadius(11 * d)); drawRoundRect(Color(0xFF8A5A2B), c - Offset(long / 2 + 26 * d, 4 * d), Size(long + 52 * d, 8 * d), CornerRadius(4 * d)); drawRoundRect(wood, c - Offset(long / 2, 10 * d), Size(long, 20 * d), CornerRadius(10 * d)); drawRoundRect(Color.White.copy(alpha = 0.25f), c - Offset(long / 2 - 10 * d, 7 * d), Size(long - 20 * d, 4 * d), CornerRadius(2 * d)) }
