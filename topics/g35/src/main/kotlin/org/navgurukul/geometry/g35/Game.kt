package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How hard an order is, for the app. */
private val HARD = doubleArrayOf(0.35, 0.42, 0.55, 0.66, 0.74, 0.80)
/** The chance that a herd put together without thinking is the right one: ten or so can be made at the first levels, and hundreds later. */
private val LUCK = doubleArrayOf(0.10, 0.10, 0.03, 0.02, 0.03, 0.08)
/** Straw shows through: an elephant that will be hollow. */
private val HOLLOW = Dye(Color(0xFFE3BC62))

/** The note that got wet: exactly enough clay, gold and garlands came for a herd, and the rain took its sizes. */
@Composable internal fun HerdGame(stage: Stage) { var level by remember { mutableIntStateOf(stage.level().let { l -> 1 + listOf(0.30, 0.42, 0.56, 0.68, 0.80).count { l >= it } }) }; var round by remember { mutableIntStateOf(0) }; var won by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf<Keepsake?>(null) }
    fun next(clean: Boolean) { won++; round++; if (clean) level = min(6, level + 1) }
    fun easier() { round++; level = max(1, level - 1) }
    fun end() = stage.done(kept ?: Keepsake("One of size k takes 'k × k × k' bags of clay, 'k × k' sheets of gold and 'k' garlands.", "k, k², k³"))
    androidx.compose.runtime.key(round) { Making(stage, level, won, { kept = it }, ::next, ::easier, ::end) } }

private enum class Rain { PLAN, MAKE, MISS, WON }

