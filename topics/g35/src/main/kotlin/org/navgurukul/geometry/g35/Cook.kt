package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** Which way a knife that moves by [by] through [at] cuts the cube seen by [see]: 0 across its length, 1 across its depth, 2 flat. Null when it was no stroke. */
internal fun knife(see: Look3, at: Offset, by: Offset, side: Double, least: Float): Int? { if (by.getDistance() < least) return null; val h = side / 2
    fun way(i: Int): Offset { val o = see.at(0.0, 0.0, 0.0); return (if (i == 0) see.at(1.0, 0.0, 0.0) else if (i == 1) see.at(0.0, 1.0, 0.0) else see.at(0.0, 0.0, 1.0)) - o }
    val faces = listOf(0 to see.at(if (see.st > 0) h else -h, 0.0, h), 1 to see.at(0.0, if (see.ct > 0) -h else h, h), 2 to see.at(0.0, 0.0, side)); val face = faces.minBy { (it.second - at).getDistance() }.first
    // The blade goes straight in, so it parts what lies across its stroke on that face.
    val ways = (0..2).filter { it != face }; fun along(i: Int): Float { val w = way(i); return abs(w.x * by.x + w.y * by.y) / w.getDistance().coerceAtLeast(0.01f) }
    return ways.minBy { along(it) } }

private enum class Pan { BET, CUT, FOUR, ONE, COOK, HOT, BATH, WET, WORDS }
private val CHILLI = Dye(Color(0xFFE8842E), dark = Color(0xFF7A2A14)); private val MILK = Dye(Color(0xFFFFF6E4), dark = Color(0xFFC9A48E))

