package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// The Goat Who Liked Sugar Cane. Eat just enough canes that no three left in the yard can close into a pen.

private fun evening(night: Float) = Brush.verticalGradient(0f to lerp(Color(0xFFFFDC96), Color(0xFF16203F), night), 0.16f to lerp(Color(0xFFF9BE72), Color(0xFF223058), night), 0.27f to lerp(Color(0xFFE3B871), Color(0xFF2B3A58), night), 1f to lerp(Color(0xFFC9A257), Color(0xFF1D2B40), night))
/** Tufts, a low sun, and at night a moon and stars. */
private fun DrawScope.yard(night: Float, u: Float) { val r = Random(8); repeat(34) { val p = Offset(r.nextFloat() * size.width, (0.10f + 0.88f * r.nextFloat()) * size.height); val c = lerp(Color(0xFFAF8A3C), Color(0xFF324a52), night).copy(alpha = 0.65f); for (i in -1..1) drawLine(c, p, p + Offset(4f * i * u, -(6 + 2 * (i and 1)) * u), 1.5f * u, StrokeCap.Round) }
    if (night > 0.02f) { val m = Offset(size.width - 38 * u, 24 * u); drawCircle(Color(0xFFFFF3CF).copy(alpha = night), 13 * u, m); drawCircle(Color(0xFF1B2747).copy(alpha = night), 11.5f * u, m + Offset(-6 * u, -3 * u)); repeat(12) { drawCircle(Color.White.copy(alpha = 0.8f * night), (0.7f + 0.8f * r.nextFloat()) * u, Offset(r.nextFloat() * size.width * 0.85f, r.nextFloat() * 34 * u)) } } }

/** Canes in rows, each a little askew. */
private class Rows(w: Float, h: Float, val canes: List<Int>, u: Float, seed: Int) { val goat = 78 * u; val row = min(50 * u, (h - goat - 14 * u) / max(canes.size, 1)); val k = min(18 * u, (w - 70 * u) / max(canes.maxOrNull() ?: 1, 12)); private val top = 8 * u + max(0f, (h - goat - 14 * u - row * canes.size) * 0.45f)
    private val r = Random(seed); val lies = canes.mapIndexed { i, c -> val long = c * k; val room = max(0f, (w - 62 * u - long) / 2); val lean = Math.toDegrees(kotlin.math.asin((9 * u / max(long, 40 * u)).toDouble().coerceAtMost(0.16))) * (0.4 + 0.6 * r.nextDouble()) * (if (r.nextBoolean()) 1 else -1); Lie(Offset(w / 2 + 14 * u + room * (r.nextFloat() * 2 - 1), top + row * (i + 0.5f)), lean) }; val stand = Offset(w - 62 * u, h - 8 * u) }

private val NONE = emptySet<Int>()
/** What the herder does at night with the canes that are left: a pen, or, when none will close, every cane tried against the next one in size. */
private class Work(val left: List<Int>) { val pen = Yards.pen(left)
    /** Which canes make the pen, as places in [left]. */
    val which: List<Int> = run { val free = left.indices.toMutableList(); (pen ?: emptyList()).map { v -> free.first { left[it] == v }.also { free.remove(it) } } }
    val sizes = left.sorted(); val order = left.indices.sortedBy { left[it] }
    val told = if (pen != null) "Night. The canes ${pen.joinToString(", ")} stand closed round the goat." else "Night. In order of size: ${sizes.joinToString(", ")}. " + Yards.checks(left).joinToString(" ") { (a, b, c) -> "$a and $b don't reach past $c." } + " The goat walks out." }

