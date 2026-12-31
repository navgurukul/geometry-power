package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Something new each time: light on a wall, waxed cheese, a gate told in words, piles of coins. */
@Composable internal fun ProveScreen(stage: Stage) { val which = remember { stage.rng.nextInt(4) }; when (which) { 0 -> Lamp(stage); 1 -> Cheese(stage); 2 -> Gate(stage); else -> Piles(stage) } }

// ------------------------------------------------ the lamp by the wall

/** What a line drawn on a wall looks like, with y up and the lamp at [lamp]. Null when it is too short to tell. */
internal object WallLine { const val CURVE = "one smooth curve, lowest near the lamp"; const val V = "a V, lowest near the lamp"; const val FLAT = "a straight line"; const val HILL = "a hill, highest near the lamp"; const val OTHER = "another line"
    fun read(line: List<P>, lamp: Double, width: Double): String? { if (line.size < 3) return null; val x0 = line.minOf { it.x }; val x1 = line.maxOf { it.x }; val span = x1 - x0; if (span < 0.34 * width) return null
        fun at(x: Double): Double = line.zipWithNext().firstOrNull { (a, b) -> (a.x - x) * (b.x - x) <= 0 && a.x != b.x }?.let { (a, b) -> a.y + (b.y - a.y) * (x - a.x) / (b.x - a.x) } ?: line.minBy { abs(it.x - x) }.y
        val xs = List(41) { x0 + span * it / 40 }; val ys = xs.map(::at); val lo = ys.min(); val hi = ys.max(); if (hi - lo < 0.07 * span) return FLAT; val i = ys.indexOf(lo); val j = ys.indexOf(hi); val near = 0.22 * width; val rise = min(ys.first(), ys.last()) - lo; val drop = hi - max(ys.first(), ys.last())
        if (rise > 0.25 * (hi - lo) && abs(xs[i] - lamp) < near) { if (drop > 0.35 * (hi - lo)) return OTHER
            // Just beside the lowest place a V climbs as fast as further out, and a smooth curve hardly at all.
            fun steep(end: Int): Double { val way = abs(xs[end] - xs[i]); val s = 0.24 * way; val d = if (end > i) s else -s; return if (way < 0.1 * span) 0.5 else (at(xs[i] + d) - lo) / (ys[end] - lo).coerceAtLeast(1e-9) / 0.24 }
            val k = (steep(0) + steep(40)) / 2; return if (k < 0.78) CURVE else if (k < 1.5) V else OTHER }
        if (drop > 0.25 * (hi - lo) && abs(xs[j] - lamp) < near) return HILL; return if (line.all { p -> abs(p.y - (ys.first() + (ys.last() - ys.first()) * (p.x - x0) / span)) < 0.07 * span }) FLAT else OTHER }
    /** The true edge of the light: how high above its lowest point at [x] beside the lamp, which stands [off] from the wall. */
    fun edge(x: Double, off: Double, steep: Double) = (sqrt(off * off + x * x) - off) * steep
    fun shape(kind: String, x: Double) = when (kind) { CURVE -> edge(x, 0.2, 1.1); V -> abs(x) * 0.9; FLAT -> 0.25; else -> 0.55 - edge(x, 0.2, 1.1) } }

