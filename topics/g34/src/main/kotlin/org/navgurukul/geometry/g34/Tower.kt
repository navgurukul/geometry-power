package org.navgurukul.geometry.g34

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** How a size lies: out from the middle, straight up, or along the slope. */
internal enum class Sign { REACH, UP, SLOPE }
/** The sizes on a pot, each with the sign that says which one it is. */
internal val Pot.signs: List<Pair<Sign?, String>> get() = when { sort == Sort.BALL || sort == Sort.BOWL -> listOf(Sign.REACH to "$a"); slope > 0 -> listOf(Sign.REACH to "$a", Sign.SLOPE to "$slope"); round -> listOf(Sign.REACH to "$a", Sign.UP to "$h"); else -> listOf(null to "$a×$b", Sign.UP to "$h") }
private val FLAT_KEY = listOf(listOf(Sign.UP to "height")); private val ROUND_KEY = listOf(listOf(Sign.REACH to "reach"), listOf(Sign.UP to "height")); private val SLOPE_KEY = listOf(Sign.SLOPE to "slope")
private val DISC = Body(Sort.CAN, 1, h = 1); private val STANDS = Color(0xFF0A4A83); private val LEANS = Color(0xFF9E2A0A)
/** Sizes in a row with their signs, from [at] on, the middle of the left edge; gives how wide they are, and only measures when [at] is null. */
private fun DrawScope.tagged(all: List<Pair<Sign?, String>>, geo: GeoSetter, style: TextStyle, u: Float, at: Offset?): Float { var x = 0f; for ((q, one) in all.withIndex()) { val (sign, text) = one; if (q > 0) x += 7 * u; val b = geo.set(text, style); val w = when (sign) { null -> 0f; Sign.REACH -> 13 * u; Sign.UP -> 7 * u; Sign.SLOPE -> 11 * u }
        if (at != null && sign != null) { val c = at + Offset(x, 0f); val h = 6.5f * u; when (sign) { Sign.REACH -> { drawLine(style.color, c + Offset(2 * u, 0f), c + Offset(w - u, 0f), 2 * u); drawCircle(style.color, 2.8f * u, c + Offset(2.8f * u, 0f)); drawLine(style.color, c + Offset(w - u, -4 * u), c + Offset(w - u, 4 * u), 2 * u) }; Sign.UP -> { val m = c + Offset(w / 2, 0f); drawLine(STANDS, m - Offset(0f, h), m + Offset(0f, h), 2.4f * u); for (s in listOf(-1, 1)) drawLine(STANDS, m + Offset(-3 * u, s * h), m + Offset(3 * u, s * h), 2 * u) }; Sign.SLOPE -> drawLine(LEANS, c + Offset(1.5f * u, h), c + Offset(w - 1.5f * u, -h), 2.8f * u, StrokeCap.Round) } }
        if (sign != null) x += w + 3 * u; if (at != null) b.draw(this, at + Offset(x, -b.h / 2)); x += b.w }; return x }
internal val Pot.told get() = when { sort == Sort.BALL -> "ball, reach $a"; sort == Sort.BOWL -> "half ball, reach $a"; slope > 0 -> "cone, reach $a, slope $slope"; round -> "${sort.word}, reach $a, $h tall"; else -> "${sort.word}, $a by $b, $h tall" } + if (down) ", tip down" else ""
/** How high [part] of its filling stands in a pot, from 0 to 1. */
internal fun Pot.stand(part: Double): Double { val q = part.coerceIn(0.0, 1.0); return when { sort.pointed -> if (down) cbrt(q) else 1 - cbrt(1 - q); sort == Sort.BALL || sort == Sort.BOWL -> { val top = if (sort == Sort.BALL) 2.0 else 1.0; var lo = 0.0; var hi = top; repeat(24) { val m = (lo + hi) / 2; if (m * m * (3 - m) / (if (sort == Sort.BALL) 4 else 2) < q) lo = m else hi = m }; hi / top }; else -> q } }
private val COPPER = Color(0xFFC9682E); private val STEEL = Color(0xFF9FB4BF); private val FLOW = Color(0xFF1F8FE0)

