package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private enum class Page { INK, INKED, FAIR, FAIRED, TANK, TANKED, ROAD, ROADED, SMALL, ANT, ANTED, STAND, FELL }

/** Away from clay: a chart that lies, a tank and a road in words, and an ant in a film. */
@Composable internal fun ProveView(stage: Stage) { val news = Light.NEWS; val film = Light.FILM; val dp = dp(1); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val deep = stage.depth >= 3
    val times = remember { if (deep) 2 + stage.rng.nextInt(2) else 4 }; val fair = sqrt(times.toDouble()); val scale = remember { if (stage.rng.nextBoolean()) 20 else 10 }
    var page by remember { mutableStateOf(Page.INK) }; val wrote = remember { mutableStateListOf("", "", "") }; var row by remember { mutableIntStateOf(0) }; var ok by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val tall = rememberEase(times.toDouble(), stage.still); val fall = rememberEase(0.0, stage.still); val grown = rememberEase(1.0, stage.still); var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; val bag = remember { Path() }
    LaunchedEffect(Unit) { stage.asked() }
    fun onto(p: Page) { page = p; for (i in 0..2) wrote[i] = ""; row = 0; stage.asked() }
    fun check(q: Plain, truth: Int, next: Page, level: Int) { ok = isRight(wrote[0], truth.r) == true; said = readBack(wrote[0]); stage.answered(q, if (ok) "$truth" else asWritten(wrote[0]), ok, stage = level); if (ok) sounds.good(); onto(next) }
    val litres = 2 * scale * scale * scale; val paint = 50 * scale * scale; val ladder = 10 * scale; val ant = page >= Page.SMALL; val light = if (ant) film else news
    val f1 = soft(Math.round(fair * 10) / 10.0); val about = if (times == 4) "" else "about "
    val say = when (page) {
        Page.INK -> if (times == 2) "Sales 'doubled', so the paper drew the bag 'twice as tall', same shape. How many times the ink?" else "Sales grew $times times, so the paper drew the bag '$times times as tall'. How many times the ink?"
        Page.INKED -> if (ok) "Yes, '${times * times} times' the ink. It looks far more than it is!" else "It grew wide as well: $times × $times = '${times * times} times' the ink, not $said."
        Page.FAIR -> "Now make it 'fair'. Drag the bag to where it takes just '$times times' the ink."
        Page.FAIRED -> if (ok) "Fair: ${about}'$f1 times' as tall, and as wide, is $times times the ink." else "Fair is $about'$f1 times' as tall. Then the ink grows $f1 × $f1, or $times."
        Page.TANK -> "A model of a water tank is '1/$scale' as tall as the real one, same shape. What does the real one take?"
        Page.TANKED -> if (ok) "Yes: × ${big(scale * scale * scale)} for water, × ${scale * scale} for paint, × $scale for the ladder." else "Three ways, two, and one: water × ${big(scale * scale * scale)}, paint × ${scale * scale}, ladder × $scale."
        Page.ROAD -> "A white line on a road is made 'twice as long', just as wide and thick. How many times the paint?"
        Page.ROADED -> if (ok) "'Twice'. Only one way grew, so only one doubling." else "Just 'twice', not $said. It got longer, but no wider and no thicker."
        Page.SMALL -> "It lifts '10 times' itself. A muscle is as strong as its 'cut face'."
        Page.ANT -> "A film makes it '100 times' as long, same shape. How many times itself can it lift now?"
        Page.ANTED -> if (ok) "A 'tenth' of itself: 100 × 100 the muscle, 100 × 100 × 100 the weight." else "Only a 'tenth' of itself, not $said. Weight grew three ways, muscle only two."
        Page.STAND -> "So what does it do when the film lets go of it?"
        Page.FELL -> if (ok) "It 'cannot stand': it would have to lift all of itself, not a tenth." else "It 'falls'. To stand, it would have to lift all of itself, not a tenth." }
    val typing = page == Page.INK || page == Page.ROAD || page == Page.ANT || page == Page.TANK
    Place(say, light, high = if (page == Page.TANK) 252 else if (typing) 224 else 84, pad = { when (page) {
        Page.INK -> { Line(wrote[0], light, after = "times"); Keys(wrote[0], { wrote[0] = it }, light, 6); Go("Print it", light, isRight(wrote[0], (times * times).r) != null) { check(Plain("how-much-cover", 0.35, "${times * times}", mapOf(Bug.DOUBLE to "$times", Bug.COUNT to if (times > 2) "${times * 2}" else null, Bug.BOXES to "$times")), times * times, Page.INKED, 2) } }
        Page.INKED -> Go("Can it be fair?", light) { tall.go(1.0, 700); onto(Page.FAIR) }
        Page.FAIR -> { Reach { Pick("Smaller", light, enabled = tall.v > 1.01) { moved = true; tall.set(max(1.0, tall.v - 0.1)) }; Pick("Bigger", light, enabled = tall.v < times - 0.01) { moved = true; tall.set(min(times.toDouble(), tall.v + 0.1)) }; Go("This is fair", light, moved && tall.v > 1.01) { ok = stage.estimated(Sense.LENGTH, tall.v, fair); val f = soft(Math.round(fair * 10) / 10.0); stage.answered(Plain("how-much-taller", if (times == 4) 0.45 else 0.62, f, mapOf(Bug.BACK to "$times")), if (ok) f else soft(Math.round(tall.v * 10) / 10.0), ok, guess = 0.15, stage = 3); if (ok) sounds.good() else sounds.thud(); tall.go(fair, 700); onto(Page.FAIRED) } } }
        Page.FAIRED -> Go("The next page", light) { onto(Page.TANK) }
        Page.TANK -> { val names = listOf("litres of water", "ml of paint", "cm of ladder"); Line(wrote[row], light, after = names[row]); Keys(wrote[row], { wrote[row] = it }, light, 7); val read = isRight(wrote[row], 1.r) != null
            if (row < 2) Go("Next one", light, read) { row++ } else Go("Check", light, (0..2).all { isRight(wrote[it], 1.r) != null }) { val truth = listOf(litres, paint, ladder); val good = truth.indices.map { isRight(wrote[it], truth[it].r) == true }; ok = good.all { it }; fun by(f: (Int) -> Int, a: (Int) -> Int) = "${2 * f(scale)}, ${50 * a(scale)}, $ladder"
                stage.answered(Plain("three-at-once", 0.6, truth.joinToString(", "), mapOf(Bug.DOUBLE to by({ it }, { it }), Bug.SQUARE to by({ it * it }, { it * it }), Bug.COUNT to by({ it * 3 }, { it * 2 }), Bug.EDGE to "$litres, $paint, ${10 * scale * scale}")), wrote.mapIndexed { i, w -> if (good[i]) "${truth[i]}" else asWritten(w) }.joinToString(", "), ok, stage = 3); if (ok) sounds.good(); page = Page.TANKED } }
        Page.TANKED -> Go("One more", light) { onto(Page.ROAD) }
        Page.ROAD -> { Line(wrote[0], light, after = "times"); Keys(wrote[0], { wrote[0] = it }, light, 6); Go("Check", light, isRight(wrote[0], 2.r) != null) { check(Plain("which-ways", 0.45, "2", mapOf(Bug.CUBE to "8")), 2, Page.ROADED, 3) } }
        Page.ROADED -> if (deep) Go("To the cinema", light) { grown.set(0.0); onto(Page.SMALL) } else Go("That is all", light) { finish(stage, false) }
        Page.SMALL -> Go("Make it a giant", light) { grown.go(1.0, 1400); onto(Page.ANT) }
        Page.ANT -> { Line(wrote[0], light, after = "times itself"); Keys(wrote[0], { wrote[0] = it }, light, 6, parts = true); Go("Check", light, isRight(wrote[0], rat(1, 10)) != null) { ok = isRight(wrote[0], rat(1, 10)) == true; said = readBack(wrote[0]); stage.answered(Plain("will-it-stand", 0.7, "1/10", mapOf(Bug.STRONG to "10")), if (ok) "1/10" else asWritten(wrote[0]), ok, stage = 4); if (ok) sounds.good(); onto(Page.ANTED) } }
        Page.ANTED -> Go("Let go of it", light) { onto(Page.STAND) }
        Page.STAND -> Reach { for ((t, right) in listOf("It stands" to false, "It falls" to true)) Pick(t, light) { ok = right; stage.answered(Plain("will-it-stand", 0.5, "falls", mapOf(Bug.STRONG to "stands")), if (right) "falls" else "stands", right, guess = 0.5, stage = 4); page = Page.FELL; buzz(); fall.go(1.0, 900) { sounds.thud() } } }
        Page.FELL -> Go("That is all", light, !fall.busy) { finish(stage, true) } } }) { area ->
        if (ant) Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (page == Page.FELL) "A cinema. The giant ant lies flat on the town." else if (page == Page.SMALL) "A cinema. A small ant in the grass, with a big leaf on its back." else "A cinema. A giant ant stands over a town. Its legs are 100 times as thick, too."; shown = Seen(page.name) }) { cinema(fall.v.toFloat(), grown.v.toFloat(), dp) }
        else { val base = area.height - 40 * dp; val one = min((area.height - 66 * dp) / (times * 1.02f), area.width * 0.90f / (times + 1.5f) / 0.86f); val x1 = area.width * 0.06f + 0.43f * one; val x2 = area.width * 0.97f - 0.43f * one * times; fun top() = Offset(x2, base - one * tall.v.toFloat() - 14 * dp)
            var raw by remember { mutableStateOf(1.0) }
            val chart = page <= Page.FAIRED; val tank = page <= Page.TANKED; val h = min(52 * dp, (area.height - 60 * dp) / 3.7f); val free = area.height - 50 * dp - h * 3.7f; val band = if (free > 104 * dp) min(free - 12 * dp, 220 * dp) else 0f; val y0 = 50 * dp + band + (free - band) / 2 + h * 0.4f; fun line(i: Int) = y0 + h * (i + 1) - (if (tank) 0f else h * 0.4f)
            Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (chart) "A newspaper chart: a small money bag, and one ${soft(tall.v)} times as tall" else if (page <= Page.TANKED) "Notes: the model holds 2 litres, takes 50 ml of paint and has a 10 cm ladder" else "Notes: a road line, twice as long, just as wide and thick"; shown = Seen(page.name, tall.v, top()) }.fingerFor(page, { o -> if (page == Page.FAIR && !tall.busy && (o - top()).getDistance() < 48 * dp) { held = true; raw = tall.v; true } else false }, { _, by -> raw -= by.y / one; moved = true; tall.set(raw.coerceIn(1.0, times.toDouble())) }, { _, _ -> held = false })) {
                if (chart) { if (bag.isEmpty) purse(bag); paper(dp); drawLine(news.ink, Offset(14 * dp, base), Offset(size.width - 14 * dp, base), 2.2f * dp)
                    fun put(x: Float, k: Float) { translate(x, base) { scale(one * k, one * k, Offset.Zero) { drawPath(bag, Color(0xFF2E6B4F)); drawLine(Color(0xFFE9C46A), Offset(-0.17f, -0.735f), Offset(0.17f, -0.735f), 0.05f, StrokeCap.Round); drawPath(bag, news.ink, style = Stroke(2f * dp / (one * k))); drawCircle(Color(0xFFE9C46A), 0.13f, Offset(0f, -0.33f)); drawCircle(Color(0xFF2E6B4F), 0.075f, Offset(0f, -0.33f)) } } }
                    put(x1, 1f); put(x2, tall.v.toFloat()); if (page == Page.FAIR && !tall.busy) knob(top(), Offset(0f, 1f), held)
                    geo(set, "100 sold", Offset(max(x1, 46 * dp), base + 18 * dp), sans(16.sp, news.ink)); geo(set, "${times}00 sold", Offset(x2, base + 18 * dp), sans(16.sp, news.ink)); val t = if (page == Page.INK) "× $times as tall" else if (page == Page.INKED) "$times × $times = ${times * times}" else if (page == Page.FAIR) tall.v.let { v -> val r = Math.round(v * 10); if (r == 10L) "just as tall" else "${soft(r / 10.0)} times as tall" } else "$about$f1 × $f1 = $times"; geo(set, t, Offset(size.width * (if (page == Page.INK || page == Page.INKED) 0.25f else 0.36f).coerceAtLeast(78 * dp / size.width), 20 * dp), display(20.sp, news.hot)) }
                else { paper(dp); geo(set, "Readers ask", Offset(size.width / 2, 22 * dp), display(23.sp, news.ink)); for (d in listOf(40f, 44f)) drawLine(news.ink, Offset(20 * dp, d * dp), Offset(size.width - 20 * dp, d * dp), 1.4f * dp); val rows = if (page <= Page.TANKED) listOf(Triple("holds", "2 litres", "litres"), Triple("paint", "50 ml", "ml"), Triple("ladder", "10 cm", "cm")) else listOf(Triple("long", "× 2", ""), Triple("wide, thick", "stays", ""), Triple("paint", "?", "")); if (band > 0f) { if (tank) tanks(52 * dp, band, dp, news, scale) else road(52 * dp, band, dp, news, page == Page.ROADED) }
                    if (tank) { geo(set, "model", Offset(size.width * 0.45f, y0), sans(16.sp, news.ink)); geo(set, "real one", Offset(size.width * 0.78f, y0), sans(16.sp, news.ink)) }; val truth = listOf(litres, paint, ladder)
                    rows.forEachIndexed { i, (a, b, unit) -> val y = line(i); drawLine(news.ink.copy(alpha = 0.35f), Offset(20 * dp, y - h / 2), Offset(size.width - 20 * dp, y - h / 2), 1.2f * dp); geo(set, a, Offset(size.width * (if (tank) 0.18f else 0.23f), y), sans(18.sp, news.ink)); geo(set, if (!tank && i == 2 && page == Page.ROADED) "× 2" else b, Offset(size.width * (if (tank) 0.45f else 0.66f), y), display(21.sp, if (!tank && i == 2) news.hot else news.ink))
                        if (tank) geo(set, if (page == Page.TANKED) "${big(truth[i])} $unit" else if (wrote[i].isNotEmpty()) "${readBack(wrote[i])} $unit" else "?", Offset(size.width * 0.78f, y), display(if (page == Page.TANKED) 19.sp else 21.sp, if (page == Page.TANKED || i == row) news.hot else news.ink)) } } }
            if (page == Page.TANK) for ((i, n) in listOf("water", "paint", "ladder").withIndex()) Spot("Write the $n of the real one", Offset(area.width * 0.78f, line(i)), 48.dp) { row = i }
            if (page == Page.FAIR) Knob("knob fair", "Drag the top of the bag. Now ${soft(tall.v)} times as tall", top()) { moved = true; tall.set(min(times.toDouble(), tall.v + 0.1)) } } } }