@Composable private fun Making(stage: Stage, level: Int, won: Int, keep: (Keepsake) -> Unit, next: (Boolean) -> Unit, easier: () -> Unit, end: () -> Unit) { val light = Light.RAIN; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val order = remember { Herds.make(level, stage.rng) }; val nudges = remember { Herds.nudges(order) }; val herd = remember { mutableStateListOf<Int>() }; var step by remember { mutableStateOf(Rain.PLAN) }; var tries by remember { mutableIntStateOf(0) }; var hint by remember { mutableIntStateOf(0) }; var hinted by remember { mutableStateOf(false) }; val making = rememberEase(0.0, stage.still); val joy = rememberEase(0.0, stage.still); var made by remember { mutableStateOf<Made?>(null) }
    LaunchedEffect(Unit) { stage.asked() }
    val room = herd.size < 9 && herd.sum() < 2 * Herds.MOST + 10
    fun change(then: () -> Unit) { if (step == Rain.MAKE || step == Rain.WON) return; step = Rain.PLAN; made = null; hinted = false; then(); buzz() }
    fun add(h: Int) = change { if (room) { herd += h; herd.sortDescending(); sounds.pop() } else sounds.thud() }
    fun drop(h: Int) = change { herd.remove(h) }
    fun make() { val m = Made(order, Herd(herd.toList())); made = m; step = Rain.MAKE; hinted = false
        if (tries == 0) stage.answered(Plain("three-at-once", HARD[level - 1], order.herd.text, order.bugs()), if (m.wins) order.herd.text else m.herd.text, m.wins, hints = hint, guess = LUCK[level - 1], stage = if (level == 6) 4 else 3); tries++; making.set(0.0)
        making.go(herd.size.toDouble(), 420 + 620 * herd.size, androidx.compose.animation.core.LinearEasing) { if (m.wins) { step = Rain.WON; sounds.good(); keep(if (order.not != null) Keepsake("Garlands grow one way, gold two, clay three. So two herds can share garlands and gold, and still take 'different clay'.", "k, k², k³", "${order.not.text} and ${order.herd.text}: ${came(order)} each, but ${big(order.not.needs(false).b8 / 8)} and ${big(order.herd.needs(false).b8 / 8)} bags") else Keepsake("One of size k takes 'k × k × k' bags of clay, 'k × k' sheets of gold and 'k' garlands.", "k, k², k³", "${came(order)}: only ${order.herd.text} fits")); joy.set(0.0); joy.go(1.0, 1500) } else { step = Rain.MISS; sounds.thud() } } }
    val say = when { step == Rain.WON -> made!!.says; step == Rain.MAKE -> "Biggest first. Will it be 'just enough'?"; hinted -> nudges[(hint - 1) % nudges.size]; step == Rain.MISS -> made!!.says
        order.not != null -> if (herd.isEmpty()) "The herd '${order.not.text}' fits this note. Make 'another' one that fits it too." else "Will this one use the same gold and garlands as '${order.not.text}'?"
        level == 5 && herd.isEmpty() -> "No props today: any taller than 3 is 'hollow', with a skin of '1 bag a sheet'."; level == 4 && herd.isEmpty() -> "This herd has 'half sizes' too. Make the one that uses it 'all up'."; herd.isEmpty() && won > 0 -> if (order.clues.count == null) "A new order. It does not even say 'how many' elephants." else "A new order for '${order.clues.count} elephants'. Use it 'all up' again."
        herd.isEmpty() -> "Rain washed the 'sizes' off this order. Make the herd that uses it 'all up'."; else -> "Will this herd use it 'all up'? Change it, or make it." }
    Place(say, light, high = if (step == Rain.WON) 84 else 238, pad = { if (step == Rain.WON) Reach { Pick("Enough for now", light) { end() }; Go("Next order", light) { next(tries == 1) } } else { Sizes(order, herd, light, step != Rain.MAKE, ::add, ::drop)
        Reach { Pick("Hint", light, enabled = step != Rain.MAKE) { hint++; hinted = true; if (step == Rain.MISS) step = Rain.PLAN }; if (made != null && step != Rain.MAKE && tries >= 2) Pick("Another order", light) { easier() } else Go("Make them", light, herd.isNotEmpty() && step == Rain.PLAN && made == null) { make() } } } }) { area ->
        Yard(area, light, stage.still, order, herd, made, step == Rain.MAKE, making, joy, step.name, "The order came with ${came(order)}${order.clues.count?.let { " for $it elephants" } ?: ""}. Your herd: ${if (herd.isEmpty()) "nobody yet" else herd.joinToString { num(rat(it, 2)) }}") { if (step != Rain.MAKE && step != Rain.WON) drop(it) } } }
/** What came with the order, in words: 10 garlands, 30 sheets and 100 bags. */
private fun came(o: Order, c: Clues = o.clues) = listOfNotNull(if (c.garlands) many(o.needs.garlands, "garland") else null, if (c.sheets) many(o.needs.sheets, "sheet") else null, if (c.bags) many(o.needs.bags, "bag") else null).let { if (it.size < 2) it.joinToString() else it.dropLast(1).joinToString() + " and " + it.last() }
private fun many(v: org.navgurukul.geometry.core.math.Rat, what: String) = "${big(v)} $what${if (v == 1.r) "" else "s"}"