/** Cut a block of paneer and watch its outside grow, though there is no more of it. */
@Composable internal fun CookWay(stage: Stage) { val light = Light.KITCHEN; val deep = stage.depth >= 3; val dp = dp(1); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val art = remember(dp) { Draw35(dp) }; val goal = if (deep) 4 else 2
    var step by remember { mutableStateOf(Pan.BET) }; var typed by remember { mutableStateOf("") }; var bet by remember { mutableStateOf("") }; var ok by remember { mutableStateOf(false) }; var off by remember { mutableStateOf("") }; val n = remember { mutableStateListOf(1, 1, 1) }; val open = remember { List(3) { null } }.map { rememberEase(0.0, stage.still) }; val turn = rememberEase(-32.0, stage.still); var from by remember { mutableStateOf<Offset?>(null) }; var to by remember { mutableStateOf(Offset.Zero) }; var turning by remember { mutableStateOf(false) }; var heat by remember { mutableDoubleStateOf(0.0) }; var hot by remember { mutableStateOf(false) }; var strokes by remember { mutableIntStateOf(0) }
    val quest = remember { if (deep) Make.like("three-at-once", stage.rng, stage.world) { (it as ThreeAtOnce).k == HALF } else Make.like("how-much-cover", stage.rng, stage.world) { (it as HowMuchCover).k == HALF } }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: Pan) { step = s; typed = ""; stage.asked() }
    if (step == Pan.WORDS) { WordsOnly(stage, quest, light) { stage.done(if (deep) Keepsake("Make a thing smaller: its weight falls faster than its skin. A tenth as tall has 'ten times' the skin for its weight.", "1,000 ÷ 100 = 10", "Paneer in 2 cm cubes: 4 times the outside") else Keepsake("Pieces half as wide have 'twice the outside' in all, so more of them is near the heat. Small pieces cook first.", "8 × 96 = 768 = 2 × 384", "8 cm paneer, cut once each way")) }; return }
    val cuts = Cuts(8, n[0] - 1, n[1] - 1, n[2] - 1); fun cut(i: Int) { if (n[i] >= goal) return; n[i] *= 2; strokes++; buzz(); sounds.thud(); open[i].set(open[i].v * 0.4); open[i].go(1.0, 380) { if (n.all { it == goal } && step == Pan.CUT) { sounds.good(); onto(if (deep) Pan.FOUR else Pan.ONE) } } }
    val frames = rememberFrames(on = hot && step == Pan.COOK && !stage.still) { dt -> heat = (heat + dt * 0.8).coerceAtMost(2.0) }; LaunchedEffect(heat >= 2.0) { if (heat >= 2.0 && step == Pan.COOK) { sounds.good(); onto(Pan.HOT) } }
    val say = when (step) {
        Pan.BET -> if (deep) "Cut this 8 cm paneer into '2 cm' cubes. How many times as much 'outside'?" else "'384 cm²' of spicy outside. Cut it once each way: how much outside then?"
        Pan.CUT -> if (strokes == 0) "'Swipe' across a side to cut it. Every cut opens two white faces." else if (cuts.pieces < goal * goal * goal && n.any { it > 1 } && n.any { it == 1 }) "Now 'another way': swipe across what is still whole." else "Go on, until every piece is '2 cm' wide."
        Pan.FOUR -> "${if (ok) "'4 times', as you said" else "'4 times'"}, for the same paneer. Every halving doubles it."
        Pan.ONE -> if (ok) "'768', as you said. How much outside has one piece, 'half as wide'?" else "'768 cm²', twice as much. How much outside has one piece, 'half as wide'?"
        Pan.COOK -> "${if (off.isEmpty()) "Yes, '96': a quarter" else "'96', not $off: a quarter"}, but there are 8 of them. Hold the 'flame' and watch."
        Pan.HOT -> "Small pieces are hot right through. The big one's 'middle' is still cold."
        Pan.BATH -> "The water on you after a bath is '1 part in 100' of your weight. And if you were 'a tenth' as tall?"
        else -> "${if (ok) "Yes, '10 in 100'" else "'10 in 100'"}: 100 times less skin, but 1,000 times less weight. A wet 'mouse' carries about its own weight." }
    Place(say, light, high = if (step in listOf(Pan.BET, Pan.ONE, Pan.BATH)) 224 else 76, pad = { when (step) {
        Pan.BET -> { Line(typed, light, after = if (deep) "times" else "cm²"); Keys(typed, { typed = it }, light, 6); val t = if (deep) 4.r else 768.r; Go("Cut it", light, isRight(typed, t) != null) { bet = asWritten(typed); ok = isRight(typed, t) == true; stage.answered(Plain("how-much-cover", if (deep) 0.6 else 0.45, num(t)), if (ok) num(t) else bet, ok, stage = 2); onto(Pan.CUT) } }
        Pan.CUT -> Reach { for ((i, w) in listOf("Cut along", "Cut across", "Cut flat").withIndex()) Pick(w, light, enabled = n[i] < goal && !open[i].busy) { cut(i) } }
        Pan.ONE -> { Line(typed, light, after = "cm²"); Keys(typed, { typed = it }, light, 6); Go("Check", light, isRight(typed, 96.r) != null) { val r = isRight(typed, 96.r) == true; stage.answered(Plain("how-much-cover", 0.45, "96", mapOf(Bug.DOUBLE to "192")), if (r) "96" else asWritten(typed), r, stage = 2); off = if (r) "" else readBack(typed); if (r) sounds.good(); onto(Pan.COOK) } }
        Pan.COOK -> Pick("A little longer", light) { heat = (heat + 0.5).coerceAtMost(2.0) }
        Pan.BATH -> { Line(typed, light, after = "parts in 100"); Keys(typed, { typed = it }, light, 6); Go("Check", light, isRight(typed, 10.r) != null) { ok = isRight(typed, 10.r) == true; stage.answered(Plain("will-it-stand", 0.65, "10", mapOf(Bug.STRONG to "1")), if (ok) "10" else asWritten(typed), ok, stage = 3); if (ok) sounds.good(); onto(Pan.WET) } }
        Pan.FOUR -> Go("And if you were small?", light) { onto(Pan.BATH) }
        else -> Go("Now without a picture", light) { onto(Pan.WORDS) } } }) { area ->
        val u = min(area.width * 0.88f / 1.85f, (area.height - 46 * dp) / 2.05f); val see = Look3(turn.v, 27.0, Offset(area.width / 2, area.height * 0.5f + u * 0.46f), u)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = when (step) { Pan.COOK, Pan.HOT -> "A big piece and eight small ones on a hot pan. Heat has gone in ${soft(heat)} cm"; Pan.BATH, Pan.WET -> "Someone wet, and the same person a tenth as tall"; else -> "Paneer in ${cuts.pieces} ${if (cuts.pieces == 1) "piece" else "pieces"}" }; shown = Seen(step.name, n.toList(), see) }
            .fingerFor(step, { o -> if (step == Pan.CUT) { from = o; to = o; true } else if (step == Pan.COOK) { hot = true; true } else if (step == Pan.BET || step == Pan.ONE) { turning = true; true } else false }, { at, by -> if (turning) turn.set((turn.v - by.x / dp * 0.4).coerceIn(-62.0, -14.0)) else if (from != null) to = at },
                { _, _ -> val f = from; if (f != null) { knife(see, (f + to) / 2f, to - f, 1.0, 40 * dp)?.let { if (!open[it].busy) cut(it) } }; from = null; hot = false; turning = false })) {
            with(art) { frames.value; tiles(dp)
                when (step) { Pan.COOK, Pan.HOT -> pan(this@Canvas, heat, hot && step == Pan.COOK, dp, frames.value).also { geo(set, if (step == Pan.HOT) "hot all through" else "${soft(heat)} cm in", Offset(size.width * 0.70f, size.height * 0.10f), display(20.sp, light.ink)); geo(set, if (step == Pan.HOT) "cold inside" else "", Offset(size.width * 0.27f, size.height * 0.10f), display(20.sp, light.hot)) }
                    Pan.BATH, Pan.WET -> bath(this@Canvas, step == Pan.WET, dp).also { geo(set, "1 in 100", Offset(size.width * 0.34f, size.height - 16 * dp), display(19.sp, light.ink)); geo(set, if (step == Pan.WET) "10 in 100" else "? in 100", Offset(size.width * 0.78f, size.height - 16 * dp), display(19.sp, light.hot)) }
                    else -> { shade(Offset(see.at.x, see.at.y + 0.10f * u), 0.92f * u, 0.20f); pieces(this@Canvas, see, n, open.map { it.v }); from?.let { f -> drawLine(Color(0x99FFFFFF), f, to, 9 * dp, StrokeCap.Round); drawLine(Color.White, f, to, 3 * dp, StrokeCap.Round) }
                        val line = if (step == Pan.ONE) "8 pieces, 768 cm² outside" else if (cuts.pieces == 1) "8 cm wide, 384 cm² outside" else "${cuts.pieces} pieces, ${big(cuts.outside)} cm² outside"; geo(set, line, Offset(size.width / 2, size.height - 15 * dp), display(21.sp, light.ink)) } } } } } }

