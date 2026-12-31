package org.navgurukul.geometry.g24

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.roundToInt

// Way in 1, "Let the thread decide": bet, then pull; the pole and its thread say who was right.

@Composable
internal fun HangWay(stage: Stage) = when (stage.depth) { 1 -> HangFirst(stage); 2 -> HangName(stage); else -> HangHook(stage) }

private val LEAN = asinD(0.6)

// ------------------------------------------------------------------------------------------------ depth 1: the same little climb, and half as high

@Composable
private fun HangFirst(stage: Stage) { val t = Hue.hill; val sounds = LocalSounds.current; val pole = remember { Pole(LEAN, 5.0) }; var beat by remember { mutableStateOf("CUT") }; var cut by remember { mutableDoubleStateOf(3.0) }; var moved by remember { mutableStateOf(false) }; var lost by remember { mutableStateOf(false) }
    val stamps = remember { mutableStateListOf(5) }; val mist = rememberEase(1.0, stage.still); val go = rememberEase(LEAN, stage.still); var chalk by remember { mutableDoubleStateOf(90.0) }; val long = remember { SameLean(5, 3, 3.0, false, true) }; val each = remember { SameLean(5, 3, 3.0, true, true) }; val half = remember { FindCorner(Trig.SIN, 5, 10, Story.POLE) }
    LaunchedEffect(Unit) { stage.asked() }
    fun pull(v: Double) { val was = pole.loop; pole.loop = v; lost = false; for (m in listOf(10, 15)) if (was < m && v >= m && m !in stamps) stamps += m; if (v >= 14.95) { pole.loop = 15.0; if (15 !in stamps) stamps += 15; beat = "HUNG"; if (cut == 9.0) sounds.good() else sounds.thud() } }
    fun find(v: Double) { pole.lean = v; if (abs(v - 30) < 0.75) { pole.lean = 30.0; beat = "DONE"; sounds.good() } }
    val at = if (beat == "UP" || beat == "SWING") go.v else pole.lean; val shown = remember { Pole(LEAN, 5.0) }; shown.lean = at; shown.loop = pole.loop
    val high = 10 * sinD(chalk); val hit = half.right(chalk)
    Place(t, when (beat) { "CUT" -> "5 m up the pole, the thread is '3 m'. Cut the thread for '15 m' up."; "SHARE" -> "And for 'each metre' of pole: more thread up there, less, or the same?"; "PULL" -> "Now pull the red loop up to '15 m'."
            "HUNG" -> (if (cut == 9.0) "Your 9 m thread just touches." else if (cut > 9) "Your ${len(cut)} m thread leaves '${len(cut - 9)} m' lying." else "Your ${len(cut)} m thread stops '${len(9 - cut)} m' short.") + " Each metre climbs the 'same' 0.6 m."
            "UP" -> "Now the loop is tied at 10 m. Straight up, it is '10 m' high."; "CHALK" -> "How must the pole lean, so that the loop is only '5 m' high?"
            "SWING" -> if (go.busy) "The pole goes to your chalk line ..." else if (hit) "Yes: at '30°' the loop is 5 m high." else "At ${chalk.roundToInt()}° it ${if (high > 5) "still" else "only"} reaches '${len(high)} m'."
            "FIND" -> "Swing the pole until the loop is '5 m' high."; else -> "'30°': half as high, but only a 'third' of the lift." },
        when (beat) { "PULL" -> if (lost) "The red loop slides along the pole." else ""; "CHALK" -> "Swing the chalk line there."; "FIND" -> if (lost) "Take hold of the pole itself." else ""; "DONE" -> "A pole gains most height while it is still low."; else -> "" }, pads = 74, pad = { when (beat) {
            "CUT" -> { ThreadRule(cut, 16.0, "A rule. The thread is ${len(cut)} m") { cut = it; moved = true }; Line { Key("Half a metre less", Icon.LESS, cut > 0.5) { cut -= 0.5; moved = true }; Plate("${len(cut)} m"); Key("Half a metre more", Icon.MORE, cut < 16) { cut += 0.5; moved = true }; Go(t, "Cut it", moved) { stage.answered(long, long.heard(cut), stage = 2); beat = "SHARE"; stage.asked() } } }
            "SHARE" -> Line { for ((w, v) in listOf("More" to 1.8, "Less" to 0.2, "The same" to 0.6)) Tag(w) { stage.answered(each, each.heard(v), guess = 0.33, stage = 2); beat = "PULL" } }
            "PULL" -> LoopKeys(pole, 15.0) { pull(it) }
            "HUNG" -> Go(t, "Next") { beat = "UP"; pole.loop = 10.0; go.set(LEAN); go.go(90.0, 1500) { pole.lean = 90.0 } }
            "UP" -> Go(t, "Half as high?", !go.busy) { mist.set(0.0); mist.go(1.0, 700); beat = "CHALK"; stage.asked() }
            "CHALK" -> Line { Key("Chalk 1° lower", Icon.FALL, chalk > 3) { chalk = chalk.roundToInt() - 1.0 }; Plate("${chalk.roundToInt()}°"); Key("Chalk 1° higher", Icon.RISE, chalk < 90) { chalk = chalk.roundToInt() + 1.0 }; Go(t, "Lean it there", chalk < 89.5) { chalk = chalk.roundToInt().toDouble(); stage.answered(half, half.heard(chalk), half.right(chalk), stage = 3); beat = "SWING"; go.set(90.0); mist.go(0.0, 900); go.go(chalk, 1500) { pole.lean = chalk; if (half.right(chalk)) { pole.lean = 30.0; sounds.good() } else sounds.thud() } } }
            "SWING" -> Go(t, if (hit) "Next" else "Find the lean", !go.busy) { beat = if (hit) "DONE" else "FIND" }
            "FIND" -> LeanKeys(pole) { find(it) }
            else -> Go(t, "Keep this") { stage.done(Keepsake("The lean alone fixes how far you go up for each metre of slope. How long the slope is never matters.", "up / slope = 3/5 = 6/10 = 9/15", "At one lean, 3 ÷ 5, 6 ÷ 10 and 9 ÷ 15 are all 0.6. And 30°, a third of the lift, already gives half the height.")) } } }) { area ->
        val cloudy = beat == "CUT" || beat == "SHARE" || beat == "PULL"
        Hillside(stage, shown, beat, area, "A pole leaning ${at.roundToInt()}° on a hillside. Its loop is ${len(shown.loop)} m up the pole and ${if (beat == "CHALK") "hidden in cloud" else "${len(shown.up)} m above the ground"}", onLoop = if (beat == "PULL") { v -> pull(v) } else null, onLean = when (beat) { "FIND" -> { v -> find(v) }; "CHALK" -> { v -> chalk = v.coerceIn(3.0, 90.0) }; else -> null }, steps = beat != "CHALK" && beat != "UP", hang = beat != "HUNG", what = listOf(cut, chalk), direct = beat == "CHALK", calm = beat == "CHALK", onLost = { lost = true },
            behind = { f, _ -> if (beat == "FIND" || beat == "DONE" || beat == "SWING") { dashed(f.at(0.0, 5.0), Offset(size.width, f.at(0.0, 5.0).y), Hue.up.copy(alpha = 0.8f), 2f) } }) { f, b -> val top = f.at(P.polar(shown.loop, at)); val foot = f.at(shown.along, 0.0)
            if (cloudy) bank(f, at, maxOf(shown.loop + 0.9, 6.2), 15.6)
            if (beat == "HUNG") { val c = cut; val end = thread(top, (minOf(c, 9.0) * f.k).toFloat(), b.swing, stone = c <= 9); if (c > 9) { heap(b.path, foot, c - 9, Hue.up); stone(foot + Offset(dp(15f), dp(2f))) } else if (c < 9) gauge(b.set, Offset(foot.x, end.y), foot, "", Hue.up.copy(alpha = 0.6f)); gauge(b.set, top, foot, "9 m", Hue.up, 30f) }
            else if (beat != "CHALK") { if (shown.up > 0.4 && !(beat == "UP" && at > 80)) label(b.set, "${len(shown.up)} m", Offset(top.x + dp(30f), (top.y + foot.y) / 2), Hue.up, Color.White, 16) else if (beat == "UP") gauge(b.set, f.at(0.0, 10.0), f.o, "10 m", Hue.up, -26f) }
            if (cloudy || beat == "HUNG") { val u = f.at(P.polar(shown.loop, at)); label(b.set, "${len(shown.loop)} m", u + Offset(-dp(20f), -dp(27f)), Hue.slope, Color.White, 16) }
            if (cloudy || beat == "HUNG") slate(b.set, stamps.map { m -> "${len(m * 0.6)} ÷ $m = 0.6" }.let { if (beat == "CUT" || beat == "SHARE") listOf("3 m of thread", "5 m of pole") else it }, Offset(dp(18f), dp(24f)))
            if (beat == "CHALK" || beat == "SWING" && mist.v > 0.01) { fog(f, 3.9, 15.0, mist.v.toFloat()) }
            if (beat == "CHALK") { val e = f.at(P.polar(3.7, chalk)); drawLine(Color(0xFF2B1C00), f.o, e, dp(7f), StrokeCap.Round); drawLine(Color.White, f.o, e, dp(4.4f), StrokeCap.Round); grab(e, Offset(-(e - f.o).y, (e - f.o).x), Hue.red, Color.White, b.pulse); leanMark(f, b, chalk, r = 28f) } else if (beat != "UP" && !cloudy && beat != "HUNG") leanMark(f, b, at)
        } } }

