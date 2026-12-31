package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import org.navgurukul.geometry.kit.LocalStill

// ---------------------------------------------------------------- the picture on the table

/** One piece of a plate in the soil. A thread is pushed over its rim, its knot draws a line home, a second does the same, and the rest of the plate shines through. */
@Composable
internal fun KnotPoster(modifier: Modifier) { val k = rememberKit(); val still = LocalStill.current; val awake = rememberAwake(); val t by rememberFrames(!still, awake); val soil = remember { Brush.verticalGradient(listOf(Color(0xFF55392A), Color(0xFF38251A))) }; val s = remember { Sherd(38.0, 130.0, 4, 0.52) }
    Canvas(modifier) { val d = k.d; val r = min(size.width, size.height) * 0.40f; val v = V(Offset(size.width * 0.54f, size.height * 0.54f), r); val now = if (still || awake.asleep) 6.2f else t % 9f; drawRect(soil); val rng = GRIT27; for (g in rng) drawCircle(if (g.z > 0.5f) Color(0x55A07A58) else Color(0x66170D08), (0.8f + 1.8f * g.z) * d, Offset(g.x * size.width, g.y * size.height))
        val show = part(now, 5f, 6f) * (1 - part(now, 8.3f, 9f)); if (show > 0) { drawCircle(Hue.body.copy(alpha = 0.16f * show), r, v.o); drawCircle(Hue.rimLight.copy(alpha = 0.9f * show), r, v.o, style = k.dashed(2f)) }
        sherd(k, v, s); for ((i, g) in listOf(103.0, 62.0).withIndex()) { val a = part(now, 0.4f + 2.1f * i, 2.1f + 2.1f * i); val lo = if (i == 0) 0.52 else 0.89; val hi = 0.985; val go = lo + (hi - lo) * easy(a); val u = P.polar(1.0, g); val h = Rim.reach(1.0, go); val fade = 1 - part(now, 8.3f, 9f); if (a > 0f) { chalk(k, v.at(u * hi).let { mix(v.at(u * lo), it, easy(a)) }, v.at(u * (lo - (lo + 0.18) * easy(part(now, 1.4f + 2.1f * i, 2.6f + 2.1f * i)))), 2.2f, Hue.chalk.copy(alpha = fade)) }
            if (i == 0 || now > 2.2f) { thread(k, v.at(P.polar(1.0, g + h)), v.at(P.polar(1.0, g - h)), wide = 2.6f); drawCircle(Hue.thread, 5.5f * d, v.at(u * go)); drawCircle(Hue.chalk, 2f * d, v.at(u * go)) } }
        if (show > 0) home(k, v.o, 5f, Hue.gold.copy(alpha = show)) } }
