package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Don't bury the lamps. A floor of petals is poured from the middle out, basket after basket, and every lamp must be left standing just between two colours.

private val EARTH = down(Color(0xFF55523A), Color(0xFF403F2B), Color(0xFF2B2C1D)); private val WHITE = Color(0xFFFFF6E3); private val BRASS = Color(0xFFD9A441)
private val PETALS = listOf(Color(0xFFF58A1F), Color(0xFFFFD33D), Color(0xFFD62F69), Color(0xFF9A62D6), Color(0xFFE2402C), Color(0xFF86BD3F), Color(0xFFF79CB8), Color(0xFF3FA7A0))
private const val EACH = 16
private enum class Turn { BUILD, POUR, OVER }

/** How hard the floors are to be, from 1 to [Floors.LAST]. */
internal fun floorLevel(level: Double) = if (level < 0.2) 1 else if (level < 0.35) 2 else if (level < 0.55) 3 else if (level < 0.75) 4 else 5
/** What came of a pour, in words. */
internal fun verdict(f: Floor, order: List<Int>): String { val sums = f.sums(order); val end = sums.last()
    for (l in f.lamps) { f.buried(order, l)?.let { (k, n) -> val short = l * l - sums[k]; fun m(n: Int) = "'$n\u00A0measure${if (n == 1) "" else "s"}'"
            return if (k > 0 && short < n) "${m(short)} short of the lamp at step $l. The next ring buries it." else "${m(n)} too many inside the lamp at step $l. It is under petals." }; if (l * l !in sums) return "The petals never came to the lamp at step $l." }
    if (end > f.rim * f.rim) return "The lamps are free, but the petals run over the 'chalk'. ${end - f.rim * f.rim} too many."; if (end < f.rim * f.rim) return "The lamps are free, but ${f.rim * f.rim - end} measures are missing to the 'chalk'."
    if (f.turn != null && !f.lit(order).last()) return "The last two baskets meet at '${f.turnOf(order)}°'. The lamp stands at ${f.turn}°."
    val l = f.lamps.first(); return "Every lamp is free! Out to step $l lie '$l\u00A0×\u00A0$l = ${l * l} measures'." }

@Composable
internal fun Pookalam(stage: Stage) { val aim = remember { floorLevel(stage.level()) }; var level by remember { mutableIntStateOf((aim - 1).coerceAtLeast(1)) }; var round by remember { mutableIntStateOf(0) }; val floor = remember(round) { Floors.make(stage.rng, level) }; val q = remember(round) { Make.petals(floor, level) }; val order = remember(round) { mutableStateListOf<Int>() }
    var turn by remember(round) { mutableStateOf(Turn.BUILD) }; var pours by remember(round) { mutableIntStateOf(0) }; var hints by remember(round) { mutableIntStateOf(0) }; var shown by remember(round) { mutableStateOf(false) }; var last by remember { mutableStateOf<Floor?>(null) }; var wins by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    LaunchedEffect(round) { stage.asked() }
    val won = turn == Turn.OVER && floor.wins(order)
    fun pour() { if (order.size != floor.need) return; if (pours == 0 && !shown) { val ok = floor.wins(order); stage.answered(q, if (ok) q.answer else floor.write(order), ok, hints, guess = listOf(0.33, 0.04, 0.015, 0.002, 0.07)[level - 1], stage = 3) }; pours++; turn = Turn.POUR }
    fun over() { turn = Turn.OVER; if (floor.wins(order)) { if (!shown) { wins++; last = floor }; sounds.good() } else sounds.thud(); buzz() }
    fun take(v: Int, at: Int = order.size) { if (turn != Turn.BUILD) return; val was = order.indexOf(v); if (was >= 0) order.removeAt(was); if (order.size < floor.need) order.add(at.coerceIn(0, order.size), v); sounds.pop() }
    fun drop(v: Int) { if (turn == Turn.BUILD && order.remove(v)) sounds.pop() }
    fun next() { level = (if (shown || pours > 2) level - 1 else if (pours == 1) level + 1 else level).coerceIn(1, Floors.LAST); round++ }
    val l = floor.lamps.first(); val help = listOf("The white middle is 'one measure', out to step 1. How many fill it out to 'step $l'?", "Out to step $l it is $l along and $l across: '$l × $l = ${l * l} measures'.", "One is there already, so the first ring takes '${l * l - 1} measures'.")
    val say = when (turn) { Turn.BUILD -> if (hints > 0) help[hints - 1] else if (pours > 0) "Change the order, and pour again." else if (floor.turn != null) "The last two baskets share the outer ring, 'clockwise' from the ray. They must meet at the lamp." else if (round == 0) (if (floor.spare > 0) "Choose ${floor.need} of ${floor.baskets.size} baskets" else "Put the baskets in order") + ", 'middle' ring first. Lamps must stand 'between' two colours, the last petals on the 'chalk'." else if (floor.spare > 0) "Leave 'one basket' behind. Every lamp between two colours, and the last petals on the chalk." else "Every lamp 'between' two colours, and the last petals on the 'chalk'."
        Turn.POUR -> "Ring after ring…"; Turn.OVER -> if (shown) "Look: out to step $l lie '$l × $l' measures, the white one too." else verdict(floor, order) }
    Place(say, EARTH, light = true, lines = 3, pad = { Reach { when (turn) {
        Turn.BUILD -> { if (hints < help.size) Pick("Hint") { hints++ }; if (pours >= 2) Pick("Show me") { shown = true; order.clear(); order.addAll(Floors.solve(floor)!!); pour() }; Go("Pour", order.size == floor.need) { pour() } }
        Turn.POUR -> Go("Pour", false) {}
        Turn.OVER -> if (won) { if (wins >= 2 || shown && round >= 2) Pick("That is enough") { stage.done(Keep.floor(last ?: floor)) }; Go("Next floor") { next() } } else { if (pours >= 3) Pick("That is enough") { stage.done(Keep.floor(last ?: floor).let { k -> if (last == null) k.copy(example = "") else k }) }; Go("Sweep and pour again") { hints = 0; turn = Turn.BUILD } } } } }) {
        CourtyardScene(stage.still, floor, round, order, turn, won, onTake = ::take, onDrop = ::drop, onEnd = ::over, onRing = { sounds.note(262.0 * Math.pow(2.0, it / 6.0)); buzz() }) } }

