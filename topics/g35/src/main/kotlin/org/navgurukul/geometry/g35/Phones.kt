package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val WIDE = 0.5; private const val THICK = 0.075; internal const val GRAMS = 190
private enum class Lay { BET, PAPER1, PAPER2, PAPER3, LAY, FULL, THICK, PULL, WEIGH, WEIGHED, THREE, DEALT, WORDS }

/** A phone lying on the table, with its thickness, from any side: outline, edge, glass and camera. */
internal class PhoneArt(private val dp: Float) { private val path = Path(); private val n = 20
    private val ring = Array(n) { i -> val a = 2 * PI * (i + 0.5) / n; val r = 0.075; floatArrayOf((r * cos(a) + (if (cos(a) > 0) 1 else -1) * (WIDE / 2 - r)).toFloat(), (r * sin(a) + (if (sin(a) > 0) 1 else -1) * (0.5 - r)).toFloat()) }
    private fun trace(see: Look3, x: Float, y: Float, z: Float, s: Float) { path.rewind(); for ((i, p) in ring.withIndex()) { val a = x + p[0] * s; val b = y + p[1] * (1 - (1 - s) * 0.55f); if (i == 0) path.moveTo(see.x(a, b), see.y(a, b, z)) else path.lineTo(see.x(a, b), see.y(a, b, z)) }; path.close() }
    fun DrawScope.phone(see: Look3, x: Double, y: Double, z: Double, alpha: Float = 1f) { val a = x.toFloat(); val b = y.toFloat(); val c = z.toFloat(); val t = THICK.toFloat(); if (see.cl > 0.05f) for (i in 0..3) { trace(see, a, b, c + t * i / 4, 0.985f); drawPath(path, Color(0xFF14323B), alpha) }
        trace(see, a, b, c + t, 0.985f); drawPath(path, Color(0xFF23525E), alpha); trace(see, a, b, c + t, 0.88f); drawPath(path, Color(0xFF9FD9D6), alpha)
        path.rewind(); for ((i, p) in SHINE.withIndex()) { val u = a + p.first; val v = b + p.second; if (i == 0) path.moveTo(see.x(u, v), see.y(u, v, c + t)) else path.lineTo(see.x(u, v), see.y(u, v, c + t)) }; path.close(); drawPath(path, Color(0x40FFFFFF), alpha); drawCircle(Color(0xFF14323B), 0.013f * see.u, Offset(see.x(a, b + 0.445f), see.y(a, b + 0.445f, c + t)), alpha) }
    private val SHINE = listOf(-0.215f to 0.40f, 0.02f to 0.40f, -0.215f to -0.12f)
    /** A pencil line round a box [w] by [l] with its middle at (x, y). */
    fun DrawScope.pencil(see: Look3, x: Double, y: Double, w: Double, l: Double, color: Color, dash: Boolean, width: Float = 2f) { path.rewind(); listOf(-0.5 to -0.5, 0.5 to -0.5, 0.5 to 0.5, -0.5 to 0.5).forEachIndexed { i, (a, b) -> val o = see.at(x + a * w, y + b * l, 0.0); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); drawPath(path, color, style = Stroke(width * dp, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dash) PathEffect.dashPathEffect(floatArrayOf(8 * dp, 6 * dp)) else null)) }
}
/** The things of a workbench at the edges of the paper: a cutting mat's corner, a pencil, a ruler. */
private fun DrawScope.table(dp: Float, light: Light, pencil: Boolean) { val fibre = light.ink.copy(alpha = 0.06f); for (i in 0..26) { val x = size.width * ((i * 61 % 101) / 101f); val y = size.height * ((i * 37 % 89) / 89f); drawLine(fibre, Offset(x, y), Offset(x + (14 + i % 5 * 5) * dp, y + (i % 3 - 1) * 4 * dp), 1.6f * dp, StrokeCap.Round) }; if (!pencil) return
    val a = Offset(size.width * 0.05f, size.height * 0.10f); val b = Offset(size.width * 0.17f, size.height * 0.44f); val d = (b - a) / (b - a).getDistance(); drawLine(Color(0x26000000), a + Offset(4 * dp, 5 * dp), b + Offset(4 * dp, 5 * dp), 9 * dp, StrokeCap.Butt); drawLine(Color(0xFF2D5D50), a, b, 9 * dp); drawLine(Color(0xFF4C8573), a, b, 3 * dp); drawLine(Color(0xFFC96A5A), a, a + d * (10 * dp), 9 * dp); drawLine(Color(0xFFE9CFA0), b, b + d * (9 * dp), 7 * dp); drawLine(Color(0xFF33200F), b + d * (8 * dp), b + d * (14 * dp), 3 * dp, StrokeCap.Round) }