/** The five sizes, drawn to one scale. Tap one to put it in the herd. */
@Composable private fun Sizes(order: Order, herd: List<Int>, light: Light, enabled: Boolean, add: (Int) -> Unit, drop: (Int) -> Unit) { val brush = remember { Brush35() }; val many = order.sizes.size
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(if (many > 5) 2.dp else 6.dp), Alignment.Bottom) { for (h in order.sizes) { val n = herd.count { it == h }; val name = num(rat(h, 2)); val hollow = order.straw && h > 6
        Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) { Slab({ add(h) }, light.quiet, Modifier.fillMaxWidth().semantics { contentDescription = "One of size $name${if (hollow) ", hollow" else ""}" }, enabled) { Column(Modifier.padding(top = 5.dp, bottom = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(if (many > 5) 40.dp else 48.dp)) { val u = min(size.height / 5.2f, size.width / 7.6f) * h / 2; brush.beast(this, Figures.ELEPHANT, Look3(26.0, 8.0, Offset(size.width / 2 - 0.10f * u, size.height - 4.dp.toPx()), u), Pull(), dyes = { if (hollow && it.steps(Dye.CLAY)) HOLLOW else it }) }
                T(name, display(19.sp, light.quietInk)); if (order.straw) T(if (hollow) "hollow" else "solid", sans(14.sp, light.quietInk)) } }
            Slab({ drop(h) }, if (n > 0) light.go else light.quiet.copy(alpha = 0.40f), Modifier.fillMaxWidth().semantics { contentDescription = "One fewer of size $name. There ${if (n == 1) "is" else "are"} $n." }, enabled && n > 0) { Box(Modifier.fillMaxWidth().height(44.dp), Alignment.Center) { T(if (n == 0) "0" else "$n  −", display(20.sp, if (n > 0) light.goInk else light.ink.copy(alpha = 0.65f))) } } } } } }
private fun Dye.steps(other: Dye) = this === other