/** Kitchen tiles, half hidden in the steam. */
private fun DrawScope.tiles(dp: Float) { val s = 62 * dp; var y = 0f; var j = 0; while (y < size.height) { var x = if (j % 2 == 0) 0f else -s / 2; while (x < size.width) { drawRoundRect(Color(0x0DFFFFFF), Offset(x + 1.5f * dp, y + 1.5f * dp), Size(s - 3 * dp, s - 3 * dp), CornerRadius(5 * dp)); x += s }; y += s; j++ } }
/** The cube, 1 wide, in so many pieces each way, a little apart. Its old outside is spiced, every new face is white. */
private fun Draw35.pieces(d: DrawScope, see: Look3, n: List<Int>, open: List<Double>) { val gap = List(3) { (if (n[it] == 1) 0.0 else if (n[it] == 2) 0.20 else 0.12) * open[it] }; val s = List(3) { 1.0 / n[it] }; fun at(i: Int, w: Int) = (-0.5 + i * s[w] + (i - (n[w] - 1) / 2.0) * gap[w]).toFloat()
    for (k in 0 until n[2]) for (j in n[1] - 1 downTo 0) for (i in if (see.st >= 0) 0 until n[0] else n[0] - 1 downTo 0) brush.box(d, see, at(i, 0), at(j, 1), (k * (s[2] + gap[2])).toFloat(), s[0].toFloat(), s[1].toFloat(), s[2].toFloat(), CHILLI) { f -> val old = when (f) { 0 -> i == n[0] - 1; 1 -> i == 0; 2 -> j == n[1] - 1; 3 -> j == 0; 4 -> k == n[2] - 1; else -> k == 0 }; if (old) CHILLI else MILK } }
/** Cut open, on an iron pan: heat has come [inn] cm in from every side. One piece 8 cm wide, and eight of 4 cm. */
private fun Draw35.pan(d: DrawScope, inn: Double, burning: Boolean, dp: Float, t: Float) = with(d) { val cm = min(size.width * 0.90f / 18.2f, size.height * 0.60f / 18f); val y0 = size.height * 0.17f; val high = 18.4f * cm; val x0 = (size.width - 18.2f * cm) / 2
    drawRoundRect(Color(0x40000000), Offset(x0 - 10 * dp, y0 - 4 * dp), Size(18.2f * cm + 20 * dp, high + 20 * dp), CornerRadius(26 * dp)); drawRoundRect(Color(0xFF2E2323), Offset(x0 - 10 * dp, y0 - 10 * dp), Size(18.2f * cm + 20 * dp, high + 16 * dp), CornerRadius(26 * dp)); drawRoundRect(Color(0xFF453535), Offset(x0 - 4 * dp, y0 - 4 * dp), Size(18.2f * cm + 8 * dp, high + 4 * dp), CornerRadius(21 * dp))
    fun piece(x: Float, y: Float, side: Float) { drawRect(Color(0xFFE8842E), Offset(x, y), Size(side * cm, side * cm)); val m = 5; for (i in 1..m) { val f = i / m.toFloat(); val r = (inn * f).toFloat(); val left = side - 2 * r; if (left <= 0.02f) break; drawRect(lerp(Color(0xFFF0933C), Color(0xFFFFE7BE), f), Offset(x + r * cm, y + r * cm), Size(left * cm, left * cm)) }; val cold = side - 2 * inn.toFloat(); if (cold > 0.02f) drawRect(Color(0xFFD7EEF2), Offset(x + inn.toFloat() * cm, y + inn.toFloat() * cm), Size(cold * cm, cold * cm)); drawRect(Color(0xFF7A2A14), Offset(x, y), Size(side * cm, side * cm), style = Stroke(1.8f * dp)) }
    piece(x0, y0 + (high - 8 * cm) / 2, 8f); for (j in 0..3) for (i in 0..1) piece(x0 + (9.4f + i * 4.6f) * cm, y0 + 0.2f * cm + j * 4.6f * cm, 4f)
    val fy = size.height - 10 * dp; for (i in -3..3) { val h = (if (burning) 44 + 9 * sin(t * 9 + i * 1.7f) else 24f) * dp * (1 - abs(i) * 0.12f); val x = size.width / 2 + i * 21 * dp; for ((c, s) in listOf(Color(0xFFFFB03B) to 1f, Color(0xFFFFF0B0) to 0.5f)) { path.rewind(); path.moveTo(x - 10 * dp * s, fy); path.quadraticTo(x - 12 * dp * s, fy - h * 0.5f * s, x, fy - h * s); path.quadraticTo(x + 12 * dp * s, fy - h * 0.5f * s, x + 10 * dp * s, fy); path.close(); drawPath(path, c) } } }
