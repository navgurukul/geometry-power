package org.navgurukul.geometry.g25

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.random.Random

// A ring scratched into wet sand, and a stick exactly as long as its spoke. The stick walks round the rim, end over end.

private enum class Walk { BET, STEP, HOME, WHICH, BULGE, BOX, MORE, LAY, FILL }
@Composable
internal fun StepsWay(stage: Stage) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val why = stage.depth >= 4; val a0 = remember { stage.rng.nextDouble() * 360 }
    var phase by remember { mutableStateOf(if (why) Walk.LAY else Walk.BET) }; var bet by remember { mutableIntStateOf(4) }; var touched by remember { mutableStateOf(false) }; var steps by remember { mutableIntStateOf(if (why) 6 else 0) }; val arm = remember { Animatable(0f) }; val laid = remember { mutableStateListOf<Int>() }; var full by remember { mutableIntStateOf(0) }; var n by remember { mutableIntStateOf(6) }; var ask by remember { mutableStateOf(false) }; var chose by remember { mutableStateOf("") }
    val show by rememberRun(phase, stage.still, 1300); val q = remember { Make.scene(Make.TURN, 0.5, "curve", mapOf(Bug.THREE to "same"), stage = 3) }
    if (ask) { val next = remember { Make.of(stage.rng, if (why) Make.SHARE else Make.TURN, stage.world, stage.level()) }
        AskView(stage, next) { stage.done(if (why) Keepsake("Six sticks as long as the radius fit exactly: each makes a triangle with equal sides, and 6 × 60° = 360°.", "C > 6r", "With $n straight steps inside the rim and $n outside, it is between ${nice(Ring.inside(n), 3)} and ${nice(Ring.outside(n), 3)} widths.") else Keepsake("Six radius steps go once round, and the rim bulges past each. So the rim is a bit more than 3 widths.", "3d < C < 4d", "$n straight steps are ${nice(Ring.inside(n), 3)} widths long. The rim itself is π widths.")) }; return }
    // How far the stick has swung: 0 to 60 for the first step (it starts on the centre), 120 for each later one.
    val whole = if (steps == 0) 60f else 120f
    fun land() { steps++; buzz(); sound.note(294f * (1 + steps * 0.09)); scope.launch { arm.snapTo(0f) }; if (steps == 6) phase = Walk.HOME }
    val words = when (phase) { Walk.BET -> "This stick is one 'radius' long. In how many steps does it go 'round'?"
        Walk.STEP -> if (steps == 0) "Swing the loose end round until it meets the 'rim'." else if (steps == 1) "Now the other end. It swings through the inside." else "$steps steps. Go on, till you are 'round'."
        Walk.HOME -> if (bet == 6) "Exactly six, as you said! Six 'radii' are three 'widths'." else "Exactly six! Six 'radii' are three 'widths'."
        Walk.WHICH -> "Look at one step. Which is longer: the 'stick', or the 'rim' beside it?"
        Walk.BULGE -> if (chose == "curve") "Yes: the rim bulges out past every stick. So it is 'more' than 3 widths." else "The rim bulges out. Pulled straight, it is longer: 'more' than 3 widths."
        Walk.BOX -> "Each side of the box is one 'width'. So the rim is 'less' than 4 widths."
        Walk.MORE -> if (n == 6) "Now take shorter steps: twice as many." else if (n < 96) "$n sticks inside, $n outside. The rim lies 'between'." else "Between 3.141 and 3.143 widths. The number is 'π'."
        Walk.LAY -> if (laid.size < 3) "Six sticks fit exactly. 'Why'? Lay the stick on each side of this triangle." else "All three sides are one 'radius' long. So each corner is 60°."
        Walk.FILL -> if (full < 6) "Fill the turn round the 'centre' with such corners." else "6 × 60° = 360°. Not five, not seven: 'exactly' six." }
    Place(words, Grounds.beach, high = 130, pad = { when (phase) {
        Walk.BET -> { Reach { Pick("−", says = "One step fewer") { if (touched) bet = (bet - 1).coerceAtLeast(2); touched = true }; Sum(if (touched) "$bet steps" else "?", 22); Pick("+", says = "One step more") { if (touched) bet = (bet + 1).coerceAtMost(20); touched = true } }; Go("Walk it", touched) { phase = Walk.STEP } }
        Walk.STEP -> Pick("Swing it") { if (!arm.isRunning) scope.launch { if (stage.still) arm.snapTo(whole) else arm.animateTo(whole, tween(520)); land() } }
        Walk.HOME -> Go("Go on", show >= 1f) { phase = Walk.WHICH; stage.asked() }
        Walk.WHICH -> Reach { for ((name, g) in listOf("The stick" to "stick", "The rim" to "curve", "Just the same" to "same")) Pick(name) { chose = g; stage.answered(q, g, guess = 0.33, stage = 3); phase = Walk.BULGE } }
        Walk.BULGE -> { Sum("rim > 3 widths"); Go("Go on", show >= 1f) { phase = Walk.BOX } }; Walk.BOX -> { Sum("3 widths < rim < 4 widths", 17); Go("Go on", show >= 1f) { phase = Walk.MORE } }
        Walk.MORE -> { Sum("${nice(Ring.inside(n), 3)} < rim ÷ width < ${nice(Ring.outside(n), 3)}", 17); if (n < 96) Go("Twice as many") { n *= 2; sound.note(262.0 + n * 3) } else Go("Go on") { ask = true } }
        Walk.LAY -> if (laid.size == 3) Go("Go on") { phase = Walk.FILL }
        Walk.FILL -> if (full == 6) { Sum("360 ÷ 60 = 6"); Go("Go on") { phase = Walk.WHICH; stage.asked() } } else Pick("One more corner") { full++; sound.note(262.0 + 40 * full) } } }) {
        val size = constraints.box(); val c = Offset(size.width / 2, size.height / 2); val near = phase == Walk.WHICH || phase == Walk.BULGE; val r = min(size.width / 2 - 26 * k.d, size.height / 2 - 26 * k.d) * (if (phase == Walk.BOX) 0.80f else if (phase == Walk.MORE) 0.90f else 1f); val path = remember { Path() }
        fun rim(i: Int) = c.toward(a0 + i * 60.0, r)
        val sides = listOf(c to rim(0), rim(0) to rim(1), rim(1) to c); fun lay(i: Int) { if (phase == Walk.LAY && i !in laid) { laid += i; buzz(); sound.note(330.0 + 60 * i) } }
        Canvas(Modifier.fillMaxSize().testTag("sand").semantics { contentDescription = "A ring in the sand. " + when (phase) { Walk.BET -> "A stick lies from its centre to its rim"; Walk.STEP -> "$steps steps are done"; Walk.MORE -> "$n straight steps inside it and $n outside"; Walk.LAY -> "One triangle between the centre and a stick"; Walk.FILL -> "$full corners round its centre"; Walk.BOX -> "A square box fits round it"; else -> "Six sticks go round it, from rim to rim" } }
            .fingerFor(phase to steps, onDown = { phase == Walk.STEP && !arm.isRunning || phase == Walk.LAY || phase == Walk.FILL }, onMove = { at, by -> if (phase == Walk.STEP && !arm.isRunning) { val pivot = rim(steps); fun dir(p: Offset) = kotlin.math.atan2(-(p.y - pivot.y), p.x - pivot.x) * 180 / PI
        val turn = swing(dir(at - by), dir(at)); val to = (arm.value - turn.toFloat()).coerceIn(0f, whole); if (to >= whole - 2f) land() else scope.launch { arm.snapTo(to) } } },
                onUp = { at, tapped -> if (tapped && phase == Walk.LAY) { val i = sides.indices.minBy { (mix(sides[it].first, sides[it].second, 0.5f) - at).getDistance() }; if ((mix(sides[i].first, sides[i].second, 0.5f) - at).getDistance() < 60 * k.d) lay(i) }; if (tapped && phase == Walk.FILL && full < 6 && (at - c).getDistance() < r) { full++; sound.note(262.0 + 40 * full) } })) {
            shore(k); val zoom = if (near) 1f + 1.35f * ease(show) else if (phase == Walk.BOX) 1f + 1.35f * (1 - ease(part(show, 0f, 0.4f))) else 1f
            // Coming closer to one step means that the ring itself grows about the middle of that step.
            val focus = mix(rim(0), rim(1), 0.5f); val cc = focus + (c - focus) * zoom + (c - focus) * ((zoom - 1f) / 1.35f) * 0.9f; val rr = r * zoom; fun on(deg: Double) = cc.toward(deg, rr)
            drawCircle(Color(0xFFE2C088), rr, cc); drawCircle(Color(0xFFB98A4C), rr, cc, style = k.pen(7f)); drawCircle(Color(0xFF93652F), rr, cc, style = k.pen(3f))
            if (phase == Walk.BOX || phase == Walk.MORE && n == 6) { val e = if (phase == Walk.BOX) ease(part(show, 0.35f, 1f)) else 1f; path.rewind(); for (i in 0..3) { val p = cc.toward(a0 + 45 + 90 * i, rr * 1.41421f); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }; path.close(); if (phase == Walk.BOX) { drawPath(path, Hue.across.copy(alpha = e), style = k.pen(4f)); for (i in 0..3) if (e >= 1f) tag(k, "1 width", cc.toward(a0 + 90 * i, rr * 1.02f), Hue.across, 13f) } }
            if (phase == Walk.MORE) { ngon(path, cc, rr, n, a0); drawPath(path, Hue.woodDark, style = k.pen(if (n > 24) 2f else 5f)); ngon(path, cc, (rr / cos(PI / n)).toFloat(), n, a0 + 180.0 / n); drawPath(path, Hue.across, style = k.pen(if (n > 24) 2f else 3.4f)) }
            if (phase == Walk.LAY || phase == Walk.FILL) for (i in 0 until 6) stick(k, on(a0 + 60 * i), on(a0 + 60 * (i + 1)), 6f, old = true)
            if (phase == Walk.LAY) { path.rewind(); path.moveTo(cc.x, cc.y); for (i in 0..1) on(a0 + 60 * i).let { path.lineTo(it.x, it.y) }; path.close(); drawPath(path, Hue.spokeLight.copy(alpha = 0.45f)); for ((i, s) in sides.withIndex()) if (i in laid) { stick(k, s.first, s.second, 11f); tag(k, "1 stick", mix(s.first, s.second, 0.5f), Hue.spoke, 13f) } else drawLine(Hue.spoke, s.first, s.second, 3 * k.d, StrokeCap.Round, k.dash) }
            if (phase == Walk.FILL) for (i in 0 until full) { path.rewind(); path.moveTo(cc.x, cc.y); for (j in 0..1) on(a0 + 60 * (i + j)).let { path.lineTo(it.x, it.y) }; path.close(); drawPath(path, if (i % 2 == 0) Color(0xFFFFC27A) else Color(0xFFFFDCA8)); drawPath(path, Hue.spoke, style = k.pen(2.4f)); tag(k, "60°", cc.toward(a0 + 60 * i + 30, rr * 0.42f), Hue.spoke, 14f) }
            if (phase == Walk.BET) { stick(k, cc, on(a0), 11f); tag(k, "1 stick", mix(cc, on(a0), 0.5f), Hue.spoke) }
            if (phase == Walk.STEP) { for (i in 0 until steps) { drawLine(Color(0xFFB98A4C), on(a0 + 60 * i), on(a0 + 60 * (i + 1)), 6 * k.d, StrokeCap.Round); feet(k, on(a0 + 60 * i)) }
                val pivot = rim(steps); val from = if (steps == 0) a0 + 180 else a0 + 60 * steps - 120; val tip = pivot.toward(from - arm.value, r); stick(k, pivot, tip, 11f); drawCircle(Hue.woodDark, 6 * k.d, pivot); drawCircle(Color.White, 13 * k.d, tip); drawCircle(Hue.go, 10 * k.d, tip); drawCircle(Color.White, 3.4f * k.d, tip) }
            if (phase == Walk.HOME || near) { for (i in 0 until 6) stick(k, on(a0 + 60 * i), on(a0 + 60 * (i + 1)), if (near) 11f else 9f); if (phase == Walk.HOME) { for (i in 0 until 6) { val e = part(show * 6, i.toFloat(), i + 1f); if (e > 0) tag(k, "${i + 1}", mix(on(a0 + 60 * i), on(a0 + 60 * (i + 1)), 0.5f), Hue.spoke) }; if (show >= 1f) for (i in 0..2) drawLine(Hue.across.copy(alpha = 0.55f), on(a0 + 60 * i), on(a0 + 60 * i + 180), 2.4f * k.d) } }
            if (phase == Walk.BULGE) { bow(cc, rr, a0, 60.0 * ease(show), Hue.rim, k.pen(7f)) }
            drawCircle(Color(0xFF6B4522), 4.5f * k.d, cc) }
        if (phase == Walk.LAY) sides.forEachIndexed { i, s -> QuietSpot("Lay the stick on side ${i + 1}", mix(s.first, s.second, 0.5f), enabled = i !in laid) { lay(i) } } } }