@Composable
private fun BoxWithConstraintsScope.CourtyardScene(still: Boolean, f: Floor, round: Int, order: List<Int>, turn: Turn, won: Boolean, onTake: (Int, Int) -> Unit, onDrop: (Int) -> Unit, onEnd: () -> Unit, onRing: (Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val awake = rememberAwake()
    val foot = 142 * d; val u = min(46 * d, min((w - 40 * d) / (2 * f.rim), (h - foot - 26 * d) / (2 * f.rim))); val rim = f.rim * u; val c = Offset(w / 2, (h - foot) / 2 + 2 * d); val hue = remember(f) { f.baskets.withIndex().associate { (i, v) -> v to PETALS[(i + round) % PETALS.size] } }
    // Every measure has the same number of petals, spread evenly: that is why the outer rings are thin.
    val total = (f.baskets.sum() + 1).coerceAtMost(f.rim * f.rim + 40); val spots = remember(u, w, h, total) { val r = Random(7); List(total) { m -> List(2) { half -> List(EACH / 2) { i -> val k = m * EACH + i * 2 + half; val g = k * 137.508; c + way((g % 360).toFloat()) * (sqrt((k + 0.5) / EACH).toFloat() * u) + Offset((r.nextFloat() - 0.5f) * 2 * d, (r.nextFloat() - 0.5f) * 2 * d) } } } }
    var poured by remember(round) { mutableFloatStateOf(0f) }; val sums = f.sums(order); var held by remember(round) { mutableStateOf<Int?>(null) }; var at by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(turn) { if (turn == Turn.BUILD) poured = 0f; if (turn == Turn.POUR && still) { poured = order.size.toFloat(); onEnd() } }
    val time by rememberFrames(!still, awake) { dt -> if (turn == Turn.POUR) { val was = poured.toInt(); poured = min(order.size.toFloat(), poured + dt / 0.72f); if (poured.toInt() != was) onRing(poured.toInt()); if (poured >= order.size) onEnd() } }; if (turn == Turn.POUR) awake.stir()
    val n = f.need; val cell = min(56 * d, (w - 16 * d) / n); val qx = w / 2 - cell * n / 2; val qy = h - 104 * d; val sc = min(54 * d, (w - 12 * d) / f.baskets.size); val sx = w / 2 - sc * f.baskets.size / 2; val sy = h - 34 * d
    fun slot(i: Int) = Offset(qx + (i + 0.5f) * cell, qy)
    fun shelf(i: Int) = Offset(sx + (i + 0.5f) * sc, sy)
    fun home(v: Int) = order.indexOf(v).let { if (it >= 0) slot(it) else shelf(f.baskets.indexOf(v)) }
    fun lampAt(i: Int) = if (i < f.lamps.size) c + way(145f + 150f * i + 30f * (round % 4)) * (f.lamps[i] * u) else c + way(90f - f.turn!!) * ((f.lamps.last() + f.rim) / 2f * u)
    val build = turn == Turn.BUILD; val lit = f.lit(order)
    val says = "A round floor, ${f.rim} steps from its middle to the chalk. Lamps at step ${f.lamps.joinToString(" and step ")}" + (f.turn?.let { ", and one in the outer ring, $it degrees round" } ?: "") + ". ${f.need} of ${f.baskets.size} baskets are poured." + if (order.isEmpty()) " Nothing is chosen yet." else " Order: ${order.joinToString(", ")}."
    // Three sheets: the floor is drawn again only when it changes, the flames while they flicker, the baskets while one is carried.
    Canvas(Modifier.fillMaxSize().graphicsLayer().testTag("floor").semantics { contentDescription = says }.wakes(awake).fingerFor(turn, onDown = { p -> val v = if (!build) null else f.baskets.minByOrNull { (home(it) - p).getDistance() }?.takeIf { (home(it) - p).getDistance() < 34 * d }; held = v; at = p; v != null }, onMove = { p, _ -> at = p },
        onUp = { p, tapped -> val v = held; held = null; if (v != null) { if (tapped) { if (v in order) onDrop(v) else onTake(v, order.size) } else if (abs(p.y - qy) < 40 * d) onTake(v, ((p.x - qx) / cell).toInt().coerceIn(0, n - 1)) else if (p.y > qy + 34 * d) onDrop(v) } })) {
        for (i in 0 until 60) { val (a, b) = petal(i, 60); drawCircle(Color.Black.copy(alpha = 0.10f), (1 + i % 3) * d, Offset((b * w).toFloat(), (a * h).toFloat())) }
        drawCircle(Color.Black.copy(alpha = 0.16f), rim + 9 * d, c)
        // Poured rings, the outermost first; the last two of a turned floor share theirs.
        val full = poured.toInt(); val part = poured - full; fun filled(i: Int) = if (i < full) 1f else if (i == full) ease(part) else 0f
        val pair = f.turn != null && order.size == n; val rings = if (pair) order.size - 2 else order.size
        if (pair && poured > rings) { val lo = sqrt(sums[rings].toFloat()) * u; val hi = sqrt(sums[order.size].toFloat()) * u; val a = 360f * order[rings] / (order[rings] + order[rings + 1]); for ((i, from, sweep) in listOf(Triple(rings, 90f, a), Triple(rings + 1, 90f - a, 360f - a))) { val go = sweep * filled(i); if (go > 0.2f) { pens.a.wedge(c, lo, hi, from - go, go); drawPath(pens.a, hue[order[i]]!!) } } }
        for (i in rings - 1 downTo 0) { val k = filled(i); if (k > 0) drawCircle(hue[order[i]]!!, sqrt(sums[i] + order[i] * k) * u, c) }
        drawCircle(WHITE, u, c); if (u >= 17 * d) plate(set, "1", c + way(if (f.turn != null) 250f else 70f) * (u * 0.5f), Hue.ink, d, 14f, WHITE)
        fun sprinkle(m: Int, color: Color) { drawPoints(spots[m][0], PointMode.Points, Color.White.copy(alpha = 0.34f), 6.5f * d, StrokeCap.Round); drawPoints(spots[m][1], PointMode.Points, Color(0xFF3A1020).copy(alpha = 0.20f), 6 * d, StrokeCap.Round) }
        sprinkle(0, WHITE); var m = 1; for (i in 0 until rings) { val k = (order[i] * filled(i)).toInt(); for (j in 0 until k) if (m + j < spots.size) sprinkle(m + j, WHITE); m += order[i] }; if (pair && poured >= order.size) for (j in m until min(spots.size, sums.last())) sprinkle(j, WHITE)
        if (won) for (l in f.lamps) drawCircle(Color.White, l * u, c, style = Stroke(2.6f * d))
        // Chalk: the rim, and a rule from the middle to it, with its steps.
        drawCircle(Hue.chalk, rim, c, style = Stroke(3 * d, pathEffect = if (poured > 0) null else pens.long)); val ray = if (f.turn != null) 90f else -90f; val z = way(ray); val side = Offset(-z.y, z.x); drawLine(Color(0xFF1D1D12), c, c + z * rim, 4.4f * d); drawLine(Hue.chalk, c, c + z * rim, 2.2f * d)
        for (i in 0..f.rim) { val o = c + z * (i * u); drawCircle(Color(0xFF1D1D12), 4.6f * d, o); drawCircle(Hue.chalk, 3.2f * d, o); if (i > 0) plate(set, "$i", o + side * (if (ray > 0) -12 * d else 12 * d), Hue.ink, d, 12f) }
        if (f.turn != null) for (i in 0 until 12) { val o = way(90f - 30 * i); drawLine(Hue.chalk, c + o * (rim + 3 * d), c + o * (rim + 9 * d), 2 * d) }
        // Whose ring is whose, in numbers as well as colours, where a number has room.
        if (turn == Turn.OVER) { val dir = if (f.turn != null) 268f else 62f; for (i in 0 until rings) { val a = sqrt(sums[i].toFloat()) * u; val b = sqrt(sums[i + 1].toFloat()) * u; if (b - a >= 13 * d) plate(set, "${order[i]}", c + way(dir) * ((a + b) / 2), Hue.ink, d, 13f, WHITE) }
            if (pair) { val a = 360f * order[rings] / (order[rings] + order[rings + 1]); val mid = (sqrt(sums[rings].toFloat()) + sqrt(sums[order.size].toFloat())) / 2 * u; plate(set, "${order[rings]}", c + way(90f - a * 0.32f) * mid, Hue.ink, d, 13f, WHITE); plate(set, "${order[rings + 1]}", c + way(90f - a - (360f - a) * 0.62f) * mid, Hue.ink, d, 13f, WHITE) } }
        if (turn != Turn.OVER) for (l in f.lamps) drawCircle(BRASS.copy(alpha = 0.55f), l * u, c, style = Stroke(1.6f * d, pathEffect = pens.fine)) }
    Canvas(Modifier.fillMaxSize()) { val full = poured.toInt(); val part = poured - full; fun filled(i: Int) = if (i < full) 1f else if (i == full) ease(part) else 0f
        for (i in 0 until f.lamps.size + if (f.turn != null) 1 else 0) { val o = lampAt(i); val covered = if (i < f.lamps.size) { val r2 = f.lamps[i] * f.lamps[i]; var run = 1f; var over = false; for (j in order.indices) { val a = run; run += order[j] * filled(j); if (a < r2 - 0.01f && run > r2 + 0.01f) over = true }; over } else turn == Turn.OVER && !lit[i]
            if (won) drawCircle(Color(0xFFFFD98A).copy(alpha = 0.30f), (30 + 3 * sin(time * 4 + i)) * d, o)
            lamp(o, d, covered, time + i * 1.7f); if (i >= f.lamps.size && build) plate(set, "${f.turn}°", o + Offset(0f, 24 * d), Hue.deep, d, 13f) } }
    if (turn != Turn.OVER) Canvas(Modifier.fillMaxSize()) {
        // The row in which they will be poured, and the shelf.
        for (i in 0 until n) { val o = slot(i); drawRoundRect(Color.Black.copy(alpha = 0.22f), o - Offset(cell / 2 - 3 * d, 27 * d), Size(cell - 6 * d, 54 * d), CornerRadius(12 * d)); drawRoundRect(Hue.chalk.copy(alpha = 0.5f), o - Offset(cell / 2 - 3 * d, 27 * d), Size(cell - 6 * d, 54 * d), CornerRadius(12 * d), style = Stroke(1.6f * d, pathEffect = pens.fine)); if (i >= order.size) { val b = set.set("${i + 1}", display(17.sp, Hue.chalk.copy(alpha = 0.75f))); b.draw(this, o - Offset(b.w / 2, b.h / 2)) } }
        if (f.turn != null) { val a = slot(n - 2); val b = slot(n - 1); drawLine(Hue.chalk, a - Offset(cell / 2 - 8 * d, 32 * d), b + Offset(cell / 2 - 8 * d, -32 * d), 3 * d, StrokeCap.Round) }
        drawRoundRect(Color(0xFF7A4E2C), Offset(6 * d, h - 10 * d), Size(w - 12 * d, 7 * d), CornerRadius(3 * d))
        for (v in f.baskets.sortedBy { if (it == held) 1 else 0 }) { val i = order.indexOf(v); if (!build && i >= 0 && i < poured) continue; basket(if (v == held) at else home(v), if (v == held) 48 * d else min(46 * d, min(cell, sc) - 4 * d), v, hue[v]!!, set, d, v == held) } }
    if (build) for (v in f.baskets) QuietSpot(if (v in order) "Basket of $v, number ${order.indexOf(v) + 1}" else "Basket of $v", home(v)) { if (v in order) onDrop(v) else onTake(v, order.size) }
    if (turn == Turn.OVER && won) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { val s = f.stops; var used = 0
        val parts = s.mapIndexed { i, goal -> val from = if (i == 0) 1 else s[i - 1]; val take = ArrayList<Int>(); var run = from; while (used < order.size && run < goal) { take += order[used]; run += order[used++] }; Triple(from, goal, take) }
        for ((i, p) in parts.withIndex().toList().takeLast(3)) { val a = if (i == 0) 1 else if (i - 1 < f.lamps.size) f.lamps[i - 1] else f.rim; val b = if (i < f.lamps.size) f.lamps[i] else f.rim; Sum("$b × $b − " + (if (a == 1) "1" else "$a × $a") + " = '${p.second - p.first}'" + if (p.third.size > 1) " = ${p.third.joinToString(" + ")}" else "", 16) } } }

private fun DrawScope.lamp(o: Offset, d: Float, out: Boolean, t: Float) { val b = 0.5f + 0.5f * sin(t * 6f); if (!out) { drawCircle(Color(0xFFFFC04A).copy(alpha = 0.20f), (21 + 2 * b) * d, o) }; drawCircle(Color(0x66000000), 11 * d, o + Offset(1.5f * d, 2.5f * d)); drawCircle(if (out) Color(0xFF6B5A3A) else BRASS, 10.5f * d, o); drawCircle(if (out) Color(0xFF3E3424) else Color(0xFF8A5A17), 7 * d, o)
    if (out) { drawLine(Color.White, o - Offset(4 * d, 4 * d), o + Offset(4 * d, 4 * d), 2.4f * d, StrokeCap.Round); drawLine(Color.White, o + Offset(-4 * d, 4 * d), o + Offset(4 * d, -4 * d), 2.4f * d, StrokeCap.Round) } else { drawOval(Color(0xFFFF8A1F), o - Offset(4 * d, (11 + 2 * b) * d), Size(8 * d, (15 + 2 * b) * d)); drawOval(Color(0xFFFFF0A8), o - Offset(2 * d, (6 + b) * d), Size(4 * d, 9 * d)) } }
private fun DrawScope.basket(o: Offset, w: Float, v: Int, hue: Color, set: GeoSetter, d: Float, held: Boolean) { val hw = w / 2; if (held) drawOval(Color(0x55000000), o + Offset(-hw, hw * 0.7f), Size(w, hw * 0.5f)); val heap = hw * (0.55f + 0.45f * sqrt(min(v, 25) / 25f)); drawOval(hue, o - Offset(heap, hw * 0.52f + heap * 0.55f), Size(2 * heap, heap * 1.3f)); for (i in 0 until 7) drawCircle(if (i % 2 == 0) Color.White.copy(alpha = 0.35f) else Color(0x333A1020), 2.4f * d, o + Offset(heap * (-0.66f + 0.22f * i), -hw * 0.52f - heap * (if (i % 2 == 0) 0.20f else 0.02f)))
    drawRoundRect(Color(0xFF8A5A2B), o + Offset(-hw * 0.92f, -hw * 0.42f), Size(w * 0.92f, hw * 1.25f), CornerRadius(hw * 0.4f)); drawRoundRect(Color(0xFFB9803F), o + Offset(-hw, -hw * 0.5f), Size(w, hw * 0.34f), CornerRadius(hw * 0.17f)); for (i in 1..4) drawLine(Color(0x55401F08), o + Offset(-hw * 0.92f + w * 0.92f * i / 5, -hw * 0.16f), o + Offset(-hw * 0.92f + w * 0.92f * i / 5, hw * 0.8f), 1.2f * d)
    plate(set, "$v", o + Offset(0f, hw * 0.34f), Hue.ink, d, 16f, WHITE) }