/** A phone twice as long: lay phones, one after the other, until the big one is full. */
@Composable internal fun PhonesWay(stage: Stage) { val light = Light.KRAFT; val deep = stage.depth >= 2; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val dp = dp(1); val art = remember(dp) { PhoneArt(dp) }
    var step by remember { mutableStateOf(Lay.BET) }; var bet by remember { mutableIntStateOf(1) }; var said by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var laid by remember { mutableIntStateOf(0) }; var hand by remember { mutableStateOf<Offset?>(null) }; var from by remember { mutableStateOf(Offset.Zero) }; val fly = rememberEase(1.0, stage.still); var paper by remember { mutableStateOf(false) }; var ok by remember { mutableStateOf(false) }; var wrote by remember { mutableStateOf("") }
    val tilt = rememberEase(0.0, stage.still); val thick = rememberEase(1.0, stage.still); val deal = rememberEase(0.0, stage.still); var pulling by remember { mutableStateOf(false) }; var raw by remember { mutableStateOf(1.0) }
    val quest = remember { if (deep) Make.without(Bug.CUBE, stage.rng, stage.world) else Make.without(Bug.SQUARE, stage.rng, stage.world, 0.36) }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: Lay) { step = s; typed = ""; stage.asked() }
    if (step == Lay.WORDS) { WordsOnly(stage, quest, light) { stage.done(if (deep) Keepsake("Twice as long and wide, just as thick: '4 phones'. Twice as thick too: '8'. Only the ways that grow count.", "2 × 2 = 4, 2 × 2 × 2 = 8, 3 × 3 × 3 = 27", "Phones laid side by side, then in layers") else Keepsake("A phone twice as long, same shape, is '8 phones': 2 along, 2 across, 2 thick.", "2 × 2 × 2 = 8", "$GRAMS g becomes 1,520 g")) }; return }
    fun put(at: Offset?) { if (laid >= 4 || fly.busy) return; from = at ?: Offset.Unspecified; laid++; buzz(); sounds.pop(); fly.set(0.0); fly.go(1.0, 260) { if (laid == 4 && step == Lay.LAY) { sounds.good(); onto(Lay.FULL) } } }
    val say = when (step) {
        Lay.BET -> if (deep) "A tablet is twice as long and wide as a phone, 'just as thick'. How many phones would make one?" else "One phone, and the edge of one 'twice as long', same shape. How many phones cover it?"
        Lay.PAPER1 -> "Lay me on the paper and 'draw round me'."
        Lay.PAPER2 -> "Again and again, side by side, until the box is 'twice as long' and as wide."
        Lay.PAPER3 -> "How many times did you draw round me?"
        Lay.LAY -> if (laid == 0) "You say '$bet'. Drag phones onto it and see." else if (laid < 3) "Twice as long, and it is wider too. 'Go on'." else "Only a corner is bare. 'One more'."
        Lay.FULL -> if (deep) (if (bet == 4) "'4', as you said. Same shape would be 'twice as thick' too: how many phones then?" else "'4', not $bet: its thickness stayed. Now 'twice as thick' too: how many phones?") else if (bet == 4) "'4 phones' cover it. But it is still as thin as one." else "'4 phones', not $bet: 2 along and 2 across. But it is still as thin as one."
        Lay.THICK -> "Same shape means 'twice as thick' too. How many phones now?"
        Lay.PULL -> if (thick.v < 1.05) "You say '$said'. Pull the top up to 'twice as thick'." else if (thick.v < 2) "Another layer, on 'all four'." else if (said == 8) "'8 phones', just as you said: 2 along, 2 across, 2 thick." else "'8 phones', not $said: the second layer is another 4."
        Lay.WEIGH -> "This phone weighs about '$GRAMS g'. How many grams is the big one?"
        Lay.WEIGHED -> if (ok) "Yes: about '1½ kg'. You would hold it with both hands." else "8 × $GRAMS = '1,520 g', about 1½ kg. You would hold it with both hands."
        Lay.THREE -> "Now one '3 times' as long, in the same shape. How many phones?"
        else -> if (ok) "'27', as you said: 3 layers of 3 × 3." else "'27', not $wrote: 3 along, 3 across, and '3 layers' of 9." }
    Place(say, light, high = if (step in listOf(Lay.WEIGH, Lay.THREE)) 224 else 128, lines = 3, pad = { when (step) {
        Lay.BET -> { Steps("$bet ${if (bet == 1) "phone" else "phones"}", light, "One phone less", "One phone more", bet > 1, bet < 20, { bet-- }) { bet++ }; Reach { if (!deep) Pick("I have paper and a pen", light) { paper = true; onto(Lay.PAPER1) }; Go("That many", light, bet > 1) { stage.answered(if (deep) Plain("which-ways", 0.45, "4", mapOf(Bug.CUBE to "8")) else tileAsk(2, true), "$bet", stage = 2); onto(Lay.LAY) } } }
        Lay.PAPER1 -> Go("Drawn", light) { onto(Lay.PAPER2) }
        Lay.PAPER2 -> Go("The box is full", light) { onto(Lay.PAPER3); bet = 1 }
        Lay.PAPER3 -> { Steps("$bet ${if (bet == 1) "time" else "times"}", light, "One less", "One more", bet > 1, bet < 20, { bet-- }) { bet++ }; Go("That many", light, bet > 1) { stage.answered(tileAsk(2, true), "$bet", stage = 2); laid = 4; onto(Lay.FULL) } }
        Lay.LAY -> Reach { Pick("Lay one", light, enabled = laid < 4) { put(null) } }
        Lay.FULL -> if (deep) { Steps("${said.coerceAtLeast(1)} ${if (said <= 1) "phone" else "phones"}", light, "One phone less", "One phone more", said > 1, said < 40, { said-- }) { said = said.coerceAtLeast(1) + 1 }; Go("That many", light, said > 1) { stage.answered(clayAsk(2, true), "$said", stage = 2); tilt.go(1.0, 900); onto(Lay.PULL) } } else Go("Make it thicker", light) { said = 1; tilt.go(1.0, 900); onto(Lay.THICK) }
        Lay.THICK -> { Steps("$said ${if (said == 1) "phone" else "phones"}", light, "One phone less", "One phone more", said > 1, said < 40, { said-- }) { said++ }; Go("That many", light, said > 1 && !tilt.busy) { stage.answered(clayAsk(2, true), "$said", stage = 2); onto(Lay.PULL) } }
        Lay.PULL -> if (thick.v < 2 || thick.busy) Pick("Twice as thick", light) { if (!thick.busy) thick.go(2.0, 800) { sounds.good() } } else Go(if (deep) "And 3 times as long?" else "How heavy is it?", light) { onto(if (deep) Lay.THREE else Lay.WEIGH) }
        Lay.WEIGH -> { Line(typed, light, after = "g"); Keys(typed, { typed = it }, light, 6); Go("Check", light, isRight(typed, 1520.r) != null) { val v = org.navgurukul.geometry.core.geo.Exact.parse(typed)?.toDouble() ?: 0.0; ok = kotlin.math.abs(v - 1520) <= 90 /* 8 × 200 is an honest way to do it */; stage.answered(Plain("how-much-clay", 0.35, "1520", mapOf(Bug.DOUBLE to "380", Bug.SQUARE to "760", Bug.COUNT to "1140")), if (ok) "1520" else asWritten(typed), ok, stage = 2); if (ok) sounds.good(); onto(Lay.WEIGHED) } }
        Lay.THREE -> { Line(typed, light, after = "phones"); Keys(typed, { typed = it }, light, 4); Go("That many", light, isRight(typed, 27.r) != null) { wrote = readBack(typed); ok = isRight(typed, 27.r) == true; stage.answered(clayAsk(3, true), if (ok) "27" else asWritten(typed), ok, stage = 2); deal.go(1.0, 2700); onto(Lay.DEALT) } }
        else -> Go("Now without a picture", light, !deal.busy) { onto(Lay.WORDS) } } }) { area ->
        val k = if (step == Lay.THREE || step == Lay.DEALT) 3 else 2; val t = tilt.v; val u = mix(min(area.height * 0.94 / 2, (area.width - 44.0 * dp) / 1.56), min((area.height - 80.0 * dp) / (k * 0.92), area.width * 0.90 / (k * 0.90)), t).toFloat()
        val mid = Offset(mix(area.width - 14.0 * dp - u / 2, area.width * 0.5, t).toFloat(), area.height * mix(0.50, 0.55, t).toFloat()); val see = Look3(-26 * t, 90 - 46 * t, mid, u); val pile = Look3(0.0, 90.0, Offset(u * 0.25f + 22 * dp, area.height - u * 0.5f - 8 * dp), u)
        fun cell(i: Int) = see.at((i % 2 - 0.5) * WIDE, 0.5 - i / 2, 0.0)
        val top = see.at(0.0, 0.0, 2 * THICK * 1.0 * thick.v) - Offset(0f, 30 * dp)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = when (step) { Lay.PAPER1, Lay.PAPER2, Lay.PAPER3 -> "The edge of this phone, to draw round"; Lay.THICK, Lay.PULL -> "Phones, 2 along and 2 across, ${soft(thick.v)} thick"; Lay.DEALT -> "Phones in 3 layers"; else -> "A pile of phones, and the edge of a big one with $laid on it" }; shown = Seen(step.name, laid, listOf(pile.at, mid, top)) }.fingerFor(step, { o -> if (step == Lay.LAY && laid < 4 && !fly.busy && kotlin.math.abs(o.x - pile.at.x) < u * 0.34f && kotlin.math.abs(o.y - pile.at.y) < u * 0.56f) { hand = o; from = pile.at - o; true } else if (step == Lay.PULL && thick.v < 2 && !thick.busy && (o - top).getDistance() < 60 * dp) { pulling = true; raw = thick.v; true } else false },
            { at, by -> if (pulling) { raw = (raw - by.y / (90 * dp)).coerceIn(1.0, 2.05); val v = magnet(raw.coerceAtMost(2.0), 0.05); if (v == 2.0 && thick.v < 2) { buzz(); sounds.good() }; thick.set(v) } else if (hand != null) hand = at },
            { at, _ -> val h = hand; if (pulling) { pulling = false; if (thick.v < 2) thick.go(if (thick.v > 1.5) 2.0 else 1.0, 200) } else if (h != null) { hand = null; val o = at + from; if (o.x > mid.x - u * 0.80f && o.y in mid.y - 1.25f * u..mid.y + 1.25f * u) put(o) } })) {
            with(art) { table(dp, light, t == 0.0 && laid == 0 && step !in listOf(Lay.PAPER1, Lay.PAPER2, Lay.PAPER3)); val pen = Color(0xFF5A4632)
                if (step in listOf(Lay.PAPER1, Lay.PAPER2, Lay.PAPER3)) { val m = 16 * dp; val run = PathEffect.dashPathEffect(floatArrayOf(16 * dp, 12 * dp)); drawRoundRect(light.hot, Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(24 * dp), Stroke(4 * dp, pathEffect = run)); val v = min(size.width * 0.30f, size.height * 0.40f); val s = Look3(0.0, 90.0, center, v)
                    if (step == Lay.PAPER1) { pencil(s, 0.0, 0.0, WIDE * 1.06, 1.04, pen, false, 3f); phone(s, 0.0, 0.0, 0.0) } else for (i in 0..1) { val c = Pair((i % 2 - 0.5) * WIDE * 1.04, 0.52 - i / 2 * 1.04); if (step == Lay.PAPER2 || i == 0) pencil(s, c.first, c.second, WIDE, 1.0, pen.copy(alpha = if (i == 0) 1f else 0.45f), i > 0, 3f) }; return@with }
                pencil(see, 0.0, 0.0, WIDE * k + 0.03, k + 0.03, pen, laid < 4 && t < 0.1, 2.6f)
                if (step == Lay.BET || step == Lay.LAY || step == Lay.FULL && t == 0.0) { val left = 3 - (laid + (if (hand != null) 1 else 0)).coerceAtMost(3) + 1; if (laid < 4 || step == Lay.BET) for (i in 0 until left.coerceAtLeast(1)) if (hand == null || i < left) phone(Look3(0.0, 90.0, pile.at + Offset(-3f * i * dp, -4f * i * dp), u), 0.0, 0.0, 0.0) }
                if (step == Lay.THREE || step == Lay.DEALT) { val n = if (step == Lay.THREE) 0.0 else deal.v * 27; for (z in 0..2) for (y in 2 downTo 0) for (x in 2 downTo 0) { val i = z * 9 + (2 - y) * 3 + (2 - x); val a = (n - i).coerceIn(0.0, 1.0); if (a > 0) phone(see, (x - 1) * WIDE, y - 1.0, z * THICK * 1.4 + (1 - a) * 0.4, a.toFloat()) }; if (step == Lay.THREE) phone(see, -WIDE, -1.0, 0.0) }
                else for (z in 0..1) for (i in 0 until laid) { if (z == 1 && thick.v < 1.02) continue; val c = cell(i); val o = if (z == 0 && i == laid - 1 && fly.v < 1) { val a = if (from.x.isNaN()) pile.at else from; a + (c - a) * smooth(fly.v).toFloat() } else null; if (o != null) phone(Look3(0.0, 90.0, o, u), 0.0, 0.0, 0.0) else phone(see, (i % 2 - 0.5) * WIDE, 0.5 - i / 2, z * THICK * 1.4 * (thick.v - 1), 1f) }
                hand?.let { h -> drawRoundRect(Color(0x33000000), h + from + Offset(-u * 0.25f + 6 * dp, -u * 0.5f + 9 * dp), Size(u * 0.5f, u), CornerRadius(0.07f * u)); phone(Look3(0.0, 90.0, h + from, u), 0.0, 0.0, 0.0) }
                if (step == Lay.PULL && thick.v < 2 && !thick.busy) knob(top, Offset(0f, 1f), pulling)
                val line = when (step) { Lay.LAY, Lay.FULL -> if (laid == 0) "" else "$laid"; Lay.THICK -> "2 × 2 = 4"; Lay.PULL -> if (thick.v < 2) "2 × 2 = 4" else "2 × 2 × 2 = 8"; Lay.WEIGH, Lay.WEIGHED -> "2 × 2 × 2 = 8 phones"; Lay.DEALT -> if (deal.busy) "" else "3 × 3 × 3 = 27"; else -> "" }
                if (line.isNotEmpty()) { if (t == 0.0) geo(set, line, Offset(pile.at.x, size.height * 0.24f), display(54.sp, lerp(light.hot, light.ink, 0.1f))) else geo(set, line, Offset(size.width / 2, 20 * dp), display(25.sp, light.ink)) } } }
        if (step == Lay.PULL && thick.v < 2 && !thick.busy) Knob("knob thick", "Pull the top up", top) { thick.go(2.0, 800) { sounds.good() } } } }