/** The yard before the workshop, in the rain: the wet note, what came with it, and the herd on its plank. */
@Composable private fun Yard(area: Size, light: Light, still: Boolean, order: Order, herd: List<Int>, made: Made?, busy: Boolean, making: Ease, joy: Ease, step: String, says: String, take: (Int) -> Unit) { val dp = dp(1); val set = rememberGeo(); val art = remember(dp) { Draw35(dp) }; val bench = rememberBench(); val awake = rememberAwake(); val time = rememberFrames(!still, awake); val wet = remember(dp) { Drizzle(dp) }
    val high = area.height; val top = (high * 0.24f).coerceIn(64 * dp, 82 * dp); val heap = top + 26 * dp; val cell = heapCell(order, area.width, dp, (high * 0.145f / 10).coerceIn(3.6f * dp, 8f * dp)); val floor = high - 28 * dp; val from = heap + 10 * cell + 8 * dp; val spots = remember(herd.toList(), area) { stand(herd, area.width, floor - from - 14 * dp, dp, order.clues.let { if (it.garlands) order.needs.g2 / 2f else 5f * (it.count ?: 3) }) }; val u = spots.second
    Canvas(Modifier.fillMaxSize().wakes(awake).graphicsLayer()) { with(wet) { yard(from, floor, light, if (still) 0.4f else time.value) } }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = says; shown = Seen(step, herd.toList(), order) }.fingerFor(step, { o -> o.y > from }, { _, _ -> }, { o, tapped -> if (tapped) spots.first.indices.reversed().firstOrNull { i -> kotlin.math.abs(o.x - spots.first[i]) < max(24 * dp, 0.6f * u * herd[i] / 2) && o.y > floor - max(48 * dp, 0.95f * u * herd[i] / 2) }?.let { take(herd[it]) } })) {
        note(order, light, set, top, dp); val v = if (made == null) 0.0 else making.v
        // The heaps go down as the herd is made.
        val m = made; fun gone(all: Int, one: (Int) -> Int): Double { if (m == null) return 0.0; var g = 0.0; for ((i, h) in m.herd.halves.withIndex()) g += one(h) * part(v, i.toDouble(), i + 0.75); return min(all.toDouble(), g) }; val n = order.needs; val c = order.clues; val over = m != null && !busy && !m.wins
        with(art) { heaps(order, area.width, heap, cell, dp).forEach { (kind, x) -> val (all, by, used) = when (kind) { 0 -> Triple(n.b8, 8, gone(n.b8) { Herd.clay(it, order.straw) }); 1 -> Triple(n.s4, 4, gone(n.s4) { it * it }); else -> Triple(n.g2, 2, gone(n.g2) { it }) }; stock(kind, x, mostWide(order, kind, area.width, dp), heap, cell, all / by.toFloat(), (used / by).toFloat())
            val left = all - (m?.got?.let { if (kind == 0) it.b8 else if (kind == 1) it.s4 else it.g2 } ?: 0); val word = listOf("bag", "sheet", "garland")[kind]; val t = if (!over || left == 0) many(rat(all, by), word) else if (left > 0) "${big(rat(left, by))} left" else "${big(rat(-left, by))} short"; geo(set, t, Offset(x + mostWide(order, kind, area.width, dp) / 2, heap - 13 * dp), display((if (c.many > 2) 16 else 18).sp, if (over && left != 0) light.hot else light.ink)) } }
        with(bench) { drawRect(Color(0xFF6E4B3A), Offset(0f, floor), Size(size.width, 6 * dp)); drawRect(Color(0xFF4A3026), Offset(0f, floor + 6 * dp), Size(size.width, size.height - floor)); drawLine(Color(0x40FFFFFF), Offset(0f, floor), Offset(size.width, floor), 1.3f * dp)
            for ((i, h) in herd.withIndex()) { val k = h / 2.0; val hop = if (joy.v in 0.001..0.999) (max(0.0, sin((joy.v * 3 - i * 0.22) * PI)) * 9 * dp).toFloat() else 0f; val o = Offset(spots.first[i], floor - hop + (i % 2) * 3 * dp); val f = if (m == null) 0.0 else part(v, i.toDouble(), i + 0.75) ; val end = m?.clay?.getOrNull(i) ?: 0.0; val hollow = order.straw && h > 6
                val fill = min(f, end); if (fill < 0.995) ghost(o, u, k); if (fill > 0.0) { val ready = fill >= 0.995; val body = Look3(0.0, 0.0, o, (u * k).toFloat()); val gold = ready && m!!.sheet[i]; val y = o.y - (u * k * if (ready) 1.2 else filled(fill)).toFloat(); clipRect(0f, y, size.width, size.height) { brush.beast(this@Canvas, Figures.ELEPHANT, body, Pull(), dyes = { d -> if (!gold && (d === Dye.GOLD || d === Dye.RED)) Dye.CLAY else d }) }
                    if (hollow && ready) for (j in 0..3) drawLine(Color(0xFFE3BC62), o + Offset((-0.42f + 0.05f * j) * u * k.toFloat(), -0.62f * u * k.toFloat()), o + Offset((-0.50f + 0.05f * j) * u * k.toFloat(), -0.74f * u * k.toFloat()), 2 * dp, StrokeCap.Round); if (ready && m!!.garland[i]) brush.garland(this@Canvas, Figures.ELEPHANT, body, Pull(), 1.7f * dp + 0.4f * dp * k.toFloat()) }
                val done = m != null && f >= 1.0; geo(set, if (done) big(rat(Herd.clay(h, order.straw), 8)) else num(rat(h, 2)), Offset(spots.first[i] + 0.04f * u * k.toFloat(), floor + 17 * dp), display(17.sp, if (done) light.hot else light.ink)) }
            if (herd.isEmpty()) geo(set, "Tap a size to add it", Offset(size.width / 2, floor + 17 * dp), sans(16.sp, light.ink)) } } }
/** How high a share of its clay reaches: the legs are a fifth of it, and nearly half as high as the whole. */
internal fun filled(f: Double) = if (f < 0.2) f / 0.2 * 0.38 else 0.38 + (f - 0.2) / 0.8 * 0.72
/** Where each of a herd stands, biggest at the left, and how big a small one is drawn when there must be room for sizes that add up to [most]. They stand a little one behind the other. */
internal fun stand(herd: List<Int>, wide: Float, high: Float, dp: Float, most: Float): Pair<List<Float>, Float> { val sum = max(most, herd.sum() / 2f); val u = min(min(42 * dp, (wide - 30 * dp) / (1.10f * sum + 0.8f)), (high - 6 * dp) / 4.9f); var x = (wide - 1.10f * u * herd.sum() / 2f - herd.size * 2 * dp) / 2; return herd.map { h -> val w = 1.10f * u * h / 2f + 2 * dp; (x + w / 2 - 0.05f * u * h / 2).also { x += w } } to u }