private fun finish(stage: Stage, ant: Boolean) = stage.done(if (ant) Keepsake("A film can make an ant '100 times' as long, but not strong enough: weight grows three ways, muscle only two.", "k² ÷ k³ = 1 ÷ k", "It would lift a tenth of itself, and fall") else Keepsake("Drawn twice as tall, a picture takes '4 times' the ink. Look at charts with care!", "k × k", "A money bag 4 times as tall took 16 times the ink"))

/** A tied money bag, one high, standing on its middle. */
private fun purse(p: Path) { p.moveTo(-0.30f, 0f); p.cubicTo(-0.50f, -0.02f, -0.44f, -0.42f, -0.16f, -0.70f); p.lineTo(-0.15f, -0.76f); p.cubicTo(-0.22f, -0.86f, -0.26f, -0.94f, -0.22f, -0.98f); p.cubicTo(-0.14f, -1.02f, -0.08f, -0.93f, 0f, -0.97f); p.cubicTo(0.08f, -0.93f, 0.14f, -1.02f, 0.22f, -0.98f); p.cubicTo(0.26f, -0.94f, 0.22f, -0.86f, 0.15f, -0.76f); p.lineTo(0.16f, -0.70f); p.cubicTo(0.44f, -0.42f, 0.50f, -0.02f, 0.30f, 0f); p.close() }
private val leaf = Path()
/** Faint columns of print, as on any page that shines through. */
private fun DrawScope.paper(dp: Float) { val c = Color(0x12000000); for (k in 0..2) { val x = size.width * (0.04f + 0.325f * k); val w = size.width * 0.29f; var y = 10 * dp; var i = k; while (y < size.height - 46 * dp) { drawLine(c, Offset(x, y), Offset(x + w * (if (i % 6 == 5) 0.55f else 1f), y), 3 * dp); y += 9 * dp; i++ } } }

