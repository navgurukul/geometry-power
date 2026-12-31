package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

private enum class Slip { ORDER, CLAY, TILE, LOAD, RUB, INSIDE, SKIN, SKINNED, TEN, TENTOLD, FIVE, FIVETOLD, WORDS }

/** An elephant cut out in side view with straw showing wherever a finger rubbed. */
private class Stuffed(private val dp: Float) { private var made: Path? = null; private var u = 0f; private val hole = Path(); private var count = -1; private val hatch = Path()
    fun shape(size: Float): Path = made.takeIf { u == size } ?: Figures.outline(Figures.ELEPHANT, size).also { made = it; u = size; hatch.rewind(); val b = it.getBounds(); val step = 7 * dp; var y = b.top; var j = 0; while (y < b.bottom) { var x = b.left - (j % 3) * 6 * dp; while (x < b.right) { val l = (15 + (j * 7 + (x / 9).toInt()) % 11) * dp; hatch.moveTo(x, y + ((x / 13).toInt() % 3) * dp); hatch.lineTo(x + l, y - 2 * dp + ((x / 17).toInt() % 4) * dp); x += l + 5 * dp }; y += step; j++ } }
    fun DrawScope.straw(at: Offset, size: Float, rubbed: List<Offset>, whole: Float) { if (rubbed.isEmpty() && whole <= 0f) return; val s = shape(size); if (count != rubbed.size) { hole.rewind(); for (o in rubbed) hole.addOval(Rect(o - at, 25 * dp)); count = rubbed.size }
        translate(at.x, at.y) { val b = s.getBounds(); fun fill() { clipPath(s) { drawRect(Color(0xFFE9C063), b.topLeft, b.size); drawPath(hatch, Color(0xFFB98528), style = Stroke(2.2f * dp, cap = StrokeCap.Round)); for ((x0, y0, x1, y1) in POLES) drawLine(Color(0xFF6F8B3A), Offset(x0 * size, -y0 * size), Offset(x1 * size, -y1 * size), 8 * dp, StrokeCap.Round); for ((x0, y0, x1, y1) in ROPES) drawLine(Color(0xFF7A4A1C), Offset(x0 * size, -y0 * size), Offset(x1 * size, -y1 * size), 2.6f * dp); drawPath(s, Color(0xFFD9733F), style = Stroke(11 * dp, join = StrokeJoin.Round)) }; drawPath(s, Color(0xFF6E3018), style = Stroke(1.6f * dp, join = StrokeJoin.Round)) }
            if (whole >= 1f) fill() else { if (whole > 0) { hole.addOval(Rect(Offset(-0.05f * size, -0.55f * size), whole * size * 0.95f)); count = -1 }; clipPath(hole) { fill() } } } }
    companion object { val POLES = listOf(floatArrayOf(-0.45f, 0.64f, 0.45f, 0.70f), floatArrayOf(-0.32f, 0.02f, -0.32f, 0.66f), floatArrayOf(0.17f, 0.02f, 0.17f, 0.68f), floatArrayOf(0.17f, 0.68f, 0.38f, 0.90f)); val ROPES = List(6) { i -> val x = -0.42f + 0.16f * i; floatArrayOf(x, 0.36f, x + 0.05f, 0.92f) } + List(3) { i -> floatArrayOf(-0.44f, 0.12f + 0.12f * i, -0.20f, 0.14f + 0.12f * i) } + List(3) { i -> floatArrayOf(0.05f, 0.12f + 0.12f * i, 0.29f, 0.14f + 0.12f * i) } } }