/** Canes in order of size, each with the two just before it laid end to end along it. [low]: room is kept under the last row for one more pair. */
private class Ranks(w: Float, h: Float, u: Float, val sizes: List<Int>, low: Boolean) { val rows = sizes.size - 2; val tall = (if (rows > 2) 56 else 74) * u; val fat = (if (rows > 2) 12.5f else 16f) * u; val k = min((w - 74 * u) / sizes.last(), 24 * u); val x0 = 46 * u + (w - 74 * u - k * sizes.last()) / 2
    private val top = 24 * u; private val end = h - tall - (if (low) 46 else 14) * u; val pitch = min(98 * u, (end - top) / rows); private val rest = max(0f, end - top - pitch * rows) / 2
    /** The middle of the long cane in row [r]; its pair lies just above it. */
    fun y(r: Int) = top + rest + pitch * (r + 1) - fat * 0.7f
    fun pair(r: Int) = y(r) - fat
    fun lie(from: Int, long: Int, y: Float) = Lie(Offset(x0 + (from + long / 2f) * k, y), 0.0) }

/** The end of a free night, as [g] runs: all the canes settle in order of size, then row by row the two before each cane slide along it. [why]: the next best pair tries the last cane too. */
private fun DrawScope.inOrder(set: GeoSetter, r: Ranks, lies: List<Lie>, k0: Float, g: Float, why: Float, night: Float, u: Float) { val s = r.sizes; val a = part(g, 0.26f, 0.52f); val each = 0.38f / max(1, r.rows - 1); val dim = night * 0.3f; val last = r.rows - 1
    fun body(l: Lie, i: Int, scale: Float, alpha: Float) = cane(l.a(s[i] * scale), l.b(s[i] * scale), s[i], u, alpha, dim, r.fat / u)
    fun name(l: Lie, i: Int, scale: Float, under: Boolean, alpha: Float, t: Float = 1f, from: Offset = Offset.Zero) { val seat = l.mid + Offset(0f, (if (under) 1 else -1) * (r.fat / 2 + 12 * u)); stamp(set, "${s[i]}", mix(from, seat, t), u, Hue.ink.copy(alpha = alpha), Hue.cream.copy(alpha = alpha), 15f) }
    fun rowAlpha(row: Int) = if (row == last) 1f else 1f - 0.72f * why
    val scale = mix(k0, r.k, a)
    // Long canes first, pairs over them, names over everything.
    for (i in s.indices.reversed()) { val l = lies[i].to(if (i < 2) r.lie(if (i == 0) 0 else s[0], s[i], r.pair(0)) else r.lie(0, s[i], r.y(i - 2)), a); body(l, i, scale, rowAlpha(max(0, i - 2))) }
    fun slide(row: Int) = part(g, 0.54f + (row - 1) * each, 0.54f + row * each)
    fun first(row: Int, t: Float) = r.lie(s[row - 1], s[row], r.pair(row - 1)).to(r.lie(0, s[row], r.pair(row)), t)
    fun second(row: Int, t: Float) = r.lie(0, s[row + 1], r.y(row - 1)).to(r.lie(s[row], s[row + 1], r.pair(row)), t)
    for (row in 1 until r.rows) { val t = slide(row); if (t > 0f) { body(first(row, t), row, r.k, rowAlpha(row)); body(second(row, t), row + 1, r.k, rowAlpha(row)) } }
    for (row in 0 until r.rows) { val t = if (row == 0) part(g, 0.48f, 0.56f) else part(g, 0.50f + row * each, 0.54f + row * each); if (t > 0f) { val x = r.x0 + s[row + 2] * r.k; val more = if (row == last) why * (r.fat + 6 * u) else 0f; drawLine(Color(0xFFFFCF5C).copy(alpha = t * rowAlpha(row)), Offset(x, r.pair(row) - r.fat / 2 - 7 * u), Offset(x, r.y(row) + r.fat / 2 + 7 * u + more), 2.6f * u, StrokeCap.Round) } }
    for (i in s.indices) { val l = lies[i].to(if (i < 2) r.lie(if (i == 0) 0 else s[0], s[i], r.pair(0)) else r.lie(0, s[i], r.y(i - 2)), a); val from = l.a(s[i] * scale) - Offset(20 * u, 0f); val al = rowAlpha(max(0, i - 2)); if (i < 2) name(l, i, scale, false, al, a, from) else stamp(set, "${s[i]}", from, u, Hue.ink.copy(alpha = al), Hue.cream.copy(alpha = al), 15f) }
    for (row in 1 until r.rows) { val t = slide(row); if (t > 0f) { name(first(row, t), row, r.k, false, t * rowAlpha(row)); name(second(row, t), row + 1, r.k, false, t * rowAlpha(row)) } }
    if (why > 0f && r.rows > 1) { val y = r.y(last) + r.fat; val (i, j) = Yards.nextBest(s); val p = r.lie(0, s[i], y); val q = r.lie(s[i], s[j], y); body(p, i, r.k, why); body(q, j, r.k, why); name(p, i, r.k, true, why); name(q, j, r.k, true, why) } }