/** A water tank on its stand, [h] high, with a ladder up its side. */
private fun DrawScope.tank(x: Float, base: Float, h: Float, dp: Float, ink: Color) { val w = h * 0.62f; val top = base - h; val foot = h * 0.26f; val pen = Stroke(max(0.5f * dp, min(2f * dp, h * 0.02f)), join = StrokeJoin.Round); for (i in 0..2) { val a = x - w * 0.42f + w * 0.42f * i; drawLine(ink, Offset(a, base), Offset(a, base - foot), pen.width * 1.8f) }; drawLine(ink, Offset(x - w * 0.42f, base - foot * 0.1f), Offset(x, base - foot), pen.width); drawLine(ink, Offset(x + w * 0.42f, base - foot * 0.1f), Offset(x, base - foot), pen.width)
    val body = Size(w, h - foot); drawRoundRect(Color(0xFF4F8FA8), Offset(x - w / 2, top), body, CornerRadius(h * 0.05f)); drawRect(Color(0x33FFFFFF), Offset(x - w * 0.38f, top + h * 0.03f), Size(w * 0.13f, h - foot - h * 0.06f)); for (i in 1..3) drawLine(ink.copy(alpha = 0.35f), Offset(x - w / 2, top + body.height * i / 4), Offset(x + w / 2, top + body.height * i / 4), pen.width); drawRoundRect(ink, Offset(x - w / 2, top), body, CornerRadius(h * 0.05f), style = pen)
    val l = x + w * 0.60f; val r = l + w * 0.15f; for (a in listOf(l, r)) drawLine(ink, Offset(a, base), Offset(a, top - h * 0.03f), pen.width * 1.2f); val n = 11; for (i in 1 until n) { val y = base - (h * 1.03f) * i / n; drawLine(ink, Offset(l, y), Offset(r, y), pen.width) } }