/** An order for a giant. Ella works one out, the learner finishes the second, and does the third alone. */
@Composable internal fun StrawWay(stage: Stage) { val light = Light.STRAW; val deep = stage.depth >= 3; val dp = dp(1); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val art = remember(dp) { Draw35(dp) }; val stuffed = remember(dp) { Stuffed(dp) }
    var step by remember { mutableStateOf(if (deep) Slip.LOAD else Slip.ORDER) }; val wrote = remember { mutableStateListOf("", "") }; var row by remember { mutableIntStateOf(0) }; var ok by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val stamps = remember { mutableStateListOf(1, 0, 0) }; var tried by remember { mutableIntStateOf(0) }; var off by remember { mutableIntStateOf(0) }; val pop = rememberEase(1.0, stage.still); val rubbed = remember { mutableStateListOf<Offset>() }; val whole = rememberEase(0.0, stage.still)
    val quest = remember { Make.without(if (deep) Bug.CUBE else Bug.STRONG, stage.rng, stage.world) }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: Slip) { step = s; wrote[0] = ""; wrote[1] = ""; row = 0; stage.asked() }
    if (step == Slip.WORDS) { WordsOnly(stage, quest, light) { stage.done(Keepsake("A giant idol is straw inside. Its clay is a skin, 'as thick as a finger' at any size, so it grows only two ways.", "20 × 20 = 400, not 20 × 20 × 20 = 8,000", "Five times as tall: 125 bags solid, 25 as a skin")) }; return }
    fun stamp(i: Int) { stamps[i] = stamps[i] % 3 + 1; pop.set(0.0); pop.go(1.0, 220); buzz(); sounds.thud(); off = 0 }
    fun skin(k: Int) = Plain("which-ways", if (k == 5) 0.55 else 0.45, "${k * k}", mapOf(Bug.CUBE to "${k * k * k}"))
    fun check(k: Int, q: Plain, truth: Int, next: Slip, level: Int = 3) { ok = isRight(wrote[0], truth.r) == true; said = readBack(wrote[0]); stage.answered(q, if (ok) "$truth" else asWritten(wrote[0]), ok, guess = if (next == Slip.RUB) 0.3 else 0.0 /* the 20 stands in the question */, stage = level); if (ok) sounds.good(); onto(next) }
    val k = when (step) { Slip.TEN, Slip.TENTOLD -> 10; Slip.FIVE, Slip.FIVETOLD -> 5; else -> 20 }
    // The slip: what each line of the order says so far.
    val hollow = step >= Slip.SKINNED; val rows = ArrayList<Triple<String, String, Int>>(); fun times(n: Int) = List(n) { "$k" }.joinToString(" × ")
    if (deep && step == Slip.LOAD) { rows += Triple("small one", "1 bag on 1 tile", 1); rows += Triple("this one", "? on each tile", 2) } else if (step != Slip.ORDER) { rows += Triple("garlands", "$k", 0); rows += Triple("sheets of gold", if (step == Slip.FIVE) "?" else "${times(2)} = ${big(k * k)}", 1)
        rows += Triple(if (k == 20 && !hollow) "bags of clay" else "bags, solid", if (step == Slip.FIVE) "?" else "${times(3)} = ${big(k * k * k)}", 2); if (hollow) rows += Triple("bags, as skin", if (step == Slip.TEN || step == Slip.FIVE) "?" else "${times(2)} = ${big(k * k)}", 3) }
    val say = when (step) {
        Slip.ORDER -> when (off) { 1 -> "Gold paper is a 'cover'. Along and up: how many ways does it grow?"; 2 -> "Clay is a 'filling'. Up, long and wide: how many ways does it grow?"; else -> "An order '20 times' as tall! Give the gold and the clay one 'stamp' for each way they grow." }
        Slip.CLAY -> "'8,000 bags', a whole truck! Its feet cover 400 tiles, like the gold."
        Slip.TILE -> "8,000 ÷ 400 is '20 bags' on each tile. That is far too much for clay."
        Slip.LOAD -> "An order: '20 times' as tall. If it were solid clay, how many bags would each tile under it carry?"
        Slip.RUB -> if (rubbed.isEmpty()) (if (!deep) "So how do idol makers do it? 'Rub' the clay and look inside." else if (ok) "'20', yes: too much for clay. So how do they do it? 'Rub' it and look." else "8,000 ÷ 400 = '20', too much for clay. So how do they do it? 'Rub' it.") else "There is something 'yellow' in there. Go on rubbing."
        Slip.INSIDE -> "'Straw', tied on bamboo. Only the skin is clay, as thick as a finger."
        Slip.SKIN -> "The small one's skin takes 1 bag. Skin 'just as thick' here: how many bags?"
        Slip.SKINNED -> if (deep && !ok) "The skin stays thin, so it grows 'two' ways: 400 bags, not $said." else if (deep) "Yes, '400': the skin grows two ways only. Now 1 on each tile." else "The skin grows two ways, like the gold: '400 bags'. Now 1 on each tile."
        Slip.TEN -> "The next is '10 times' as tall. How many bags for its 'skin'?"
        Slip.TENTOLD -> if (ok) "'100', like the gold paper. It could never be 1,000: the skin stays thin." else "'100', not $said. The skin stays as thick as a finger, so only 10 × 10."
        Slip.FIVE -> "The last is all yours: '5 times' as tall. How many bags solid, and as a skin?"
        else -> if (ok) "'125' solid, '25' as a skin. That order is ready to go." else "Solid grows three ways: '125'. The skin two ways: '25'." }
    Place(say, light, high = if (step in listOf(Slip.LOAD, Slip.SKIN, Slip.TEN, Slip.FIVE)) 224 else if (step == Slip.ORDER) 128 else 76, pad = { when (step) {
        Slip.ORDER -> { Reach { Pick("Stamp the gold", light) { stamp(1) }; Pick("Stamp the clay", light) { stamp(2) } }; Go("Send it", light, stamps[1] > 0 && stamps[2] > 0) { val right = stamps[1] == 2 && stamps[2] == 3; if (tried == 0) { fun p(n: Int) = "${listOf(1, 20, 400, 8000)[n]}"
            stage.answered(Plain("three-at-once", 0.4, "20, 400, 8000", mapOf(Bug.SQUARE to "20, 400, 400", Bug.DOUBLE to "20, 20, 20")), "20, ${p(stamps[1])}, ${p(stamps[2])}", right, stage = 2) }; tried++; if (right) { sounds.good(); onto(Slip.CLAY) } else { sounds.thud(); off = if (stamps[1] != 2) 1 else 2 } } }
        Slip.CLAY -> Go("Will it stand?", light) { onto(Slip.TILE) }; Slip.TILE -> Go("What do they do?", light) { onto(Slip.RUB) }
        Slip.LOAD -> { Line(wrote[0], light, after = "bags a tile"); Keys(wrote[0], { wrote[0] = it }, light, 6); Go("Check", light, isRight(wrote[0], 20.r) != null) { check(20, Plain("will-it-stand", 0.55, "20", mapOf(Bug.STRONG to "1")), 20, Slip.RUB) } }
        Slip.RUB -> Pick("Scrape it for me", light, enabled = !whole.busy) { whole.go(1.0, 900) { sounds.good(); onto(Slip.INSIDE) } }
        Slip.INSIDE -> Go(if (deep) "How much clay, then?" else "So how much clay?", light) { onto(if (deep) Slip.SKIN else Slip.SKINNED) }
        Slip.SKIN -> { Line(wrote[0], light, after = "bags"); Keys(wrote[0], { wrote[0] = it }, light, 6); Go("Check", light, isRight(wrote[0], 400.r) != null) { check(20, skin(20), 400, Slip.SKINNED) } }
        Slip.SKINNED -> Go("The next order", light) { onto(if (deep) Slip.FIVE else Slip.TEN) }
        Slip.TEN -> { Line(wrote[0], light, after = "bags"); Keys(wrote[0], { wrote[0] = it }, light, 6); Go("Check", light, isRight(wrote[0], 100.r) != null) { check(10, skin(10), 100, Slip.TENTOLD) } }
        Slip.TENTOLD -> Go("The last order", light) { onto(Slip.FIVE) }
        Slip.FIVE -> { Row(horizontalArrangement = Arrangement.spacedBy(16.dpx)) { Line(wrote[0], light, before = "Solid", on = row == 0) { row = 0 }; Line(wrote[1], light, before = "Skin", on = row == 1) { row = 1 } }; Keys(wrote[row], { wrote[row] = it }, light, 6)
            if (row == 0 && wrote[1].isEmpty()) Go("And the skin", light, isRight(wrote[0], 125.r) != null) { row = 1 } else Go("Check", light, isRight(wrote[0], 125.r) != null && isRight(wrote[1], 25.r) != null) { val a = isRight(wrote[0], 125.r) == true; val b = isRight(wrote[1], 25.r) == true; ok = a && b; stage.answered(Plain("which-ways", 0.6, "125, 25", mapOf(Bug.CUBE to "125, 125", Bug.SQUARE to "25, 25", Bug.DOUBLE to "5, 5")), "${if (a) "125" else asWritten(wrote[0])}, ${if (b) "25" else asWritten(wrote[1])}", ok, stage = 3); if (ok) sounds.good(); onto(Slip.FIVETOLD) } }
        else -> Go("Now without a picture", light) { onto(Slip.WORDS) } } }) { area ->
        // The giant stands left, its order hangs right of it or under it, whichever leaves more room.
        val line = 27 * dp; val slipHigh = (4 * line + 18 * dp); val u = min(area.width * 0.70f / 1.40f, (area.height - slipHigh - 34 * dp) / 1.02f) * (if (k == 20) 1f else if (k == 10) 0.86f else 0.72f); val floor = area.height - slipHigh - 20 * dp; val at = Offset(area.width * 0.44f - 0.09f * u, floor)
        val seen = remember(u) { val r = android.graphics.Region(); val s = stuffed.shape(u); val b = s.getBounds(); r.setPath(s.asAndroidPath(), android.graphics.Region(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())); val g = 14 * dp; val out = ArrayList<Offset>(); var x = b.left; while (x < b.right) { var y = b.top; while (y < b.bottom) { if (r.contains(x.toInt(), y.toInt())) out += Offset(x, y); y += g }; x += g }; out }
        fun rub(o: Offset) { if (rubbed.isNotEmpty() && (rubbed.last() - o).getDistance() < 7 * dp) return; rubbed += o; if (rubbed.size % 5 == 1) buzz(); val open = seen.count { s -> rubbed.any { (it - at - s).getDistanceSquared() < 25 * dp * 25 * dp } }; if (open > seen.size * 0.42f && !whole.busy) whole.go(1.0, 700) { sounds.good(); onto(Slip.INSIDE) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A giant clay elephant beside a tiny one, and its order: ${rows.joinToString { "${it.first} ${it.second}" }}"; shown = Seen(step.name, rubbed.size, at to u) }.fingerFor(step, { o -> if (step == Slip.ORDER) { val i = ((o.y - floor - 24 * dp) / (line * 1.25f)).toInt(); if (o.y > floor + 15 * dp && i in 1..2) stamp(i); false } else if (step == Slip.RUB && !whole.busy) { rub(o); true } else false }, { o, _ -> if (step == Slip.RUB && !whole.busy) rub(o) }, { _, _ -> })) {
            with(art) { for (i in 0..12) drawLine(Color(0x33C79A3A), Offset(0f, floor + 4 * dp + i * 9 * dp), Offset(size.width, floor + (i % 3) * 2 * dp + i * 9 * dp), 2 * dp); drawRect(Color(0xFFB98A48), Offset(0f, floor), Size(size.width, 5 * dp))
                scaffold(floor, dp); shade(Offset(at.x, floor + 3 * dp), u * 0.62f, 0.18f); val side = Look3(0.0, 0.0, at, u); brush.beast(this@Canvas, Figures.ELEPHANT, side, Pull(), dyes = { if (step >= Slip.RUB && step <= Slip.INSIDE && (it === Dye.GOLD || it === Dye.RED)) Dye.CLAY else it }); if (step < Slip.RUB || step > Slip.INSIDE) brush.garland(this@Canvas, Figures.ELEPHANT, side, Pull(), 3 * dp)
                with(stuffed) { if (step == Slip.RUB) straw(at, u, rubbed, whole.v.toFloat()) else if (step == Slip.INSIDE) straw(at, u, rubbed, 1f) }
                // The small one, true to scale, and an arrow for how tall.
                val s = u / k; val sx = size.width * 0.90f; brush.beast(this@Canvas, Figures.ELEPHANT, Look3(0.0, 0.0, Offset(sx, floor), s), Pull()); val hx = size.width * 0.90f; val top = floor - u; drawLine(light.ink, Offset(hx, floor - s - 7 * dp), Offset(hx, top), 2 * dp, StrokeCap.Round); drawLine(light.ink, Offset(hx - 6 * dp, top), Offset(hx + 6 * dp, top), 2 * dp, StrokeCap.Round); drawRect(light.high, Offset(hx - 23 * dp, floor - u * 0.55f - 13 * dp), Size(46 * dp, 26 * dp)); geo(set, "×$k", Offset(hx, floor - u * 0.55f), display(24.sp, light.hot))
                // The order slip.
                val y0 = floor + 15 * dp; val w = size.width - 28 * dp; val x0 = 14 * dp; drawRoundRect(Color(0x26000000), Offset(x0 + 2 * dp, y0 + 3 * dp), Size(w, slipHigh), CornerRadius(8 * dp)); drawRoundRect(Color(0xFFFFFDF3), Offset(x0, y0), Size(w, slipHigh), CornerRadius(8 * dp)); drawLine(Color(0x55A33A12), Offset(x0 + w * 0.40f, y0 + 6 * dp), Offset(x0 + w * 0.40f, y0 + slipHigh - 6 * dp), 1.4f * dp)
                if (step == Slip.ORDER) listOf("1 garland", "1 gold sheet", "1 bag of clay").forEachIndexed { i, n -> val y = y0 + 9 * dp + line * 1.25f * (i + 0.5f); geo(set, n, Offset(x0 + w * 0.20f, y), sans(15.sp, light.ink))
                    for (j in 0..2) { val c = Offset(x0 + w * (0.51f + 0.175f * j), y); val on = j < stamps[i]; val z = if (on && j == stamps[i] - 1 && i > 0) 1.35f - 0.35f * pop.v.toFloat() else 1f; val a = Size(44 * dp * z, 25 * dp * z); if (!on) drawRoundRect(light.ink.copy(alpha = 0.16f), c - Offset(a.width / 2, a.height / 2), a, CornerRadius(5 * dp), style = Stroke(1.4f * dp)) else rotate((j * 31 + i * 17) % 9 - 4f, c) { drawRoundRect(if (i == 0) Color(0xFF7A5A32) else light.hot, c - Offset(a.width / 2, a.height / 2), a, CornerRadius(5 * dp), style = Stroke(2.4f * dp)); geo(set, "×20", c, display(18.sp, if (i == 0) Color(0xFF7A5A32) else light.hot)) } } } else rows.forEachIndexed { i, (n, v, _) -> val y = y0 + 9 * dp + line * (i + 0.5f); geo(set, n, Offset(x0 + w * 0.20f, y), sans(15.sp, light.ink)); geo(set, v, Offset(x0 + w * 0.70f, y), display((if (v.length > 16) 17 else 19).sp, if ("?" in v || n.endsWith("skin")) light.hot else light.ink)) } } } } }