@Composable private fun BoxWithConstraintsScope.YardScene(canes: List<Int>, eaten: Set<Int>, work: Work?, g: Float, chew: Float, seed: Int, step: Float, marks: Set<Int> = emptySet(), why: Float = 0f, onTap: ((Int) -> Unit)?) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val rows = remember(canes, w, h) { Rows(w, h, canes, d, seed) }; val set = rememberGeo(); val left = remember(canes, eaten) { canes.indices.filter { it !in eaten } }; val night = part(g, 0f, 0.3f)
    val ranks = remember(work, w, h) { if (work == null || work.pen != null) null else Ranks(w, h, d, work.sizes, work.left.size == 4) }; val lies = remember(work, rows) { work?.order?.map { rows.lies[left[it]] } ?: emptyList() }
    fun hit(p: Offset) = canes.indices.minByOrNull { kotlin.math.abs(rows.lies[it].mid.y - p.y) }?.takeIf { kotlin.math.abs(rows.lies[it].mid.y - p.y) < 27 * d }
    Canvas(Modifier.fillMaxSize().testTag("yard").semantics { contentDescription = work?.told ?: "A yard with canes of ${left.joinToString(", ") { "${canes[it]}" }}, and a goat." }.finger(onDown = { onTap != null }, onUp = { p, tapped -> if (tapped) hit(p)?.let { onTap?.invoke(it) } })) { val u = density; yard(night, u)
        val pen = work?.pen; val busy = if (pen == null) emptyList() else work.which.map { left[it] }; val t = part(g, 0.28f, 0.72f); val rest = rows.stand
        for (i in canes.indices) { val l = rows.lies[i]; val long = canes[i] * rows.k; if (i in eaten) { if (t < 1f) drawLine(lerp(Color(0xFF8A6A2C), Color(0xFF5B6D80), night).copy(alpha = 0.75f * (1 - t)), l.a(long), l.b(long), 2 * u, StrokeCap.Round, dots(3 * u, 7 * u)); if (work == null) stamp(set, "${canes[i]}", l.a(long) - Offset(19 * u, 0f), u, Color(0xFF6B4F1B), Color.Transparent, 15f) }
            else if (ranks == null && i !in busy && t < 1f) { if (i in marks) halo(l.a(long), l.b(long), u, Color(0xFFFFF3CF), 26f); cane(l.a(long), l.b(long), canes[i], u, 1f - t, night); if (t < 0.5f) stamp(set, "${canes[i]}", l.a(long) - Offset(20 * u, 0f), u, ground = (if (i in marks) Hue.tomatoDeep else Hue.cream).copy(alpha = 1f - 2 * t), ink = (if (i in marks) Color.White else Hue.ink).copy(alpha = 1f - 2 * t), size = 15f) } }
        if (pen != null) { val raw = triangle(pen); val wide = (raw.maxOf { it.x } - raw.minOf { it.x }).toFloat(); val deep = (raw.maxOf { it.y } - raw.minOf { it.y }).toFloat(); val box = Rect(0f, 26 * u, w, h - 6 * u); val big = min(min((w - 96 * u) / wide, (box.height - 76 * u) / deep), rows.k * 3.4f); val ks = mix(rows.k, max(big, rows.k * 0.7f), t); val fat = mix(1f, (ks / rows.k).coerceIn(0.85f, 1.45f), t)
            val m = P3(raw); val c = box.center; val o = raw.map { Offset(c.x + ((it.x - m.x) * ks).toFloat(), c.y - ((it.y - m.y) * ks).toFloat()) }; val spots = (0..2).map { a -> val p = o[(a + 1) % 3]; val q = o[(a + 2) % 3]; Lie((p + q) / 2f, Math.toDegrees(kotlin.math.atan2(-(q.y - p.y), q.x - p.x).toDouble())) }; if (t >= 1f) drawPath(pathOf(o), Hue.brass.copy(alpha = 0.16f))
            val tall = 74 * u; val inn = heart(o, pen); val feet = mix(rest, inn + Offset(0f, 22 * u), part(g, 0.2f, 0.6f)); val size = min(tall, max(26 * u, (Yards.room(pen) * ks).toFloat() * 1.75f)); val near = mix(tall, size, part(g, 0.2f, 0.6f)); goat(feet.copy(y = mix(rest.y, inn.y + size * 0.45f, part(g, 0.2f, 0.6f))), near, Mood.PENNED, step, if (feet.x > w / 2) -1f else 1f, night)
            for (a in 0..2) { val i = busy[a]; val l = rows.lies[i].to(spots[a], t); val long = canes[i] * ks; cane(l.a(long), l.b(long), canes[i], u, 1f, night * 0.3f, 14f * fat); val mid = (o[0] + o[1] + o[2]) / 3f; stamp(set, "${canes[i]}", mix(l.a(long) - Offset(20 * u, 0f), l.mid + unit(l.mid - mid) * ((17 + 8 * fat) * u), t), u, size = 15f) } }
        else if (ranks != null) { inOrder(set, ranks, lies, rows.k, g, why, night, u); val go = part(g, 0.5f, 1f); goat(rest + Offset((w * 0.34f) * go * go, 0f) - Offset(w * 0.5f, 0f) * part(g, 0.1f, 0.5f).toDouble(), mix(74 * u, ranks.tall, part(g, 0.1f, 0.5f)), Mood.FREE, if (g < 1f) step else 0f, 1f, night) }
        else goat(rest, 74 * u, if (chew > 0f) Mood.MUNCHING else Mood.WAITING, step, -1f) }
    if (onTap != null) for (i in canes.indices) QuietSpot("Cane ${canes[i]}" + if (i in eaten) ", eaten" else "", rows.lies[i].mid) { onTap(i) } }