private fun ngon(p: Path, c: Offset, r: Float, n: Int, from: Double) { p.rewind(); for (i in 0 until n) { val q = c.toward(from + i * 360.0 / n, r); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; p.close() }
private fun DrawScope.stick(k: Kit25, a: Offset, b: Offset, dp: Float, old: Boolean = false) { drawLine(Color.Black.copy(alpha = 0.18f), a + Offset(0f, 3 * k.d), b + Offset(0f, 3 * k.d), dp * k.d, StrokeCap.Round); drawLine(Hue.woodDark, a, b, dp * k.d, StrokeCap.Round); drawLine(if (old) Hue.wood else Hue.woodLight, a, b, (dp - 3) * k.d, StrokeCap.Round); if (!old) for (t in listOf(0.27f, 0.61f)) drawCircle(Hue.woodDark, dp * 0.16f * k.d, mix(a, b, t)) }
private fun DrawScope.feet(k: Kit25, at: Offset) { drawCircle(Color(0xFF8B5E2C), 5 * k.d, at); drawCircle(Color(0xFF6B4522), 3 * k.d, at) }
private class Shell(val x: Float, val y: Float, val r: Float, val kind: Int)
private val SHELLS = Random(6).let { r -> List(46) { Shell(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextInt(6)) } }
/** Wet sand with small stones, and the edge of a wave. */
private fun DrawScope.shore(k: Kit25) { for (s in SHELLS) { val q = Offset(s.x * size.width, s.y * size.height); if (s.kind == 0) { drawCircle(Color(0xFFFFF6EA), (2.5f + 2 * s.r) * k.d, q); drawCircle(Color(0xFFD9A58A), (1.2f + s.r) * k.d, q) } else drawCircle(Color(0xFFC49B5E).copy(alpha = 0.55f), (0.8f + 1.4f * s.r) * k.d, q) }
    val p = k.path; p.rewind(); val h = 20 * k.d; p.moveTo(0f, size.height); for (i in 0..24) p.lineTo(size.width * i / 24, size.height - h * (0.55f + 0.35f * kotlin.math.sin(i * 0.9f))); p.lineTo(size.width, size.height); p.close(); drawPath(p, Color(0xFF9FD8DC).copy(alpha = 0.75f)); drawPath(p, Color.White.copy(alpha = 0.8f), style = k.pen(2.4f)) }