@Composable private fun Lamp(stage: Stage) { val light = Light.PLUM; val ink = remember { mutableStateListOf<List<Offset>>() }; val now = remember { ArrayList<Offset>() }; var tick by remember { mutableIntStateOf(0) }; var picking by remember { mutableStateOf(false) }; var picked by remember { mutableStateOf<String?>(null) }; var given by remember { mutableStateOf<String?>(null) }; val lampAt = remember { 0.42 + stage.rng.nextDouble() * 0.16 }; val sounds = LocalSounds.current; val run = rememberRun(given, stage.still, 1300); var wide by remember { mutableDoubleStateOf(1.0) }
    val read = picked ?: remember(ink.size, wide) { WallLine.read(ink.flatten().map { P(it.x.toDouble(), -it.y.toDouble()) }, lampAt * wide, wide) }; val tiles = remember { listOf(WallLine.CURVE, WallLine.V, WallLine.FLAT, WallLine.HILL).shuffled(stage.rng) }
    fun on() { val g = read ?: return; given = g; picking = false; val q = Plain(Make.SHAPE, 0.60, WallLine.CURVE, mapOf(Bug.KNOWN to WallLine.V)); stage.answered(q, g, guess = if (picked != null) 0.25 else 0.0, stage = 3); if (g == WallLine.CURVE) sounds.good() else sounds.thud() }
    val say = when { given == null && ink.isNotEmpty() && read == null -> "Draw it from one side of the wall to the other."; given == null -> "This lamp throws a 'cone' of light. Draw its lower edge on the wall."; given == WallLine.CURVE -> "Yes. The wall cuts the cone of light beside its tip: one smooth 'curve'."; given == WallLine.V -> "For a V the wall must go through the bulb. Beside it, the cut is a 'curve'."; else -> "Light spreads as it climbs, so its edge is lowest 'near the lamp'." }
    Place(say, light, high = 74, pad = { if (given != null) { if (run.value >= 1f) Go("Keep it", light) { stage.done(Keep.lamp()) } } else if (picking) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (k in tiles) org.navgurukul.geometry.kit.Press({ picked = k; ink.clear(); picking = false }, Modifier.weight(1f).semantics { contentDescription = k.cap() }, color = light.quiet, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) { val p = remember { Path() }; Canvas(Modifier.fillMaxWidth().height(56.dp)) { p.shape((0..40).map { val x = -0.7 + it * 0.035; Offset((size.width * (0.5 + x * 0.55)).toFloat(), (size.height * (0.80 - WallLine.shape(k, x) * 1.0)).toFloat()) }, false); drawPath(p, light.hot, style = Stroke(3.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
        else Reach { Pick("Pick a line", light) { picking = true }; if (ink.isNotEmpty()) Pick("Rub out", light) { ink.clear() }; Go("Switch it on", light, enabled = read != null) { on() } } }) { val px = dp(1.dp); val s = constraints.box(); wide = s.width.toDouble(); val floor = s.height * 0.86f; val x = (s.width * lampAt).toFloat(); val rim = floor - 92 * px; val low = rim - 34 * px; val path = remember { Path() }; val mine = remember { Path() }
        fun wall(k: String) = (0..60).map { val u = it / 60.0; Offset((s.width * u).toFloat(), low - (WallLine.shape(k, (u - lampAt) * 1.0) * s.width * (if (k == WallLine.CURVE) 1.0 else 1.0)).toFloat()) }
        Canvas(Modifier.fillMaxSize().testTag("wall").semantics { contentDescription = if (given == null) "A dark wall, and a lamp in front of it with a round shade, open at the top." else "The light on the wall has one smooth lower edge, lowest near the lamp." }.fingerFor(given, onDown = { given == null && !picking && it.y < floor }, onMove = { at, by -> if (now.isEmpty()) now += at - by; now += at; tick++ }, onUp = { _, _ -> if (now.size > 2) { picked = null; ink += now.toList() }; now.clear(); tick++ })) { tick
            drawRect(Color(0xFF5B2F63), Offset.Zero, Size(size.width, floor)); for (i in 0..7) for (j in 0..3) drawCircle(Color(0x18FFF2E6), 5 * px, Offset(size.width * (i + 0.5f * (j % 2)) / 7f, floor * (j + 0.4f) / 4f)); drawRect(Color(0xFF2B1230), Offset(0f, floor), Size(size.width, size.height - floor + 200 * px)); drawRect(Color(0xFF7B4A82), Offset(0f, floor - 9 * px), Size(size.width, 9 * px))
            if (given != null) { val e = wall(WallLine.CURVE); val a = run.value; path.rewind(); path.moveTo(0f, 0f); for (o in e) path.lineTo(o.x, o.y); path.lineTo(size.width, 0f); path.close(); drawPath(path, Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0.95f * a), Color(0xFFFFC861).copy(alpha = 0.62f * a)), Offset(x, low), size.width * 0.9f)); stroke(path, e, Color(0xFFFFF7D6).copy(alpha = a), 3 * px) }
            picked?.let { stroke(mine, wall(it), if (given == null) light.hot else Color(0xFF9B1D63), 4 * px, dashed = given != null) }; for (l in ink) stroke(mine, l, if (given == null) light.hot else Color(0xFF9B1D63), 4 * px, dashed = given != null); if (now.size > 1) stroke(mine, now, light.hot, 4 * px)
            lamp(x, floor, rim, px, path, given != null) } } }
private fun DrawScope.lamp(x: Float, floor: Float, rim: Float, px: Float, path: Path, on: Boolean) { drawOval(Color(0x55000000), Offset(x - 46 * px, floor + 6 * px), Size(92 * px, 16 * px)); drawOval(Color(0xFFD9A441), Offset(x - 30 * px, floor - 2 * px), Size(60 * px, 16 * px)); drawRect(Color(0xFFB9852B), Offset(x - 3.5f * px, rim + 40 * px), Size(7 * px, floor - rim - 34 * px)); path.shape(listOf(Offset(x - 26 * px, rim), Offset(x + 26 * px, rim), Offset(x + 44 * px, rim + 48 * px), Offset(x - 44 * px, rim + 48 * px))); drawPath(path, if (on) Color(0xFFFFB84A) else Color(0xFFC7624A)); drawPath(path, Color(0xFF2B1230), style = Stroke(2.4f * px, join = StrokeJoin.Round)); drawOval(Color(0xFF2B1230), Offset(x - 26 * px, rim - 6 * px), Size(52 * px, 12 * px)); drawOval(if (on) Color(0xFFFFF7D6) else Color(0xFF8A3E33), Offset(x - 23 * px, rim - 4.4f * px), Size(46 * px, 8.8f * px)) }

// ------------------------------------------------ the waxed cheese

@Composable private fun Cheese(stage: Stage) { val light = Light.KITCHEN; val wax = Color(0xFFC8202F); val s = remember { Soap(Body(Form3.CUBE, 5.0), 30.0, stage.still, dye = { wax }, numbered = false) }; val done = remember { Soap(Body(Form3.CUBE, 5.0), 30.0, stage.still, fixed = FIVED.blade, dye = { wax }, numbered = false) }; var one by remember { mutableStateOf<Int?>(null) }; var two by remember { mutableStateOf<Int?>(null) }; var ok by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val b = if (ok == null) s else done; LaunchedEffect(done.ready) { if (done.ready) { if (ok == true) sounds.good() else sounds.thud() } }
    val say = if (ok == null) "One cut opens a 'five-sided' face. How many faces has each piece?" else if (!done.ready) "Here it goes." else (if (ok == true) "Yes. " else "") + "Five split faces and the 'new' one make 6. One whole face more: 7."
    Place(say, light, high = 196, pad = { if (ok != null) { if (done.ready) Go("Keep it", light) { stage.done(Keep.cheese()) } } else { for (k in 0..1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { T(if (k == 0) "One" else "Other", sans(16.sp, light.ink), Modifier.weight(0.28f)); androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { Counts(4..8, if (k == 0) one else two, if (k == 0) "faces on one piece" else "faces on the other", light) { if (k == 0) one = it else two = it } } }
        Go("These", light, enabled = one != null && two != null) { val g = listOf(one!!, two!!).sorted().joinToString(" and "); val q = Plain(Make.COUNT, 0.55, "6 and 7"); ok = g == q.answer; stage.answered(q, g, stage = 3); done.openUp() } } }) { SoapBench(b, light, locked = true, still = stage.still) } }

// ------------------------------------------------ the gate, in words

@Composable private fun Gate(stage: Stage) { val light = Light.DESK; val flag = remember { Flag.rect(90.0, 110.0, 10.0) }; val p = remember { Pencil(flag, stage.still) }; var part by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var odd by remember { mutableStateOf(false) }; var first by remember { mutableStateOf<Boolean?>(null) }; var second by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val wide = remember { Make.spin(flag, Task.What.WIDE) }; val hole = remember { Make.spin(flag, Task.What.HOLE) }; LaunchedEffect(part) { if (part == 2) p.twirl() }; LaunchedEffect(p.whole) { if (p.whole) p.fromTop(true) }; val end = part == 2 && p.whole && !p.moving
    fun take(v: String) { val q = if (part == 0) wide else hole; val r = Make.read(q, v); if (r == null) { odd = true; return }; stage.answered(q, r.first, r.second, stage = 3); if (part == 0) { first = r.second; stage.asked() } else { second = r.second; if (first == true && r.second) sounds.good() else sounds.thud() }; part++; typed = "" }
    val say = when { odd -> "Please write a number of centimetres."; part == 0 -> "A '90 cm' wide gate turns round a pin '10 cm' away. How wide is its circle?"; part == 1 -> "How wide is the 'hole' in the middle? Write 0 for none."; !end -> "Round it goes."; else -> "'200 cm' wide, with a hole of '20 cm': both sides of the pin count." }
    Place(say, light, high = 150, pad = { if (end) Go("Keep it", light) { stage.done(Keep.gate()) } else if (part < 2) Keys(typed, { typed = it; odd = false }, light) { take(it) } }) { if (part == 2) PencilDesk(p, rubs = false, sizes = false) else { val set = rememberGeo(); val path = remember { Path() }; Scribble(light, set, path) } } }

// ------------------------------------------------ piles

/** Piles of round slices: how far each slice has slid, and how wide it is. */
internal enum class Heap(val word: String, val slid: (Double) -> Double, val wide: (Double) -> Double) { STRAIGHT("the straight pile", { 0.0 }, { 1.0 }), LEANING("the leaning pile", { (it - 0.5) * 1.5 }, { 1.0 }), WAVY("the wavy pile", { kotlin.math.sin(it * 6.5) * 0.42 }, { 1.0 }), POINTED("the pointed pile", { 0.0 }, { 1.12 - it * 0.85 }) }
@Composable private fun Piles(stage: Stage) { val light = Light.MINT; val all = remember { Heap.entries.shuffled(stage.rng) }; val on = remember { mutableStateListOf<Heap>() }; var ok by remember { mutableStateOf<Boolean?>(null) }; val sounds = LocalSounds.current; val right = Heap.entries.filter { it != Heap.POINTED }; fun name(l: Collection<Heap>) = Heap.entries.filter { it in l }.joinToString(", ") { it.word }
    val say = if (ok == null) "'Every level slice is the same circle.' Tap each pile that fits." else (if (ok == true) "Yes, all three. " else if (Heap.POINTED in on) "In the pointed pile the circles 'shrink'. " else "The lit ones all fit. ") + "Same slices do not make it an 'upright' can."
    Place(say, light, high = 74, pad = { if (ok == null) Go("These could", light, enabled = on.isNotEmpty()) { val q = Plain(Make.WHOSE, 0.55, name(right), mapOf(Bug.KNOWN to name(listOf(Heap.STRAIGHT)))); val g = name(on); ok = g == q.answer; stage.answered(q, g, stage = 3); if (ok == true) sounds.good() else sounds.thud() } else Go("Keep it", light) { stage.done(Keep.piles()) } }) { val px = dp(1.dp); val s = constraints.box(); fun cell(i: Int) = Rect(Offset(12 * px + (i % 2) * (s.width - 16 * px) / 2, (i / 2) * s.height / 2 + 4 * px), Size((s.width - 32 * px) / 2, s.height / 2 - 12 * px))
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Four piles of round slices." }) { for ((i, h) in all.withIndex()) { val r = cell(i); val lit = if (ok == null) h in on else h in right; drawRoundRect(if (lit) Color.White else Color(0x66FFFFFF), r.topLeft, r.size, CornerRadius(22 * px)); if (lit) drawRoundRect(light.go, r.topLeft, r.size, CornerRadius(22 * px), style = Stroke(3.4f * px)); val k = min(r.width * 0.22f, r.height * 0.24f); val n = 13; val step = r.height * 0.60f / n; val y0 = r.bottom - r.height * 0.18f
            for (j in 0 until n) { val t = j / (n - 1.0); val w = (k * h.wide(t)).toFloat(); val c = Offset(r.center.x + (h.slid(t) * k).toFloat(), y0 - j * step); val col = androidx.compose.ui.graphics.lerp(Color(0xFFE8B04B), Color(0xFFF7D98B), j / (n - 1f)); drawOval(Color(0xFF7A4B08), Offset(c.x - w, c.y - w * 0.3f + step * 0.72f), Size(2 * w, w * 0.6f)); drawRect(Color(0xFFC98A25), Offset(c.x - w, c.y), Size(2 * w, step * 0.72f)); drawOval(col, Offset(c.x - w, c.y - w * 0.3f), Size(2 * w, w * 0.6f)); drawOval(Color(0xFF7A4B08), Offset(c.x - w, c.y - w * 0.3f), Size(2 * w, w * 0.6f), style = Stroke(1.6f * px)) }
            if (lit) { val c = Offset(r.right - 20 * px, r.top + 20 * px); drawCircle(light.go, 11 * px, c); drawLine(Color.White, c + Offset(-5 * px, 0f), c + Offset(-1 * px, 4 * px), 2.4f * px, StrokeCap.Round); drawLine(Color.White, c + Offset(-1 * px, 4 * px), c + Offset(5 * px, -4 * px), 2.4f * px, StrokeCap.Round) } } }
        if (ok == null) for ((i, h) in all.withIndex()) Spot(h.word.cap() + if (h in on) ", marked" else "", cell(i).center, with(androidx.compose.ui.platform.LocalDensity.current) { min(cell(i).width, cell(i).height).toDp() - 6.dp }) { if (h in on) on -= h else on += h } } }