// ------------------------------------------------------------------------------------------------ depth 2: the number belongs to the corner, and has a name

@Composable
private fun HangName(stage: Stage) { val t = Hue.hill; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val pole = remember { Pole(LEAN, 10.0) }; var beat by remember { mutableStateOf("FREE") }; var pulled by remember { mutableDoubleStateOf(0.0) }; val picks = remember { mutableStateListOf<Role>() }; val found = remember { mutableStateListOf(Trig.SIN) }; var note by remember { mutableStateOf("") }
    val job = remember { FindSide(Job(Role.HYP, Role.OPP), 30, 6, Story.POLE) }; var tries by remember { mutableStateOf(0) }; var bet by remember { mutableStateOf("") }; val drop = rememberEase(0.0, stage.still); var lost by remember { mutableStateOf(false) }; var set by remember { mutableStateOf(false) }
    fun name(r: Role) = when (r) { Role.HYP -> "pole"; Role.OPP -> "thread"; Role.ADJ -> "ground" }
    fun pull(v: Double) { pulled += abs(v - pole.loop); pole.loop = v; lost = false; if (beat == "TRY" && pulled >= 3) { beat = "NAMED"; sounds.good() } }
    fun lean(v: Double) { pole.lean = v; lost = false; if (beat == "FREE" && abs(v - 30) < 0.75) { pole.lean = 30.0; beat = if (pulled >= 3) "NAMED" else { pulled = 0.0; "TRY" }; if (beat == "NAMED") sounds.good() else buzz() }; if (beat == "ROLL" && v >= 89.4) { pole.lean = 90.0; beat = "RAN"; sounds.thud() } }
    fun tap(r: Role) { if (picks.size == 2) picks.clear(); if (r in picks) { picks.clear(); return }; picks += r; buzz(); if (picks.size < 2) { note = ""; return }; val (a, c) = picks; val g = Trig.named(a, c); note = when { g == null -> "${name(a)} ÷ ${name(c)} is ${name(c)} ÷ ${name(a)} 'upside down'. That one has the name."; g in found && g == Trig.SIN -> "That is 'sine' again."; else -> { if (g !in found) found += g; sounds.good(); "${name(a)} ÷ ${name(c)} is called '${g.word}'." } }; if (found.size == 3) beat = "ALL" }
    val touch = beat == "SET"; val ok = job.right(pole.loop)
    Place(t, when (beat) { "FREE" -> "Thread ÷ pole is 0.6: make it '0.5'."; "TRY" -> "There: 0.5. Does it change when you pull the 'loop'?"; "NAMED" -> "The 0.5 belongs to the 'corner', and its name is 'sine'."
            "TAP" -> note.ifEmpty { "This corner has two more numbers. Tap 'two lines', the top one first." }; "ALL" -> note; "ROLL" -> "Swing the pole up to the sky. Which number 'runs away'?"; "RAN" -> "Straight up there is 'no ground' to divide by, so 'tan 90°' has no number."
            "BET" -> "For a '6 m' thread, must the loop go past 6 m of pole, or stop before?"; "SET" -> "Set the loop, then let a '6 m' thread down into the mist."
            "DOWN" -> if (drop.busy) "Down goes the thread ..." else if (ok) "It just touches: 12 m of pole for 6 m of thread, ${if (bet == "Past 6 m") "'past' 6 m, as you said." else "so the loop went 'past' 6 m."}" else "At ${len(pole.loop)} m the ground is only '${len(pole.up)} m' down: ${if (pole.up > 6) "the thread hangs ${len(pole.up - 6)} m short." else "${len(6 - pole.up)} m of thread lies in a heap."}".replace("only ", if (pole.up > 6) "" else "only "); else -> "" },
        when (beat) { "FREE" -> if (lost) "Take the red loop, or take the pole." else if (pulled >= 2.5) "The loop changes both lengths, but not the 0.6." else "Slide the loop, or swing the pole."; "NAMED" -> "Each metre of pole climbs half a metre."; "TAP" -> if (note.isEmpty()) "" else "One more is waiting."; "BET" -> "The pole leans 30°."; "SET" -> if (tries > 0) "Each metre of pole gives '0.5 m'." else ""; "DOWN" -> if (ok && !drop.busy) "6 ÷ 0.5 = 12" else ""; else -> "" }, pads = 130, pad = { when (beat) {
            "FREE", "TRY" -> { Plate("${len(pole.up)} ÷ ${len(pole.loop)} = ${share(sinD(pole.lean))}"); Line(8) { Key("Loop down 1 m", Icon.LESS, pole.loop > 1) { pull((kotlin.math.ceil(pole.loop - 1e-6) - 1).coerceAtLeast(1.0)) }; Key("Loop up 1 m", Icon.MORE, pole.loop < 14) { pull((kotlin.math.floor(pole.loop + 1e-6) + 1).coerceAtMost(14.0)) }; if (beat == "FREE") { Key("Let it down 1°", Icon.FALL, pole.lean > 3) { lean(pole.lean.roundToInt() - 1.0) }; Key("Lift it 1°", Icon.RISE, pole.lean < 85) { lean(pole.lean.roundToInt() + 1.0) } } } }
            "NAMED" -> { Three(30.0, listOf(Trig.SIN), Trig.SIN); Go(t, "Are there more?") { pole.loop = 10.0; beat = "TAP" } }
            "TAP" -> { Three(30.0, found); Plate(if (picks.isEmpty()) "? ÷ ?" else if (picks.size == 1) "${name(picks[0])} ÷ ?" else "${name(picks[0])} ÷ ${name(picks[1])}") }
            "ALL" -> { Three(30.0); Go(t, "Next") { beat = "ROLL"; pole.loop = 10.0 } }
            "ROLL" -> { Three(pole.lean, lit = Trig.TAN); LeanKeys(pole, 5.0) { lean(it) } }
            "RAN" -> { Three(90.0, lit = Trig.TAN); Go(t, "Next") { pole.lean = 30.0; pole.loop = 6.0; beat = "BET" } }
            "BET" -> Line { for (w in listOf("Past 6 m", "Before 6 m")) Tag(w) { bet = w; beat = "SET"; stage.asked() } }
            "SET" -> { LoopKeys(pole, 14.0) { pole.loop = it; set = true }; Go(t, "Let it down", set) { if (job.right(pole.loop)) pole.loop = 12.0; if (tries++ == 0) stage.answered(job, job.heard(pole.loop), job.right(pole.loop), stage = 3); beat = "DOWN"; drop.set(0.0); drop.go(1.0, 1100) { if (ok) sounds.good() else sounds.thud() } } }
            else -> if (ok) Go(t, "Keep this", !drop.busy) { stage.done(Keepsake("Three numbers belong to a corner, not to the triangle's size: sine, cosine and tangent.", "sin A = opposite / hypotenuse", "sin 30° = 0.5, on any pole. For a 6 m thread the loop goes 6 ÷ 0.5 = 12 m up the pole.")) } else Go(t, "Move the loop", !drop.busy) { beat = "SET"; set = false } } }) { area ->
        Hillside(stage, pole, beat, area, "A pole leaning ${pole.lean.roundToInt()}°. Its loop is ${len(pole.loop)} m up the pole" + if (touch) ". Mist hides the ground" else ", ${len(pole.up)} m above the ground", most = 14.0, onLoop = if (beat == "FREE" || beat == "TRY" || touch) { v -> if (touch) { pole.loop = v; set = true } else pull(v) } else null, onLean = if (beat == "FREE" || beat == "ROLL") { v -> lean(v) } else null, steps = beat != "TAP" && beat != "ALL" && !touch && beat != "BET" && beat != "DOWN", hang = !touch && beat != "DOWN" && beat != "BET", what = picks.toList(), onLost = { lost = true }, onTapLine = if (beat == "TAP") { r -> tap(r) } else null,
            behind = { f, _ -> if (beat == "TAP" || beat == "ALL") { drawLine(Hue.along, f.o, f.at(pole.along, 0.0), dp(4f), StrokeCap.Round); for (r in picks) lightUp(f, pole, r) } }) { f, b -> val top = f.at(P.polar(pole.loop, pole.lean)); val foot = f.at(pole.along, 0.0)
            if (beat != "DOWN" && !touch && beat != "BET") { if (pole.up > 0.8 && pole.along > 0.8) { label(b.set, if (beat == "TAP" || beat == "ALL") "thread" else "${len(pole.up)} m", Offset(top.x + dp(if (beat == "TAP" || beat == "ALL") 36f else 30f), (top.y + foot.y) / 2), Hue.up, Color.White) }; val u = f.at(P.polar(pole.loop, pole.lean)); if (beat == "TAP" || beat == "ALL") { label(b.set, "pole", (f.o + top) / 2f + Offset(-dp(16f), -dp(24f)), Hue.slope, Color.White); label(b.set, "ground", (f.o + foot) / 2f + Offset(dp(10f), dp(19f)), Hue.along, Color.White) } else label(b.set, "${len(pole.loop)} m", u + Offset(-dp(22f), -dp(28f)), Hue.slope, Color.White) }
            if (beat != "BET" && !touch) leanMark(f, b, pole.lean, r = 34f)
            if (touch || beat == "BET") { for (i in 0..7) { val o = f.at(4.4 + i * 1.75, 0.7 + 0.35 * (i % 2)); puff(o + Offset(0f, dp(8f)), dp(39f), 1f, true); puff(o, dp(36f), 1f) }; leanMark(f, b, 30.0, r = 34f); label(b.set, "${len(pole.loop)} m", top + Offset(-dp(22f), -dp(28f)), Hue.slope, Color.White) }
            if (beat == "DOWN") { val want = minOf(6.0, pole.up) * drop.v; val e = thread(top, (want * f.k).toFloat(), b.swing, stone = pole.up >= 6 - 1e-6); if (pole.up < 6 - 1e-6 && drop.v > 0.98) { heap(b.path, foot, 6 - pole.up, Hue.up); stone(foot + Offset(dp(14f), dp(2f))) }; if (pole.up > 6 + 1e-6 && drop.v > 0.98) gauge(b.set, Offset(foot.x + dp(14f), e.y), foot + Offset(dp(14f), 0f), "", Hue.night); label(b.set, "${len(pole.loop)} m", top + Offset(-dp(22f), -dp(28f)), Hue.slope, Color.White); if (drop.v > 0.98) { label(b.set, "${len(minOf(6.0, pole.up))} m", Offset(top.x + dp(32f), top.y + (minOf(6.0, pole.up) * f.k * 0.35).toFloat()), Hue.up, Color.White); if (pole.up < 6 - 1e-6) label(b.set, "${len(6 - pole.up)} m", foot + Offset(dp(52f), -dp(12f)), Hue.up, Color.White, 14) else if (pole.up > 6 + 1e-6) label(b.set, "${len(pole.up - 6)} m", Offset(foot.x + dp(44f), (e.y + foot.y) / 2), size = 14) } }
        } } }