/** Someone just out of the bath and the same person a tenth as tall. The water on them is equally thick, so on the small one it is a coat. The small one is drawn larger: we look through a glass. */
private fun Draw35.bath(d: DrawScope, wet: Boolean, dp: Float) = with(d) { val water = Color(0xFF8FD8F0); val skin = Color(0xFF8A4B2E); val shirt = Color(0xFFFFD36B); val floor = size.height - 34 * dp
    fun person(o: Offset, h: Float, film: Float) { fun limbs(w: Float, c: Color, c2: Color) { drawLine(c2, o + Offset(-0.05f * h, -0.38f * h), o + Offset(-0.07f * h, -0.03f * h), 0.085f * h + w, StrokeCap.Round); drawLine(c2, o + Offset(0.05f * h, -0.38f * h), o + Offset(0.07f * h, -0.03f * h), 0.085f * h + w, StrokeCap.Round); drawLine(c, o + Offset(-0.10f * h, -0.72f * h), o + Offset(-0.19f * h, -0.44f * h), 0.065f * h + w, StrokeCap.Round); drawLine(c, o + Offset(0.10f * h, -0.72f * h), o + Offset(0.19f * h, -0.44f * h), 0.065f * h + w, StrokeCap.Round); drawLine(c, o + Offset(0f, -0.70f * h), o + Offset(0f, -0.44f * h), 0.20f * h + w, StrokeCap.Round); drawCircle(c, 0.095f * h + w / 2, o + Offset(0f, -0.90f * h)) }
        limbs(film, water, water); limbs(0f, skin, skin); drawRoundRect(shirt, o + Offset(-0.115f * h, -0.50f * h), Size(0.23f * h, 0.21f * h), CornerRadius(0.03f * h)); drawLine(Color(0xFFE0A93A), o + Offset(-0.115f * h, -0.455f * h), o + Offset(0.115f * h, -0.455f * h), 0.018f * h); drawArc(Color(0xFF2B1220), 180f, 180f, true, o + Offset(-0.10f * h, -1.0f * h), Size(0.20f * h, 0.18f * h)); for (s in listOf(-1, 1)) drawCircle(Color(0xFF2B1220), 0.011f * h, o + Offset(s * 0.035f * h, -0.885f * h)) }
    val h = min(size.height * 0.80f, size.width * 0.86f); drawOval(Color(0x408FD8F0), Offset(size.width * 0.34f - h * 0.26f, floor - 8 * dp), Size(h * 0.52f, 18 * dp)); person(Offset(size.width * 0.34f, floor), h, 0.012f * h)
    val r = min(size.width * 0.17f, h * 0.30f); val c = Offset(size.width * 0.78f, floor - h * 0.44f); val o = Offset(size.width * 0.78f, floor); person(o, h * 0.10f, if (wet) 0.012f * h else 0f); drawLine(Color(0x80FFF6EA), o + Offset(0f, -h * 0.11f), c + Offset(0f, r), 1.6f * dp); drawCircle(Color(0x33FFF6EA), r, c); drawCircle(Color(0xFFFFF6EA), r, c, style = Stroke(3 * dp)); person(c + Offset(0f, r * 0.72f), r * 1.42f, if (wet) 0.17f * r * 1.0f else 0f) }