private fun mostWide(o: Order, kind: Int, wide: Float, dp: Float): Float { val c = o.clues; return if (kind == 1) wide * 0.27f else if (kind == 2) wide * 0.31f else if (c.many == 1) wide * 0.7f else wide * 0.95f - (if (c.sheets) wide * 0.27f + 6 * dp else 0f) - (if (c.garlands) wide * 0.31f + 6 * dp else 0f) }
private fun heapCell(o: Order, wide: Float, dp: Float, most: Float) = min(most, mostWide(o, 0, wide, dp) / ceil(o.needs.b8 / 80f).coerceAtLeast(1f)).coerceAtMost(wide * 0.25f / ceil(o.needs.s4 / 40f).coerceAtLeast(1f))
/** Which heaps there are, and where each begins: 0 clay, 1 gold, 2 garlands. */
private fun heaps(o: Order, wide: Float, y: Float, cell: Float, dp: Float): List<Pair<Int, Float>> { val kinds = listOfNotNull(if (o.clues.bags) 0 else null, if (o.clues.sheets) 1 else null, if (o.clues.garlands) 2 else null); val all = kinds.sumOf { mostWide(o, it, wide, dp).toDouble() }.toFloat() + (kinds.size - 1) * 6 * dp; var x = (wide - all) / 2; return kinds.map { k -> (k to x).also { x += mostWide(o, k, wide, dp) + 6 * dp } } }
/** A heap in columns of ten, so it can be counted. What is used is only a mark on the ground. */
private fun DrawScope.stock(kind: Int, x: Float, across: Float, y: Float, cell: Float, n: Float, used: Float) { val color = when (kind) { 0 -> Color(0xFFD8B078); 1 -> Color(0xFFF6C445); else -> Color(0xFFFF9A2E) }; val all = ceil(n - 1e-4f).toInt(); val cols = (all + 9) / 10; val wide = cols * cell; val x0 = x + (across - wide) / 2
    val left = n - used; for (i in 0 until all) { val o = Offset(x0 + (i / 10) * cell, y + (9 - i % 10) * cell); val f = (min(n, i + 1f) - i).coerceIn(0f, 1f); val on = (left - i).coerceIn(0f, f); val g = cell * 0.10f; if (kind == 2) { drawCircle(color.copy(alpha = 0.22f), cell * 0.36f, o + Offset(cell / 2, cell / 2), style = Stroke(cell * 0.2f)); if (on > 0.02f) drawArc(color, -90f, 360f * on, false, o + Offset(cell * 0.14f, cell * 0.14f), Size(cell * 0.72f, cell * 0.72f), style = Stroke(cell * 0.24f)) } else { drawRect(color.copy(alpha = 0.20f), o + Offset(g, g), Size((cell - 2 * g) * f, cell - 2 * g)); if (on > 0.02f) drawRect(color, o + Offset(g, g), Size((cell - 2 * g) * on, cell - 2 * g)) } } }