// ------------------------------------------------------------------------------------------------ depth 3: from two lengths back to the corner

@Composable
private fun HangHook(stage: Stage) { val t = Hue.hill; val sounds = LocalSounds.current; val pole = remember { Pole(20.0, 14.0) }; var beat by remember { mutableStateOf("AIM") }; var moved by remember { mutableStateOf(false) }; val mist = rememberEase(1.0, stage.still); val true53 = atanD(8.0 / 6); val q = remember { FindCorner(Trig.TAN, 8, 6, Story.POLE) }; val long = remember { FindSide(Job(Role.HYP, Role.OPP), 53, 8, Story.POLE) }
    var text by remember { mutableStateOf("") }; var said by remember { mutableDoubleStateOf(0.0) }; var first by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(Unit) { stage.asked() }
    fun lean(v: Double) { pole.lean = v; moved = true; if (beat == "FIX" && abs(v - true53) < 0.9) { pole.lean = true53; beat = "TOLD"; sounds.good() }; if (beat == "AWAY" && v >= 89.4) { pole.lean = 90.0; beat = "RAN"; sounds.thud() } }
    val high = 6 * tanD(pole.lean); val ends = said * sinD(53.0)
    Place(t, when (beat) { "AIM" -> "A hook hangs '8 m' above this stone, hidden in cloud. 'Point' the pole at it."; "SEEN" -> if (mist.busy) "The cloud lifts ..." else if (abs(first - true53) <= 2) "It points straight at the 'hook'." else if (first > 80) "It points far above the hook." else "Above the stone, your pole points '${len(high)} m' up. The hook is at 8 m."
            "FIX" -> "Swing the pole until it points at the 'hook'."; "TOLD" -> "8 ÷ 6 = '1.33', and only 53° has that tan. Going 'back' is written tan⁻¹."; "LONG" -> "How long must the pole be to 'reach' the hook?"
            "REACH" -> if (long.right(said)) "Yes: the end of a '10 m' pole is right at the hook." else "A ${len(said)} m pole ends '${len(ends)} m' up, but the hook is at 8 m."; "AWAY" -> "Now swing the pole up to the sky, and watch 'tan'."; else -> "Straight up there is no ground to divide by: tan 90° has 'no number'." },
        when (beat) { "TOLD" -> "tan⁻¹ 1.33 = 53°"; "REACH" -> if (long.right(said)) "8 ÷ sin 53° = 10, and 6 ÷ cos 53° = 10 too." else "8 ÷ sin 53° = 10"; "AWAY" -> if (pole.lean > 80) "It is 5.7 at 80°, and 57 at 89°." else ""; else -> "" }, pads = 130, pad = { when (beat) {
            "AIM" -> { Three(pole.lean); Line { Key("Let it down 1°", Icon.FALL, pole.lean > 3) { lean(pole.lean.roundToInt() - 1.0) }; Key("Lift it 1°", Icon.RISE, pole.lean < 88) { lean(pole.lean.roundToInt() + 1.0) }; Go(t, "Lift the cloud", moved) { first = pole.lean; stage.answered(q, q.heard(first), q.right(first), stage = 3); if (abs(first - true53) <= 2) pole.lean = true53; beat = "SEEN"; mist.go(0.0, 1200) { if (abs(first - true53) <= 2) sounds.good() else sounds.thud() } } } }
            "SEEN" -> Go(t, "Next", !mist.busy) { beat = if (abs(first - true53) <= 2) "TOLD" else "FIX" }
            "FIX" -> { Three(pole.lean, lit = Trig.TAN); LeanKeys(pole, 5.0, 88.0) { lean(it) } }
            "TOLD" -> { Three(pole.lean, lit = Trig.TAN); Go(t, "Next") { beat = "LONG"; stage.asked() } }
            "LONG" -> SumKeys(t, text, "m", listOf(53), onText = { text = it }) { said = it; stage.answered(long, long.heard(it), long.right(it), stage = 3); if (long.right(it)) sounds.good() else sounds.thud(); beat = "REACH" }
            "REACH" -> Go(t, "Next") { beat = "AWAY"; pole.loop = 10.0 }
            "AWAY" -> { Three(pole.lean, lit = Trig.TAN); LeanKeys(pole, 5.0) { lean(it) } }
            else -> { Three(90.0, lit = Trig.TAN); Go(t, "Keep this") { stage.done(Keepsake("Two sides give one of the three numbers, and that number leads back to the corner.", "A = tan^(-1) (up / along)", "8 m up and 6 m along: 8 ÷ 6 = 1.33, and tan 53° = 1.33. The way there is 8 ÷ sin 53° = 10 m long.")) } } } }) { area ->
        val shown = remember { Pole(20.0, 14.0) }; shown.lean = pole.lean; shown.loop = if (beat == "REACH") (if (long.right(said)) 10.0 else said.coerceIn(0.3, 15.0)) else if (beat == "TOLD" || beat == "LONG") 10.0 else pole.loop; val free = beat == "AIM" || beat == "FIX" || beat == "AWAY"
        Hillside(stage, shown, beat, area, "A pole leaning ${pole.lean.roundToInt()}°. A stone lies 6 m along" + if (beat == "AIM") "; cloud hides the hook above it" else "; a hook hangs 8 m above it", onLean = if (free) { v -> lean(v) } else null, steps = false, hang = beat == "AWAY" || beat == "RAN", bare = beat != "REACH" && beat != "AWAY" && beat != "RAN", what = first, calm = beat == "AIM", cane = if (beat == "REACH") (if (long.right(said)) 10.0 else said.coerceIn(0.3, 15.0)) else POLE, behind = { f, _ -> if (beat != "AWAY" && beat != "RAN") { val s = f.at(6.0, 0.0); val h = f.at(6.0, 8.0); drawLine(Hue.along, f.o, s, dp(4f), StrokeCap.Round); if (beat != "AIM") { dashed(h, s, Hue.up, 2.4f) } } }) { f, b ->
            if (beat != "AWAY" && beat != "RAN") { val s = f.at(6.0, 0.0); val h = f.at(6.0, 8.0); if (beat == "AIM" || mist.v > 0.01) { fog(f, 3.9, 15.0, mist.v.toFloat()); drawLine(Hue.along, f.o, s, dp(4f), StrokeCap.Round) }; stone(s + Offset(0f, dp(3f))); label(b.set, "6 m", (f.o + s) / 2f + Offset(dp(8f), dp(if (pole.lean < 29.5) 43f else 19f)), Hue.along, Color.White)
                if (beat != "AIM") { drawLine(Hue.night, h - Offset(0f, dp(30f)), h - Offset(0f, dp(8f)), dp(2.4f)); drawArc(Hue.night, 180f, -250f, false, h - Offset(dp(7f), dp(8f)), androidx.compose.ui.geometry.Size(dp(14f), dp(14f)), style = androidx.compose.ui.graphics.drawscope.Stroke(dp(3f), cap = StrokeCap.Round)); label(b.set, "8 m", (s + h) / 2f + Offset(dp(26f), 0f), Hue.up, Color.White); if ((beat == "SEEN" || beat == "FIX") && high < 14 && abs(high - 8) > 0.25) { val m = f.at(6.0, high); drawCircle(Hue.red, dp(6f), m); drawCircle(Color.White, dp(2.4f), m) } } }
            if (beat == "REACH") { val e = f.at(P.polar(shown.loop, pole.lean)); if (said > 15 && !long.right(said)) dashed(e, f.at(P.polar(17.0, pole.lean)), Hue.caneDark, 4f); label(b.set, "${len(said)} m" + if (said > 15) ": far past it" else "", e + Offset(-dp(34f), -dp(if (said > 15) 4f else 22f)), Hue.slope, Color.White) }; if (beat == "AWAY") { val g = f.at(shown.along, 0.0); label(b.set, "${len(shown.along)} m", (f.o + g) / 2f + Offset(dp(6f), dp(19f)), Hue.along, Color.White) }
            leanMark(f, b, pole.lean, r = 34f) } } }