/** The model and the real one, side by side and true to [scale]: the model is hardly more than a dot. */
private fun DrawScope.tanks(top: Float, high: Float, dp: Float, light: Light, scale: Int) { val base = top + high - 12 * dp; val h = high - 20 * dp; val x = size.width * 0.30f; tank(x, base, h / scale, dp, light.ink); drawLine(light.hot, Offset(x, base - h / scale - 30 * dp), Offset(x, base - h / scale - 8 * dp), 1.8f * dp); for (s in listOf(-1f, 1f)) drawLine(light.hot, Offset(x, base - h / scale - 7 * dp), Offset(x + s * 5 * dp, base - h / scale - 13 * dp), 1.8f * dp, StrokeCap.Round); tank(size.width * 0.66f, base, h, dp, light.ink); drawLine(light.ink, Offset(20 * dp, base), Offset(size.width - 20 * dp, base), 1.6f * dp) }
/** Two pieces of road from above, each with its white line. [shown]: how often the first line fits into the second. */
private fun DrawScope.road(top: Float, high: Float, dp: Float, light: Light, shown: Boolean) { val x = 20 * dp; val w = size.width - 40 * dp; val h = min(high * 0.40f, 62 * dp); val one = w * 0.42f; for (i in 0..1) { val y = top + high * (0.27f + 0.48f * i); drawRect(Color(0xFF55585C), Offset(x, y - h / 2), Size(w, h)); for (s in listOf(-1f, 1f)) drawLine(Color(0xFF8A8D90), Offset(x, y + s * h * 0.47f), Offset(x + w, y + s * h * 0.47f), 2 * dp); val long = if (i == 0) one else 2 * one; drawRect(Color.White, Offset(x + w * 0.05f, y - 6 * dp), Size(long, 12 * dp)); if (shown && i == 1) { drawRect(light.hot, Offset(x + w * 0.05f + one, y - 6 * dp), Size(one, 12 * dp), style = Stroke(2.4f * dp)); drawLine(light.hot, Offset(x + w * 0.05f + one, y - 13 * dp), Offset(x + w * 0.05f + one, y + 13 * dp), 2.4f * dp) } } }