/** What the first pour shows: whether someone took a pot for as big as the water that comes to it. */
internal class Weigh(clock: Clock, plan: List<List<Int>>) { private val met: List<Pair<Pot, Int>> = run { val m = if (plan.size == 1) 0 else clock.meets(plan[0], plan[1]) ?: clock.rows.size; clock.rows.indices.flatMap { r -> if (plan.size > 1 && r >= m) listOf(clock.rows[r][plan[0][r]] to clock.amounts.sum()) else plan.indices.map { clock.rows[r][plan[it][r]] to clock.amounts[it] } } }
    private val off = met.firstOrNull { it.first.thirds != it.second }; private val told = off ?: met.firstOrNull { it.first.sort.pointed } ?: met[0]; val pot = told.first; val water = told.second
    private fun more(cap: Int) = if (water == cap) Make.SAME else if (water > cap) Make.LEFT else Make.RIGHT
    val q = Q(Make.WHICH, if (pot.sort.pointed) 0.35 else 0.20, more(pot.thirds), if (!pot.sort.pointed) emptyMap() else listOf(Bug.NO, Bug.HALF, Bug.SLANT).filter { it != Bug.SLANT || pot.slope > 0 }.associateWith { more(pot.by(it)) }, Task.Which(Body(Sort.CAN, 1, h = 1), Body(Sort.CAN, 1, h = 1)), 2)
    /** They sent the water there, so they took the pot for just as big. */ val given = Make.SAME }