private class Bit27(val x: Float, val y: Float, val z: Float)
private val GRIT27 = kotlin.random.Random(4).let { r -> List(60) { Bit27(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }

// ---------------------------------------------------------------- proof

private enum class Test { POND, NEARER, LAMPS, RIPPLES, LINE, BOX, END }

/** Something quite different: a dog, a pond, ripples, a box. Nothing helps here, and nothing is explained. */
@Composable
internal fun Proving(stage: Stage) { val k = rememberKit(); val names = org.navgurukul.geometry.kit.geo.rememberNames(); val awake = rememberAwake(); val deep = stage.depth >= 3; val roots = stage.knows("g22")
    // The numbers change from learner to learner; a whole answer always comes out.
    val path = remember { stage.rng.nextInt(2, 6) }; val water = remember { 2 * stage.rng.nextInt(4, 8) }; val tilt = remember { stage.rng.nextDouble(-28.0, 28.0) }; val two = remember { listOf(Triple(12, 5, 9), Triple(8, 6, 15), Triple(12, 9, 16), Triple(15, 8, 20)).random(stage.rng) }; val box = remember { listOf(Triple(12, 8, 25), Triple(12, 6, 28), Triple(10, 5, 23), Triple(12, 8, 27)).random(stage.rng) }
    var step by remember { mutableStateOf(if (deep) Test.RIPPLES else Test.POND) }; var typed by remember { mutableStateOf("") }; val t by rememberFrames(!stage.still, awake); val walk by rememberRun(step, stage.still, 2600)
    val ground = remember(step) { when (step) { Test.POND, Test.NEARER -> Brush.verticalGradient(listOf(Color(0xFFBFD98A), Color(0xFF93B964))); Test.RIPPLES, Test.LINE -> Brush.verticalGradient(listOf(Color(0xFF0E5E7A), Color(0xFF0A3E58))); Test.LAMPS -> Brush.verticalGradient(listOf(Color(0xFF241C4A), Color(0xFF120E2B))); else -> Brush.verticalGradient(listOf(Color(0xFFF3E3CB), Color(0xFFE2C9A4))) } }
    fun next(s: Test) { typed = ""; step = s; stage.asked() }
    val r1 = kotlin.math.hypot(two.first.toDouble(), two.second.toDouble()); val r2 = kotlin.math.hypot(two.first.toDouble(), two.third.toDouble())
    val whole = box.first * box.first / box.second + box.second
    val words = when (step) { Test.POND -> "A dog runs straight across a pond and the even path round it. PQ is '$path m', QR '$water m': how long is 'RS'?"; Test.NEARER -> "Next time the dog runs 'nearer the middle' of the pond. Will RS still be as long as PQ?"; Test.LAMPS -> "Three lamps will stand in one straight row. Can a single 'round' path pass exactly by 'all three'?"
        Test.RIPPLES -> "Two rings cross at P and Q, '${2 * two.first} cm' apart. How far from P does the line through their 'centres' cross PQ?"; Test.LINE -> "PQ is '${2 * two.first} cm', and P is '${nice(r1)} cm' and '${nice(r2)} cm' from the centres. How 'far apart' are the centres?"; Test.BOX -> "A rim rises '${box.second} cm' over the middle of a '${2 * box.first} cm' stick. Would the 'whole' plate lie flat in a box '${box.third} cm' wide?"; Test.END -> "That was new ground, with nothing to help you. You went 'all the way' across." }
    val bit = remember { val half = Math.toDegrees(kotlin.math.asin(box.first / (whole / 2.0))).let { if (box.second > box.first) 180 - it else it }; Sherd(90 - half - 3, 2 * half + 6, 6, ((whole / 2.0 - box.second) / (whole / 2.0) * 0.80).coerceAtLeast(0.30)) }
    val light = step == Test.RIPPLES || step == Test.LINE || step == Test.LAMPS
    fun lamps(s: String) { stage.answered(Make.scene(Make.MANY, 0.45, "no", mapOf(Bug.THREE to "yes"), 3), s, guess = 0.5, stage = 3); next(Test.END) }
    fun fits(s: String) { stage.answered(Make.scene(Make.GAP, 0.70, if (whole > box.third) "no" else "yes", if (whole > box.third && 2 * box.first <= box.third) mapOf(Bug.ACROSS to "yes") else emptyMap(), 3), s, guess = 0.5, stage = 3); next(Test.END) }
    Place(words, { Plain(ground) }, light = light, lines = 3, high = 186, pad = { when (step) {
        Test.POND -> Keys(typed, { typed = it }, "m") { stage.answered(Make.scene(Make.HALVES, 0.45, "$path"), nice(it), stage = 2); next(Test.NEARER) }
        Test.NEARER -> Reach { for (s in listOf("Still equal", "RS is longer", "RS is shorter")) Pick(s) { stage.answered(Make.scene(Make.HALVES, 0.45, "Still equal"), s, guess = 0.33, stage = 2); next(Test.LAMPS) } }
        Test.LAMPS -> Reach { Pick("Yes, one can") { lamps("yes") }; Pick("No, none can") { lamps("no") } }
        Test.RIPPLES -> Keys(typed, { typed = it }) { stage.answered(Make.scene(Make.HALVES, 0.50, "${two.first}", stage = 3), nice(it), stage = 3); next(if (roots) Test.LINE else Test.LAMPS) }
        Test.LINE -> Keys(typed, { typed = it }) { val truth = two.second + two.third; stage.answered(Make.scene(Make.FULL, 0.75, "$truth", stage = 3), if (abs(it - truth) <= 0.5) "$truth" else nice(it), stage = 3); next(Test.BOX) }
        Test.BOX -> Reach { Pick("Yes, it fits") { fits("yes") }; Pick("No, too wide") { fits("no") } }
        Test.END -> Go("Go on") { stage.done(if (deep) Keepsake("The line that joins the centres of two crossing circles cuts their shared chord in half, square-on.", if (roots) "r² = d² + (c ÷ 2)²" else "", "Two rings on water, crossing ${2 * two.first} cm apart.") else Keepsake("One square-on line from the centre halves every chord on it: across the pond, and across the pond with its path.", "PQ = RS", "A dog ran straight across: $path m of path before the water, $path m after.")) } } }) {
        val size = constraints.box(); val d = k.d
        Canvas(Modifier.fillMaxSize().testTag("proof").wakes(awake).semantics { contentDescription = when (step) { Test.POND, Test.NEARER -> "A round pond with a path round it and a straight run across"; Test.RIPPLES, Test.LINE -> "Two rings that cross at P and Q, and a dashed line through their centres"; else -> "A picture for the question" } }) { val c = Offset(size.width / 2, size.height / 2); when (step) {
            Test.POND, Test.NEARER -> { val u = min(size.width - 30 * d, size.height - 20 * d); val half = water / 2.0; val inner = half / 0.80; val out = Rim.out(inner, water.toDouble()); val outer = kotlin.math.hypot(out, half + path); val v = V(c, (u / 2 / outer).toFloat()); drawCircle(Color(0x33203000), v.px(outer) + 3 * d, c + Offset(0f, 4 * d)); drawCircle(Color(0xFFE9D3A2), v.px(outer), c); for (i in 0 until 46) drawCircle(Color(0x55A98650), 1.6f * d, c.toward(i * 137.5, v.px(inner + (outer - inner) * (0.15 + 0.7 * ((i * 0.37) % 1))))); drawCircle(Color(0xFF3F97C4), v.px(inner), c); drawCircle(Color(0xFFBFE4F2), v.px(inner), c, style = k.flat(3f)); for (i in 1..3) drawCircle(Color.White.copy(alpha = 0.16f), v.px(inner) * ((i / 3.4f + t * 0.03f) % 1f), c, style = k.flat(2f))
                val y = if (step == Test.POND) out else out * 0.35; val n = P.polar(1.0, 90 + tilt); val l = n.left; val a = Rim.thread(outer, y) / 2; val b = Rim.thread(inner, y) / 2; val ps = listOf(n * y + l * a, n * y + l * b, n * y - l * b, n * y - l * a); drawLine(Hue.ink, v.at(ps[0]), v.at(ps[3]), 3 * d, StrokeCap.Round); dog(k, mix(v.at(ps[0]), v.at(ps[3]), 0.5f * walk), walk * 2.6f, tilt) // it stops halfway, where it hides no letter
                for ((i, p) in ps.withIndex()) { drawCircle(Hue.chalk, 5 * d, v.at(p)); drawCircle(Hue.ink, 5 * d, v.at(p), style = k.flat(2f)); tag(k, "PQRS"[i].toString(), v.at(p).toward(90 + tilt, 19 * d), size = 15f) }
                if (step == Test.POND) { tag(k, "$path m", mix(v.at(ps[0]), v.at(ps[1]), 0.5f).toward(270 + tilt, 17 * d), size = 13f); tag(k, "$water m", mix(v.at(ps[1]), v.at(ps[2]), 0.5f).toward(270 + tilt, 17 * d), size = 13f); tag(k, "?", mix(v.at(ps[2]), v.at(ps[3]), 0.5f).toward(270 + tilt, 17 * d), size = 15f) } }
            Test.RIPPLES, Test.LINE -> { val wide = r1 + r2 + two.second + two.third; val tall = 2 * max(r1, r2); val up = size.height > size.width; val u = if (up) min((size.height - 16 * d) / wide.toFloat(), (size.width - 16 * d) / tall.toFloat()) else min((size.width - 16 * d) / wide.toFloat(), (size.height - 16 * d) / tall.toFloat()); val along = P.polar(1.0, (if (up) 90.0 else 0.0) + tilt * 0.3); val shift = ((r2 + two.third) - (r1 + two.second)) / 2; val v = V(c, u); val x = along * -shift; val o1 = x - along * two.second.toDouble(); val o2 = x + along * two.third.toDouble(); val p = x + along.left * two.first.toDouble(); val q = x - along.left * two.first.toDouble()
                for ((o, r) in listOf(o1 to r1, o2 to r2)) { drawCircle(Color.White.copy(alpha = 0.06f), v.px(r), v.at(o)); for (i in 1..3) drawCircle(Color.White.copy(alpha = 0.10f), v.px(r) * ((i / 3.2f + t * 0.04f) % 1f), v.at(o), style = k.flat(2f)); drawCircle(Color(0xFFE8F8FF), v.px(r), v.at(o), style = k.flat(2.8f)); drawCircle(Hue.gold, 5 * d, v.at(o)) }; drawLine(Hue.threadLight, v.at(p), v.at(q), 3.6f * d, StrokeCap.Round); drawLine(Hue.gold, v.at(o1), v.at(o2), 2.4f * d, StrokeCap.Round, k.dash); if (step == Test.LINE) { drawLine(Color.White, v.at(p), v.at(o1), 2 * d); drawLine(Color.White, v.at(p), v.at(o2), 2 * d); tag(k, "${nice(r1)} cm", mix(v.at(p), v.at(o1), 0.55f), size = 13f); tag(k, "${nice(r2)} cm", mix(v.at(p), v.at(o2), 0.55f), size = 13f) }; for ((n, e) in listOf("P" to p, "Q" to q)) { drawCircle(Hue.chalk, 5 * d, v.at(e)); tag(k, n, v.at(e) + Offset.Zero.toward((e - x).dir, 19 * d), size = 15f) } }
            Test.LAMPS -> for (i in 0..5) { drawCircle(Color(0xFFFFE9A0).copy(alpha = 0.05f + 0.03f * sin(t * 2 + i)), (30f + 22 * i) * d, c); if (i == 0) lamp(k, c, t) }
            Test.BOX -> { val u = min((size.width - 40 * d) / box.third, (size.height - 104 * d) / (box.third + box.second + 1f)); val s = Size(box.third * u, box.third * u); val low = box.second * u; val a = Offset(c.x - s.width / 2, (size.height - s.height - low - 84 * d) / 2 + low + 52 * d); drawRoundRect(Color(0x33000000), a + Offset(0f, 6 * d), s, CornerRadius(6 * d)); drawRoundRect(Color(0xFFC79358), a, s, CornerRadius(6 * d)); drawRoundRect(Color(0xFFE5BC86), a + Offset(5 * d, 5 * d), Size(s.width - 10 * d, s.height - 10 * d), CornerRadius(4 * d)); drawLine(Hue.ink, a + Offset(0f, s.height + 12 * d), a + Offset(s.width, s.height + 12 * d), 2 * d); tag(k, "${box.third} cm", a + Offset(s.width / 2, s.height + 12 * d), size = 14f)
                // The piece lies above the box, at the same scale: only the stick and the gap are told.
                val m = Offset(c.x, a.y - 34 * d); val v = V(m + Offset(0f, ((whole / 2.0 - box.second) * u).toFloat()), (whole / 2.0 * u).toFloat()); sherd(k, v, bit, plain = true); val e = Offset(box.first * u, 0f); rod(k, m - e, m + e); drawLine(Hue.thread, m, m - Offset(0f, low), 2.4f * d); tag(k, "${box.second} cm", m - Offset(-30 * d, low / 2), Hue.thread, 14f); tag(k, "${2 * box.first} cm", m + Offset(0f, 18 * d), Hue.thread, 14f) }
            Test.END -> { val r = min(size.width, size.height) * 0.36f; for (i in 0..4) bow(c, r * (0.36f + 0.16f * i), 90.0 + i * 40, 360.0 * part(walk, i * 0.1f, 0.5f + i * 0.1f), listOf(Hue.goldDark, Hue.thread, Hue.rim, Hue.glaze, Hue.plum)[i], k.pen(4f)); home(k, c) } } } } }
/** A small running dog, seen from the side. */
private fun DrawScope.dog(k: Kit27, at: Offset, t: Float, tilt: Double) { val d = k.d; val c = Color(0xFF7A4A22); val y = at.y - 13 * d; val g = sin(t * 14) * 5 * d; for ((x, s) in listOf(-8f to 1f, -5f to -1f, 7f to -1f, 10f to 1f)) drawLine(c, Offset(at.x + x * d, y + 3 * d), Offset(at.x + x * d + g * s, at.y - d), 3 * d, StrokeCap.Round); drawLine(c, Offset(at.x - 8 * d, y), Offset(at.x + 9 * d, y - d), 10 * d, StrokeCap.Round); drawCircle(c, 6.4f * d, Offset(at.x + 15 * d, y - 7 * d)); drawLine(c, Offset(at.x + 17 * d, y - 5 * d), Offset(at.x + 23 * d, y - 4 * d), 5 * d, StrokeCap.Round); drawLine(Color(0xFF52300F), Offset(at.x + 12 * d, y - 11 * d), Offset(at.x + 10 * d, y - 4 * d), 4 * d, StrokeCap.Round); drawLine(c, Offset(at.x - 11 * d, y - 3 * d), Offset(at.x - 18 * d, y - 11 * d + g * 0.3f), 3 * d, StrokeCap.Round); drawCircle(Color.Black, 1.2f * d, Offset(at.x + 17 * d, y - 8 * d)) }
private fun DrawScope.lamp(k: Kit27, c: Offset, t: Float) { val d = k.d; val p = k.path; p.rewind(); p.moveTo(c.x - 26 * d, c.y + 6 * d); p.quadraticTo(c.x, c.y + 40 * d, c.x + 26 * d, c.y + 6 * d); p.close(); drawPath(p, Hue.clay); val f = k.other; f.rewind(); f.moveTo(c.x, c.y + 8 * d); f.quadraticTo(c.x - 11 * d, c.y - 8 * d, c.x + 1.5f * d * sin(t * 5), c.y - 30 * d); f.quadraticTo(c.x + 11 * d, c.y - 8 * d, c.x, c.y + 8 * d); drawPath(f, Color(0xFFFFC23D)) }