private fun P3(ps: List<org.navgurukul.geometry.core.geo.P>) = org.navgurukul.geometry.core.geo.P((ps.minOf { it.x } + ps.maxOf { it.x }) / 2, (ps.minOf { it.y } + ps.maxOf { it.y }) / 2)
/** The place with the most room inside: the middle of the biggest circle that fits. Side t[i] faces o[i]. */
private fun heart(o: List<Offset>, t: List<Int>) = (o[0] * t[0].toFloat() + o[1] * t[1].toFloat() + o[2] * t[2].toFloat()) / t.sum().toFloat()

@Composable internal fun GoatGame(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 4.2).toInt().coerceIn(1, 4)) }; var turn by remember { mutableIntStateOf(0) }; var free by remember { mutableIntStateOf(0) }; var shown by remember { mutableStateOf("") }
    val over = { stage.done(if (shown.isEmpty()) Keep.goat else Keep.goat.copy(example = shown)) }
    key(turn) { if (level <= 4) Evening(stage, level, turn == 0, free >= 2, { shown = it }, over) { first -> free++; if (first) level++; turn++ } else if (level == 5) Windy(stage, over) { level = 6; turn++ } else Grow(stage, over) } }

/** One yard: eat, let night fall, and put things right if the herder wins. */
@Composable private fun Evening(stage: Stage, level: Int, opening: Boolean, tired: Boolean, onFree: (String) -> Unit, onStop: () -> Unit, onNext: (Boolean) -> Unit) { val yard = remember { Yards.make(stage.rng, level) }; var eaten by remember { mutableStateOf(emptySet<Int>()) }; var work by remember { mutableStateOf<Work?>(null) }; var nights by remember { mutableIntStateOf(0) }; val g by rememberRun(nights to (work != null), stage.still, 3000, work != null); var chew by remember { mutableFloatStateOf(0f) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    var caught by remember { mutableStateOf(emptySet<Int>()) }; var why by remember(nights) { mutableStateOf(false) }; val y by rememberRun(why, stage.still, 900, why)
    val step by rememberFrames(chew > 0f || work != null && g < 1f) { chew = max(0f, chew - it) }; val w = work; val seed = remember { yard.canes.hashCode() }; val out = w != null && g >= 1f; LaunchedEffect(out) { if (out) { if (w!!.pen == null) sounds.good() else sounds.thud() } }
    fun fall() { val left = yard.left(eaten); nights++; if (nights == 1) stage.answered(Night(yard), Third.text(left), Yards.safe(left), stage = 3); val now = Work(left); work = now; val there = yard.canes.indices.filter { it !in eaten }; caught = now.which.map { there[it] }.toSet(); why = false; if (Yards.safe(left)) onFree(Yards.checks(left).joinToString(", ") { check(it) }) }
    val more = yard.bites - eaten.size; val b = yard.bites; val c = if (b == 1) "one cane" else "$b canes"
    val still3 = caught.isNotEmpty() && caught.none { it in eaten }; val three = caught.map { yard.canes[it] }.sorted(); val line = w?.sizes ?: emptyList(); val out4 = out && line.size == 4
    val say = if (w == null) (if (still3 && more <= 0) "${three[0]}, ${three[1]} and ${three[2]} closed. Put one cane 'back', then eat one of those three." else if (still3) "Now eat one of the ${three[0]}, the ${three[1]} and the ${three[2]}, so they can't 'close'." else if (more <= 0) "Full! Let night fall, or tap a cane to 'put it back'." else if (eaten.isNotEmpty() || caught.isNotEmpty()) "Yum. ${if (more == 1) "One" else "$more"} more, so that no three can 'close'." else if (opening) "You are the goat. Eat $c, so no three left can 'close' into a pen." else "Eat $c, so no three left can 'close'.")
        else if (!out) "Night falls…" else if (w.pen != null) "Penned in! These three 'close'." else if (why) "${line[1]} and ${line[2]} are the 'longest two' to try. If they can't pass ${line[3]}, no two can." else if (line.size == 3) "Out you go! ${line[0]} and ${line[1]} don't reach 'past' the ${line[2]}." else "Out you go! In order of size, no two reach 'past' the next one."
    Place(say, evening(part(g, 0f, 0.3f)), light = g > 0.15f, high = pad(1), pad = { if (w == null) Bar { Go("Let night fall", more == 0) { fall() } } else if (out && w.pen != null) { Sum(check(w.pen), true); Go("Change a bite") { work = null } } else if (out) { Bar { for (t in Yards.checks(w.left)) Sum(check(t), true) }; Bar { if (tired) Tab("Enough for tonight", onClick = onStop) else if (out4 && !why) Tab("Why only these?") { why = true }; Go("Next yard") { onNext(nights == 1) } } } else Go("Let night fall", false) {} }) {
        YardScene(yard.canes, eaten, w, g, chew, seed, step, if (still3) caught else emptySet(), y, if (w != null) null else { i -> if (i in eaten) { eaten = eaten - i; sounds.pop() } else if (more > 0) { eaten = eaten + i; chew = 0.9f; sounds.note(240.0, 60, 0.14f) } else sounds.note(150.0, 60, 0.1f) }) } }

/** A cane blows in: which lengths would leave the goat free? */
@Composable private fun Windy(stage: Stage, onStop: () -> Unit, onNext: () -> Unit) { val q = remember { Yards.blown(stage.rng) }; val truth = remember { Yards.safeToAdd(q.lying) }; var on by remember { mutableStateOf(emptySet<Int>()) }; var tries by remember { mutableIntStateOf(0) }; var show by remember { mutableStateOf<Int?>(null) }; var won by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val x = show; val g by rememberRun(x to tries, stage.still, 2600, x != null); LaunchedEffect(Unit) { stage.asked() }; val step by rememberFrames(x != null && g < 1f)
    fun send() { tries++; if (tries == 1) stage.answered(q, Third.text(on), stage = 3); val bad = on.filter { it !in truth }; if (bad.isNotEmpty()) { show = bad.first(); sounds.thud() } else if (on.size < truth.size) { show = truth.first { it !in on }; sounds.pop() } else { won = true; sounds.good() } }
    val canes = remember(x) { q.lying + listOfNotNull(x) }; val work = if (x == null) null else remember(x, tries) { Work(canes) }; val pen = work?.pen
    val say = if (won) "Every safe length! In order of size, no two reach 'past' the next one." else if (x != null) (if (pen != null) "If a $x blows in, he has a pen. So $x is 'not' safe." else "A $x is safe${if (on.isEmpty()) "" else " too"}: no three would 'close'. There may be more.") else "The wind brings one 'more' cane. Tap every length that keeps you free."
    Place(say, evening(part(g, 0f, 0.3f)), light = g > 0.15f, high = pad(rows = 3), pad = { if (x != null) { if (pen != null) Sum(check(pen), true) else Bar { for (t in Yards.checks(canes)) Sum(check(t), true) }; Go("Change it") { if (x in on) on = on - x; show = null } } else { for (r in 0..2) Bar { for (v in 5 * r + 1..5 * r + 5) Tab("$v", on = v in on, wide = 54.dp, says = "A cane of $v" + if (v in on) ", safe" else "") { if (!won) on = if (v in on) on - v else on + v } }; if (won) Bar { Tab("Enough for tonight", onClick = onStop); Go("One last yard", onClick = onNext) } else if (on.isEmpty()) Tab("None is safe") { send() } else Go("These are safe") { send() } } }) { YardScene(canes, NONE, work, g, 0f, 5, step, onTap = null) } }

/** Grow your own: keep as many different canes as can be, with the goat still free. */
@Composable private fun Grow(stage: Stage, onDone: () -> Unit) { val best = remember { Yards.most(13)[0] }; var on by remember { mutableStateOf(emptySet<Int>()) }; var night by remember { mutableIntStateOf(0) }; var work by remember { mutableStateOf<Work?>(null) }; val canes = remember(on) { on.sorted() }; val g by rememberRun(night, stage.still, if (canes.size > 4) 4200 else 3000, work != null); val step by rememberFrames(work != null && g < 1f); val sounds = LocalSounds.current; val w = work; val out = w != null && g >= 1f; val top = canes.size == best.size
    val say = if (w == null) "Grow as 'many' canes as you can in your yard. No three may close." else if (!out) "Night falls…" else if (w.pen != null) "Penned in! These three 'close'." else if (top) "Six: nobody can grow more! From 3 on, each is the last two 'added'." else "Free, with ${canes.size} canes. It can be done with 'more'."
    Place(say, evening(part(g, 0f, 0.3f)), light = g > 0.15f, high = pad(rows = 3), pad = { if (w == null) { for (r in 0..2) Bar { for (v in 5 * r + 1..min(13, 5 * r + 5)) Tab("$v", on = v in on, wide = 54.dp, says = "Grow a cane of $v" + if (v in on) ", growing" else "") { on = if (v in on) on - v else on + v; sounds.pop() } }; Bar { if (night > 0) Tab("Enough for tonight", onClick = onDone); Go("Let night fall", on.size >= 3) { night++; work = Work(canes) } } } else if (out) { if (w.pen != null) Sum(check(w.pen), true) else Bar { for (t in Yards.checks(canes)) Sum(check(t), true) }; Bar { if (top && w.pen == null) Go("Done", onClick = onDone) else Go("Change it") { work = null } } } }) { YardScene(canes, NONE, w, g, 0f, 9, step, onTap = null) } }