/** The note: what one small elephant takes can still be read; the sizes have run. */
private fun DrawScope.note(order: Order, light: Light, set: GeoSetter, high: Float, dp: Float) { val w = min(size.width - 28 * dp, 380 * dp); val x = (size.width - w) / 2; val ink = Color(0xFF2B4A8C); val h = high - 14 * dp
    rotate(-1.1f, Offset(size.width / 2, h / 2)) { drawRoundRect(Color(0x40000000), Offset(x + 2 * dp, 7 * dp), Size(w, h), CornerRadius(4 * dp)); drawRoundRect(Color(0xFFF1EAD6), Offset(x, 4 * dp), Size(w, h), CornerRadius(4 * dp)); for (i in 1..2) drawLine(Color(0x2B2B4A8C), Offset(x + 8 * dp, 4 * dp + h * i / 2.35f + 4 * dp), Offset(x + w - 8 * dp, 4 * dp + h * i / 2.35f + 4 * dp), 1 * dp)
        // Water spots, and the ink that ran.
        for (i in 0..4) drawCircle(Color(0x1F6B8FB8), (7 + i * 5 % 9) * dp, Offset(x + w * ((i * 37 % 90 + 6) / 100f), 4 * dp + h * ((i * 53 % 80 + 10) / 100f)))
        val many = order.clues.count; geo(set, if (order.not != null) "${order.not.text},  or…" else if (many != null) "$many elephants:" else "Elephants:", Offset(x + w * 0.25f, 4 * dp + h * 0.27f), sans(17.sp, ink)); val y0 = 4 * dp + h * 0.25f; for (i in 0..11) { val c = Offset(x + w * (0.53f + 0.037f * i), y0 + (i * 5 % 4 - 1.5f) * 1.4f * dp); drawOval(ink.copy(alpha = 0.17f), Offset(c.x - (12 + i * 7 % 6) * dp, c.y - 8 * dp), Size((24 + i * 7 % 6 * 2) * dp, (15 + i * 3 % 5) * dp)); if (i % 3 != 1) drawLine(ink.copy(alpha = 0.16f), c, c + Offset((i % 3 - 1) * 2 * dp, (12 + i * 7 % 13) * dp), (3 + i % 3) * dp, StrokeCap.Round) }
        geo(set, "Size 1: 1 bag, 1 sheet, 1 garland", Offset(x + w / 2, 4 * dp + h * 0.74f), sans(16.sp, ink)) } }

/** Rain before a dark door. */
private class Drizzle(private val dp: Float) { private val path = Path(); private val n = 34; private val x = FloatArray(n) { (it * 61 % 100) / 100f }; private val y = FloatArray(n) { (it * 37 % 100) / 100f }; private val v = FloatArray(n) { 0.75f + (it * 17 % 10) / 20f }
    fun DrawScope.yard(from: Float, floor: Float, light: Light, t: Float) { drawRect(lerp(light.low, Color.Black, 0.16f), Offset(0f, from), Size(size.width, floor - from)); path.rewind(); path.moveTo(0f, floor); for (i in 0..8) path.lineTo(size.width * i / 8f, floor - (floor - from) * (0.20f + 0.14f * sin(i * 1.7f + 0.6f))); path.lineTo(size.width, floor); path.close(); drawPath(path, Color(0x33728A9E))
        val high = floor - from; val step = 13 * dp; var a0 = 0f; var j = 0; while (a0 < size.width) { drawRoundRect(if (j % 2 == 0) Color(0xFF8C5648) else Color(0xFF6D4038), Offset(a0, from - 5 * dp), Size(step, 14 * dp), CornerRadius(5 * dp)); a0 += step; j++ }; drawRect(Color(0xFFA0685A), Offset(0f, from - 5 * dp), Size(size.width, 6 * dp))
        path.rewind(); for (i in 0 until n) { val f = (y[i] + t * v[i] * 1.3f) % 1f; val a = Offset((x[i] * 1.1f * size.width - f * 0.06f * high), from + 9 * dp + f * (high - 9 * dp)); path.moveTo(a.x, a.y); path.lineTo(a.x - 1.2f * dp, min(floor, a.y + 13 * dp)) }; drawPath(path, Color(0x66BFD4E6), style = Stroke(1.3f * dp, cap = StrokeCap.Round))
        for (i in 0..5) { val f = ((t * 0.9f + i * 0.37f) % 1f); val o = Offset(size.width * ((i * 41 % 100) / 100f), floor + 3 * dp); drawOval(Color(0xFFBFD4E6).copy(alpha = 0.4f * (1 - f)), Offset(o.x - 9 * dp * f, o.y - 2.5f * dp * f), Size(18 * dp * f, 5 * dp * f), style = Stroke(1.2f * dp)) } } }