/** HANG: the learner changes the pots of a clock; then the way through it has to be found and poured like any other. */
private enum class Play2 { PLAN, FLOW, STUCK, SHORT, RUNG, HANG }
/** An old water clock on a tower. Each pot tips only when it is full to the brim, and the bell needs every drop: find the one way down through pots that all hold just as much. */
@Composable internal fun TowerGame(stage: Stage) { val air = Air.TOWER; val rng = stage.rng; val sounds = LocalSounds.current; val awake = rememberAwake(); val scene = remember { stage.scene() }
    var level by remember { mutableIntStateOf((1 + stage.level() * 3.2).toInt().coerceIn(1, 4)) }; val slopes = stage.knows("g22"); var clock by remember { mutableStateOf(Clock.make(level, rng, slopes)) }; var plan by remember { mutableStateOf(List(clock.amounts.size) { emptyList<Int>() }) }; var now by remember { mutableStateOf(Play2.PLAN) }; var run by remember { mutableStateOf<Pour?>(null) }; var t by remember { mutableFloatStateOf(0f) }; var pours by remember { mutableIntStateOf(0) }; var wins by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; var best by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf<List<Int>?>(null) }
    val two = clock.amounts.size == 2; val turn = plan.indexOfFirst { it.size < clock.rows.size }.let { if (it < 0) plan.lastIndex else it }; val ready = plan.all { it.size == clock.rows.size } && (!two || clock.meets(plan[0], plan[1]) != null); val need = clock.amounts.sum() / 3; val unit = if (clock.level <= 2) "" else " discs"
    fun fresh(l: Int) { level = l; clock = if (l >= 6) Clock.draft(rng) else Clock.make(l, rng, slopes); plan = List(clock.amounts.size) { emptyList() }; now = if (l >= 6) Play2.HANG else Play2.PLAN; run = null; t = 0f; pours = 0; note = ""; stage.asked() }
    fun choose(r: Int, i: Int) { if (now == Play2.HANG) { clock = clock.swapped(r, i, rng); note = ""; sounds.pop(); return }; if (now == Play2.STUCK || now == Play2.SHORT) { now = Play2.PLAN; run = null; t = 0f }; if (now != Play2.PLAN) return; note = ""; var k = turn; if (two && plan.all { it.size == clock.rows.size }) k = 1; val w = plan[k]; val fits = r <= w.size && (r == 0 || i in clock.below(r - 1, w[r - 1]))
        if (!fits) { note = if (r > w.size) "Water starts at the top. Choose a pot in row ${w.size + 1}." else "A pot can only tip into the two just 'below' it."; return }; if (two && k == 1 && r == 0 && plan[0].firstOrNull() == i) { note = "Each bucket needs its own pot in the first row."; return }
        var next = w.take(r) + i; if (two && k == 1 && plan[0][r] == i) next = next + plan[0].drop(r + 1); plan = plan.mapIndexed { q, old -> if (q == k) next else if (two && k == 0 && q == 1) emptyList() else old }; sounds.note(260.0 + 40 * r); awake.stir() }
    /** Someone says the clock they hung is ready: it is when just one way rings. Which one is theirs to find. */
    fun hung() { val n = clock.winners().size; if (n == 1) { now = Play2.PLAN; note = ""; sounds.good(); stage.asked() } else { note = if (n == 0) "No way rings yet. Each row needs a pot for just '$need', one below the other." else "$n ways ring: too easy. Change one more pot."; sounds.thud() } }
    fun pour() { val p = clock.pour(plan); pours++; if (pours == 1) Weigh(clock, plan).let { stage.answered(it.q, it.given, guess = 0.1, stage = if (level >= 4) 3 else 2) }; run = p; t = 0f; now = Play2.FLOW; awake.stir(); best = max(best, need) }
    val time = rememberFrames(awake = awake) { dt -> if (now == Play2.FLOW) { awake.stir(); val steps = run!!.steps.size; val was = t.toInt(); t = if (stage.still) steps.toFloat() else min(steps.toFloat(), t + dt * 1.25f); if (t.toInt() != was && t < steps) sounds.note(300.0 + 50 * t.toInt()); if (t >= steps) { val p = run!!; if (p.rings) { now = Play2.RUNG; wins++; sounds.good() } else { now = if (p.stuck != null) Play2.STUCK else Play2.SHORT; sounds.thud() } } } }
    val stuck = run?.stuck; val pot = stuck?.let { clock.rows[it.row][it.pot] }; val win = remember(clock) { clock.winners().firstOrNull() }
    val say = when (now) { Play2.PLAN -> note.ifEmpty { if (two && plan[0].size == clock.rows.size && plan[1].size < clock.rows.size) "Now the 'right' bucket. Its way must join the other one." else if (ready) "Is every pot filled just to the brim? Then pour." else if (plan[0].isEmpty()) (if (two) "Trace a way for each bucket. They must 'meet', and bring all $need." else if (level >= 6) "Just 'one' way rings now. Trace it, and let ${scene.who} hear it." else if (wins > 0 || level > 1) "Trace a way down through pots that all hold just '$need$unit'." else "A pot tips only when 'full'. Trace a way for all '$need' to the bell.") else "On to the next row. Each pot tips into one of the two below it." }
        Play2.FLOW -> "Down it goes."
        Play2.STUCK -> "${stuck!!.got / 3} in a pot for '${pot!!.holds}': it never fills, so it never tips." + if (pours >= 2 && pot.sort.pointed) " A point leaves only a third." else ""
        Play2.SHORT -> "The rest ran over. Only '${run!!.fell / 3}' reached the bell, and it needs all $need."
        Play2.RUNG -> if (two) "${clock.amounts[0] / 3} and ${clock.amounts[1] / 3} met and made '$need'. Noon!" else listOf("Every pot held just '$need$unit'. Noon!", "'$need' all the way down. The whole town hears it.", "Brim to brim, '$need' each time. Noon!")[wins % 3]
        Play2.HANG -> note.ifEmpty { "Hang a clock for ${scene.who}. Tap pots until just 'one' way rings." } }
    Place(say, air, high = 72, pad = { Reach { when (now) { Play2.PLAN -> { if (pours >= 3 && plan[0].isEmpty() && win != null) Soft("Show the first pot", air) { choose(0, win[0][0]) }; if (plan[0].isNotEmpty()) Soft("Clear", air) { plan = plan.map { emptyList() }; note = "" }; if (wins > 0 && plan[0].isEmpty()) Soft("Stop here", air) { stage.done(Keep.clock(wins, best)) }; Go("Pour", ready) { pour() } }
        Play2.FLOW -> Go("Pour", false) {}; Play2.STUCK, Play2.SHORT -> { Soft("Stop here", air) { stage.done(Keep.clock(wins, best)) }; Go("Another way") { now = Play2.PLAN; run = null; t = 0f; plan = plan.map { emptyList() } } }
        Play2.RUNG -> if (level >= 6) Go("Keep this") { stage.done(Keep.clock(wins, best, true)) } else { Soft("Stop here", air) { stage.done(Keep.clock(wins, best)) }; Go(if (level >= 5) "Hang my own" else "Another clock") { fresh(min(6, level + 1)) } }
        Play2.HANG -> { Soft("Stop here", air) { stage.done(Keep.clock(wins, best)) }; Go("One way rings") { hung() } } } } }) { val box = constraints.box(); val u = px(); val geo = rememberGeo(); val pen = remember { Pen() }; val font = LocalDensity.current.fontScale; val shown = clock; val plans = plan; val ran = run; val rows = shown.rows.size; val head = 50 * u; val foot = 46 * u; val rowH = min(122 * u, (box.height - head - foot) / rows); val cell = box.width / 4; val topY = head + (box.height - head - foot - rowH * rows) / 2
        fun mid(r: Int, i: Int) = Offset(cell * (i + 0.5f + (4 - shown.rows[r].size) / 2f), topY + 4 * u + (rowH - 28 * u) * 0.52f + rowH * r)
        val k = remember(shown, box) { val all = shown.rows.flatten(); min((rowH - 39 * u) / all.maxOf { it.tall + (if (it.round) 0.52f * it.a else 0.18f * (it.a + it.b)) }, (cell - 14 * u) / all.maxOf { if (it.round) 2f * it.a else 0.86f * it.a + 0.5f * it.b }) }; val small = (17f / max(1f, font / 1.12f)).sp; val signs = remember(shown) { shown.rows.map { l -> l.map { it.signs } } }; val solids = remember(shown) { shown.rows.map { l -> l.map { Body(it.sort, it.a, it.b, it.h) to if (it.down) Lay.over(V3(0.0, 0.0, it.h.toDouble())) else Lay() } } }
        fun hit(at: Offset): Pair<Int, Int>? { val r = ((at.y - topY) / rowH).toInt(); if (at.y < topY || r !in shown.rows.indices) return null; val i = shown.rows[r].indices.minBy { abs(mid(r, it).x - at.x) }; return if (abs(mid(r, i).x - at.x) < cell * 0.5f) r to i else null }
        /** A finger that passes over a pot takes it into the way, once. */
        fun over(at: Offset) { if (now != Play2.PLAN) return; hit(at)?.let { (r, i) -> if ((at - mid(r, i)).getDistance() < 32 * u && held != listOf(r, i) && plan[turn].getOrNull(r) != i) { held = listOf(r, i); choose(r, i) } } }
        val bucketX = shown.amounts.indices.map { q -> if (two) box.width * (0.25f + 0.5f * q) else box.width / 2 }
        Canvas(Modifier.fillMaxSize().testTag("clock").wakes(awake).semantics { contentDescription = "A water clock with $rows rows of pots. ${if (two) "Buckets of ${shown.amounts[0] / 3} and ${shown.amounts[1] / 3}" else "A bucket of $need"} above, a bell below." }.fingerFor(now to level, { at -> held = null; if (now == Play2.FLOW || now == Play2.RUNG) false else { over(at); true } }, { at, _ -> over(at) }, { at, tapped -> if (tapped && held == null) hit(at)?.let { (r, i) -> choose(r, i) } })) { val ink = air.ink; tower(u, box)
            // The way that is chosen, as a line of rope.
            for ((q, w) in plans.withIndex()) if (w.isNotEmpty()) { var p = Offset(bucketX[q], 36 * u); for ((r, i) in w.withIndex()) { val c = mid(r, i); drawLine(Color(0xFF8C1F0A).copy(alpha = 0.75f), p, c, 4 * u, StrokeCap.Round, if (q == 1) DASHED else null); p = c }; if (w.size == rows) drawLine(Color(0xFF8C1F0A).copy(alpha = 0.75f), p, Offset(box.width / 2, box.height - foot + 6 * u), 4 * u, StrokeCap.Round) }
            for (r in 0 until rows) drawLine(Color(0xFF8A5A2B), Offset(5 * u, topY + rowH * r + 2 * u), Offset(size.width - 5 * u, topY + rowH * r + 2 * u), 3.4f * u)
            for ((r, row) in shown.rows.withIndex()) for ((i, p) in row.withIndex()) { val c = mid(r, i); val on = plans.any { it.getOrNull(r) == i }; val j = ran?.steps?.indexOfFirst { it.row == r && it.pot == i } ?: -1; val part = if (j < 0) 0f else (t - j).coerceIn(0f, 1f); val step = if (j >= 0) ran!!.steps[j] else null
                val fillTo = if (step == null) 0.0 else { val full = min(1.0, step.got / p.thirds.toDouble()); if (step.tips) (if (part < 0.55f) full * part / 0.55 else full * (1 - (part - 0.55) / 0.45)) else full * part }; val tip = if (step?.tips == true && part > 0.55f && part < 1f) sin((part - 0.55f) / 0.45f * PI.toFloat()) * 38f else 0f; val to = step?.let { ran!!.steps.getOrNull(j + 1) }?.let { mid(it.row, it.pot).x } ?: (box.width / 2)
                for (s in listOf(-1, 1)) { val x = c.x + s * p.a * k * (if (p.sort.pointed && !p.down || p.sort == Sort.BALL) 0.06f else if (p.round) 0.8f else 0.3f); drawLine(ink.copy(alpha = 0.5f), Offset(x, topY + rowH * r + 3 * u), Offset(x, c.y - p.tall * k * 0.46f), 1.3f * u) }; rotate(if (to < c.x) -tip else tip, c) { pot(p, solids[r][i].first, solids[r][i].second, c, k, if (on) 1f else 0.0f, fillTo, step != null && !step.tips, pen, u, ink) }
                val said = if (step != null && (part >= 1f || now != Play2.FLOW)) listOf(null to "holds ${p.holds}") else signs[r][i]; val style = display(small, Color(0xFF2B1503)); val wide = tagged(said, geo, style, u, null); val high = geo.set("0", style).h + 9 * u; val o = Offset(c.x - wide / 2, topY + rowH * (r + 1) - high / 2 - 3 * u); drawRoundRect(if (on) Color(0xFFFFE08A) else Color(0xCCFFF6DF), o - Offset(5 * u, high / 2), Size(wide + 10 * u, high), CornerRadius(6 * u)); tagged(said, geo, style, u, o)
                if (step?.tips == true && part in 0.6f..0.98f) { val d = ran!!.steps.getOrNull(j + 1); val e = if (d != null) mid(d.row, d.pot) - Offset(0f, 18 * u) else Offset(box.width / 2, box.height - foot + 8 * u); drawLine(FLOW, c, c + (e - c) * ((part - 0.55f) / 0.4f).coerceAtMost(1f), 5 * u, StrokeCap.Round) } }
            for ((q, a) in shown.amounts.withIndex()) { val c = Offset(bucketX[q], 22 * u); val left = ran == null; pen.a.rewind(); pen.a.moveTo(c.x - 26 * u, c.y - 17 * u); pen.a.lineTo(c.x + 26 * u, c.y - 17 * u); pen.a.lineTo(c.x + 20 * u, c.y + 17 * u); pen.a.lineTo(c.x - 20 * u, c.y + 17 * u); pen.a.close(); drawPath(pen.a, if (left) FLOW else Color(0xFFD9C7A8)); drawPath(pen.a, ink, style = Stroke(2 * u)); write(geo, "${a / 3}", c, display(20.sp, if (left) Color.White else ink)) }
            if (shown.level > 2) { val x = if (two) box.width / 2 else 58 * u; val lean = signs.any { l -> l.any { s -> s.any { it.first == Sign.SLOPE } } }; val y = (if (lean) 14 else 22) * u; val o = See(Offset(x - 28 * u, y + 6 * u), 11 * u, 0.0, 20.0); if (lean) tagged(SLOPE_KEY, geo, display(small, ink), u, Offset(x - 35 * u, 38 * u)); body(o, Lay(), DISC, 1.0, FLOW, ink, pen); write(geo, "1 disc", Offset(x + 14 * u, y), display(small, ink)) }
            // What the small signs on the pots mean.
            if (!two) { val style = display(small, ink); val key = if (shown.level <= 2) FLAT_KEY else ROUND_KEY; val high = 20 * u * max(1f, font / 1.12f); val left = box.width - 10 * u - key.maxOf { tagged(it, geo, style, u, null) }; for ((q, w) in key.withIndex()) tagged(w, geo, style, u, Offset(left, 24 * u + (q - (key.size - 1) / 2f) * high)) }
            bell(Offset(box.width / 2, box.height - foot + 24 * u), u, if (now == Play2.RUNG && !stage.still) sin(time.value * 14) * 12f else 0f, now == Play2.RUNG, pen) }
        for ((r, row) in shown.rows.withIndex()) for ((i, p) in row.withIndex()) QuietSpot("Row ${r + 1}, pot ${i + 1}: ${p.told}", mid(r, i), 60.dp, enabled = now != Play2.FLOW && now != Play2.RUNG) { choose(r, i) } } }