/** The film: an ant as long as a street, over a small town. It sinks as [v] goes to 1. [grown]: from an ant on the ground with its leaf, 0, to the giant, 1. */
private fun DrawScope.cinema(v: Float, grown: Float, dp: Float) { val w = size.width; val low = size.height - 34 * dp; val s = min(w * 0.94f, low * 1.55f) * (0.52f + 0.48f * grown); val o = Offset(w / 2, low - 26 * dp)
    drawRect(Color(0xFFFFB37A), Offset(12 * dp, 6 * dp), Size(w - 24 * dp, low - 6 * dp)); drawRect(Color(0xFFFF8E6E), Offset(12 * dp, 6 * dp + low * 0.45f), Size(w - 24 * dp, low * 0.55f - 6 * dp)); drawCircle(Color(0xFFFFE3A8), min(w * 0.94f, low * 1.55f) * 0.16f, Offset(w * 0.76f, low * 0.30f))
    // Down among the grass first. As the ant grows, the grass sinks away and the town comes up.
    if (grown < 1f) for (i in 0..12) { val x = 22 * dp + (w - 44 * dp) * i / 12f; val h = low * (0.34f + 0.30f * ((i * 7) % 5) / 4f) * (1 - grown); val lean = (((i * 5) % 7) - 3) * 5 * dp; leaf.rewind(); leaf.moveTo(x - 5 * dp, low); leaf.quadraticTo(x - 3 * dp, low - h * 0.6f, x + lean, low - h); leaf.quadraticTo(x + 5 * dp, low - h * 0.5f, x + 6 * dp, low); leaf.close(); drawPath(leaf, if (i % 2 == 0) Color(0xFFB4476A) else Color(0xFFC95B72)) }
    for (i in 0..13) { val x = 12 * dp + (w - 24 * dp) * i / 14f; val h = ((14 + i * 23 % 31) * dp * low / (330 * dp) + 20 * dp) * grown; if (h > 1f) drawRect(Color(0xFFB4476A), Offset(x, low - h), Size((w - 24 * dp) / 14f + 1, h)); if (grown > 0.6f) for (j in 0..1) drawRect(Color(0xFFFFD98E), Offset(x + 5 * dp + j * 8 * dp, low - h + 8 * dp), Size(3.4f * dp, 5 * dp)) }
    val dark = Color(0xFF2A0E1E); val body = o.y - s * 0.21f * (1 - v) + 4 * dp * v; fun p(x: Float, y: Float) = Offset(o.x + x * s, body - y * s)
        val ground = low - 2 * dp
    for (side in 0..1) for (i in 0..2) { val a = p(-0.02f + 0.055f * i, -0.01f); val x = -0.20f + 0.22f * i + side * 0.045f + (i - 1) * 0.10f * v; val f = Offset(o.x + (x + 0.04f) * s, ground); val lift = 0.13f * (1 - 0.72f * v); val k = Offset((a.x * 0.45f + f.x * 0.55f), a.y - lift * s); val c = if (side == 0) Color(0xFF5A2440) else dark; drawLine(c, a, k, s * 0.018f, StrokeCap.Round); drawLine(c, k, f, s * 0.013f, StrokeCap.Round) }
    drawOval(dark, p(-0.40f, 0.105f), Size(s * 0.31f, s * 0.20f)); drawOval(dark, p(-0.11f, 0.055f), Size(s * 0.22f, s * 0.105f)); drawOval(dark, p(0.10f, 0.115f), Size(s * 0.17f, s * 0.16f)); drawLine(Color(0x40FFFFFF), p(-0.33f, 0.07f), p(-0.20f, 0.085f), s * 0.012f, StrokeCap.Round); drawCircle(Color(0xFFFFE3A8), s * 0.017f, p(0.215f, 0.055f)); drawCircle(dark, s * 0.008f, p(0.219f, 0.053f))
    for (i in 0..1) { val a = p(0.21f, 0.10f); val k = p(0.27f + 0.03f * i, 0.20f - 0.10f * v); val e = p(0.36f + 0.05f * i, 0.17f - 0.02f * i - 0.13f * v); drawLine(dark, a, k, s * 0.010f, StrokeCap.Round); drawLine(dark, k, e, s * 0.008f, StrokeCap.Round) }
    if (grown < 0.3f) { leaf.rewind(); val a = p(-0.62f, 0.14f); val b = p(0.60f, 0.34f); leaf.moveTo(a.x, a.y); leaf.quadraticTo(p(-0.22f, 0.66f).x, p(-0.22f, 0.66f).y, b.x, b.y); leaf.quadraticTo(p(0.10f, 0.04f).x, p(0.10f, 0.04f).y, a.x, a.y); leaf.close(); drawPath(leaf, Color(0xFF3F8F4F).copy(alpha = 1 - grown / 0.3f)); drawLine(Color(0xFF1F5A30).copy(alpha = 1 - grown / 0.3f), a, b, s * 0.012f, StrokeCap.Round) }
    if (v > 0.6f) for (i in -3..3) drawCircle(Color(0xFFFFE3C8).copy(alpha = 0.55f * (1 - v) + 0.22f), (12 + (i * i * 5) % 9) * dp, Offset(o.x + i * s * 0.13f, ground - 4 * dp)); drawRect(Color(0xFF1B0713), Offset(0f, low), Size(w, size.height - low)); for (i in 0..8) { val x = w * (i + 0.5f) / 9; drawCircle(Color(0xFF1B0713), 13 * dp, Offset(x, low + 6 * dp + (i % 2) * 5 * dp)) } }