/** The bamboo that such giants are built inside. */
private fun DrawScope.scaffold(floor: Float, dp: Float) { val pole = Color(0xFFDDBD70); val knot = Color(0xFFC49F50); fun bar(a: Offset, b: Offset, w: Float) { drawLine(pole, a, b, w, StrokeCap.Round); val n = ((b - a).getDistance() / (46 * dp)).toInt(); val d = (b - a) / (b - a).getDistance(); val q = Offset(-d.y, d.x) * (w / 2); for (i in 1..n) { val o = a + (b - a) * (i / (n + 1f)); drawLine(knot, o - q, o + q, 2 * dp) } }
    val step = 104 * dp; var y = floor - 92 * dp; var j = 0; while (y > 26 * dp) { bar(Offset(-4 * dp, y), Offset(size.width + 4 * dp, y + (if (j % 2 == 0) 3 else -3) * dp), 7 * dp); y -= step; j++ }; for (x in listOf(0.07f, 0.50f, 0.95f)) bar(Offset(size.width * x, floor), Offset(size.width * (x + 0.01f), 12 * dp), 9 * dp)
    y = floor - 92 * dp; while (y > 26 * dp) { for (x in listOf(0.07f, 0.50f, 0.95f)) { val o = Offset(size.width * x + 1 * dp, y); for (s in listOf(-1f, 1f)) drawLine(Color(0xFFA9732F), o + Offset(-6 * dp, -6 * dp * s), o + Offset(6 * dp, 6 * dp * s), 2.4f * dp, StrokeCap.Round) }; y -= step } }
private val Int.dpx get() = androidx.compose.ui.unit.Dp(this.toFloat())