private fun DrawScope.tower(u: Float, box: Size) { val c = Color(0x24592F08); var y = 0f; var k = 0; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1.4f * u); var x = if (k % 2 == 0) 0f else 46 * u; while (x < size.width) { drawLine(c, Offset(x, y), Offset(x, y + 44 * u), 1.4f * u); x += 92 * u }; y += 44 * u; k++ }; for (x in listOf(5 * u, box.width - 5 * u)) drawLine(Color(0xFF8A5A2B), Offset(x, 0f), Offset(x, box.height), 6 * u) }
private fun DrawScope.bell(c: Offset, u: Float, swing: Float, rings: Boolean, pen: Pen) = rotate(swing, c - Offset(0f, 22 * u)) { val p = pen.a.apply { rewind(); moveTo(c.x - 24 * u, c.y + 14 * u); cubicTo(c.x - 14 * u, c.y + 6 * u, c.x - 17 * u, c.y - 18 * u, c.x, c.y - 19 * u); cubicTo(c.x + 17 * u, c.y - 18 * u, c.x + 14 * u, c.y + 6 * u, c.x + 24 * u, c.y + 14 * u); close() }; drawCircle(Color(0xFF6B4410), 5 * u, c + Offset(0f, 15 * u)); drawPath(p, if (rings) Color(0xFFFFCB3D) else Color(0xFFD39A2C)); drawPath(p, Color(0xFF6B4410), style = Stroke(2 * u)); if (rings) for (s in listOf(-1, 1)) for (q in 1..2) drawArc(Color(0xFF8C1F0A), if (s < 0) 140f else -40f, 80f, false, c - Offset((26 + 9 * q) * u, (18 + 6 * q) * u), Size((52 + 18 * q) * u, (36 + 12 * q) * u), style = Stroke(2.4f * u, cap = StrokeCap.Round)) }
/** One hanging pot, its middle at [c], [k] pixels a step, [fill] of its height full. */
private fun DrawScope.pot(p: Pot, body: Body, lay: Lay, c: Offset, k: Float, on: Float, part: Double, stuck: Boolean, pen: Pen, u: Float, ink: Color) { val tall = p.tall; val flat = !p.round; val see = See(c + Offset(0f, tall * k * 0.46f), k, if (flat) 28.0 else 0.0, 15.0); val metal = if (p.sort.pointed) COPPER else if (p.sort == Sort.BALL || p.sort == Sort.BOWL) Color(0xFFE0B04A) else STEEL
    if (on > 0) drawCircle(Color(0x59FFE9A8), max(26 * u, tall * k * 0.62f), c)
    val h = if (part > 0.002) p.stand(part) else 0.0; body(see, lay, body, h, FLOW, ink, pen, glass = metal.let { Color(it.red, it.green, it.blue, 1f) }, fromTip = p.down, strong = 0.95f); if (stuck && part > 0) drawCircle(Color(0xFF8C1F0A), max(24 * u, tall * k * 0.66f), c, style = Stroke(2.4f * u, pathEffect = DASHED)) }
