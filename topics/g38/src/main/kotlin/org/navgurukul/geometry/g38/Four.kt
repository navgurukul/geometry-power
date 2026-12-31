package org.navgurukul.geometry.g38

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.roundToInt

// "Everywhere four streets away": the shape a learner expects, and the one the streets make.

@Composable internal fun FourStreets(stage: Stage) = if (stage.depth <= 1) Four(stage) else Three(stage)

internal val CLOTH = Color(0xFF1E5AA8); internal val MINE = Color(0xFF7B2F8E)

// ---------------------------------------------------------------- depth 1: draw it, then walk it

@Composable private fun Four(stage: Stage) { val r = 4; val lean = remember { tilted(stage).deg }; fun to(p: P) = P.polar(p.len, p.dir + lean);
    val pal = remember { stage.scene() }; val who = pal.who
    var step by remember { mutableIntStateOf(0) }; val sketch = rememberSketch(); var mine by remember { mutableStateOf(listOf<P>()) }; var round by remember { mutableStateOf(false) }; val trace = remember { Trace(r) }; var tick by remember { mutableIntStateOf(0) }; var flags by remember { mutableStateOf(listOf<P>()) }; var last by remember { mutableStateOf(listOf<P>()) }; var note by remember { mutableStateOf("") }; var walks by remember { mutableIntStateOf(0) }; var grab by remember { mutableStateOf(P.O) }; var said by remember { mutableStateOf<Boolean?>(null) }
    val sound = LocalSounds.current; val buzz = rememberBuzz(); val ring = remember { Town.ring(r) }; val all = rememberRun(if (step >= 2) 1 else null, stage.still, 1700); val set = rememberGeo()
    if (step == 4) { Question(stage, remember { Make.of(stage.rng, listOf(Make.RING, Make.FAR).random(stage.rng), stage.world, stage.level()) }) { stage.done(Keepsake("A circle is every place equally far from one middle. Where 'far' means streets, a circle has corners.", "far = across + up", "16 crossings lie 4 blocks from the well. They make a square on its corner.")) }; return }
    fun walked() { tick++; if (trace.long < r) return; val e = trace.at; last = trace.path; val far = Town.far(P.O, e).roundToInt(); if (far == r) { if (flags.any { it.near(e) }) note = "A flag stands there already. End 'somewhere else'." else { flags = flags + e; note = if (flags.size == 1) "Flag! Now end somewhere else." else ""; sound.pop() } } else note = if (far == 0) "4 blocks walked, and she is back at the well." else "4 blocks walked, but the well is only '$far away'."
        buzz(); trace.path = listOf(P.O); grab = P.O; walks++ }
    Place(Airs.noon, when (step) { 0 -> "Draw the shape of all places '4 blocks' from the well, on foot."; 1 -> note.ifEmpty { if (flags.isEmpty()) "Trace a walk of 4 blocks from the well, along the streets." else "${flags.size} flags. Where 'else' can 4 blocks end?" }
        2 -> if (round) "All '16'. Your round shape cuts through the houses." else "All '16'. They make a square that stands on its corner."
        else -> if (said == null) "A 'circle' is every place equally far from one middle. Is this one?" else if (said == true) "By that rule, 'yes'. Where far means streets, a circle has corners." else "But every flag is '4 blocks' away, and that is the 'whole rule'." }, if (step == 0) "One finger, all the way round." else if (step == 1 && flags.isEmpty() && note.isEmpty()) "$who carries water home on foot." else if (step == 3 && said == null) "Look at the flags and the well." else "", high = 122, boy = !pal.girl, pad = { when (step) {
            0 -> Keys { Cap("I can't picture it") { step = 1 }; Go("Like this", mine.size > 2) { step = 1 } }
            1 -> { Keys { for ((s, n, p) in WAYS) Cap(s, says = n) { if (trace.go(trace.at + p)) walked() } }; Keys { Note(if (tick >= 0) "${trace.long} of 4 blocks" else ""); if (flags.size >= 4) Go("Send everyone") { step = 2; sound.good() } } }
            2 -> Go("Go on", all.value >= 1f) { step = 3 }; else -> if (said == null) Keys { Cap("Yes, a circle") { said = true }; Cap("No, it has corners") { said = false } } else Go("Now you") { step = 4 } } }) {
        Streets("town", "A town of square blocks with a well in the middle. ${flags.size} flags stand.", 5.1, lean, step = step to walks, onDown = { p -> grab = trace.at - p; step == 1 }, onMove = { p, _ -> if (step == 1) { var n = 0; while (n++ < 6 && trace.to(p + grab)) { val w = walks; walked(); if (walks != w) break } } }, spots = { }) { plot -> tick
            if (mine.size > 2 && step >= 1) path(plot, mine, MINE.copy(alpha = if (step == 1) 0.35f else 0.75f), 4.dp, dash = true, closed = true)
            if (step >= 2) { val t = all.value; ring.forEachIndexed { i, e -> val k = part(t, i * 0.03f, i * 0.03f + 0.45f); if (k > 0) { val w = Town.way(P.O, e, i); val go = k * r; var left = go.toDouble(); val part = ArrayList<P>(); part += w[0]; for (j in 1 until w.size) { val l = w[j - 1] far w[j]; if (left >= l) part += w[j] else if (left > 0) part += w[j - 1] + (w[j] - w[j - 1]) * (left / l); left -= l }; if (t < 1f) walk(plot, part, PAINT.copy(alpha = 0.55f), 3f, ::to); if (k < 1f) person(plot.at(to(part.last())), PAINT, 0.7f) else post(plot.at(to(e)), PAINT, 0.8f) } }
                if (t >= 1f) path(plot, listOf(P(r, 0), P(0, r), P(-r, 0), P(0, -r)).map(::to), CLOTH, 4.dp, closed = true) }
            if (step == 1) { if (trace.long == 0 && last.size > 1) walk(plot, last, PAINT.copy(alpha = 0.4f), 4f, ::to); for (f in flags) post(plot.at(to(f)), PAINT, 0.85f); walk(plot, trace.path, PAINT, 5f, ::to) }
            well(plot.at(P.O), 0.95f); if (step == 1) { val o = plot.at(to(trace.at)); drawCircle(PAINT.copy(alpha = 0.22f), 22.dp.toPx(), o); person(o, PAINT, 0.95f) } }
        if (step == 0) { val plot = rememberStreets(5.1, 5.1, P.O); SketchPad({ d -> round = d is Drawn.Round || d is Drawn.Arc; mine = when (d) { is Drawn.Round -> List(36) { d.circle.at(it * 10.0) }; is Drawn.Poly -> d.ps; else -> sketch.strokes.flatten().let { s -> s.filterIndexed { i, _ -> i % maxOf(1, s.size / 60) == 0 } } } }, Modifier.fillMaxSize(), sketch, view = plot.bounds, one = true, color = MINE, says = "The town. Draw round the well", onEmpty = { mine = emptyList(); round = false }) } } }

// ---------------------------------------------------------------- depth 2: say which, find the rule, then two wells

/** Blocks to each side of the well. On a narrow phone a crossing then has 48dp to itself. */ private const val NEAR = 3.75
@Composable private fun Three(stage: Stage) { val r = 3; val lean = remember { tilted(stage).deg }; fun to(p: P) = P.polar(p.len, p.dir + lean);
    var step by remember { mutableIntStateOf(0) }; var picks by remember { mutableStateOf(setOf<P>()) }; var sent by remember { mutableStateOf<Set<P>?>(null) }; var size by remember { mutableIntStateOf(r) }; var fair by remember { mutableStateOf(listOf<P>()) }; var note by remember { mutableStateOf("") }; var bad by remember { mutableStateOf<P?>(null) }
    val sound = LocalSounds.current; val set = rememberGeo(); val ring = remember { Town.ring(r) }; val run = rememberRun(sent, stage.still, 1300); val a = P(-1, -1); val b = P(1, 1)
    if (step == 3) { Question(stage, remember { if (stage.rng.nextInt(3) == 0) Make.stands(Fact.FAIR, Ground.TOWN, true) else Make.of(stage.rng, Make.RING, stage.world, stage.level(), Bug.RING) }) { stage.done(Keepsake("In a street city, far is across plus up. Then a circle has corners, and a fair line can be a whole patch.", "far = across + up", "3 blocks away: 12 crossings. One block more adds 4 crossings.")) }; return }
    val on = sent; val wrong = on?.filter { it !in ring } ?: emptyList(); val missing = if (on == null) 0 else ring.count { it !in on }; val good = on != null && wrong.isEmpty() && missing == 0; val there = run.value >= 1f
    fun tap(p: P) { val c = whole(p); if ((c far p) > 0.5 || c.len < 0.5 && step == 0 || c.len > NEAR) return; if (step == 0) { sent = null; picks = if (c in picks) picks - c else picks + c; sound.pop() } else if (step == 2) { val x = Town.far(c, a).roundToInt(); val y = Town.far(c, b).roundToInt(); if (c.near(a) || c.near(b)) return; if (x == y) { bad = null; if (fair.none { it.near(c) }) { fair = fair + c; sound.pop() }; note = "$x blocks from each." } else { bad = c; note = "'$x' blocks from one well, '$y' from the other." } } }
    val patch = fair.size >= 5 && !InTown.inRow(fair)
    Place(Airs.noon, when (step) { 0 -> if (on == null || !there) "Tap every crossing that is exactly '3 blocks' from the well, by street." else if (good) "All '12'. Each lies 3 blocks away, and no others do." else if (wrong.isNotEmpty()) "Look: ${if (wrong.size == 1) "one of them is" else "some of them are"} not 3 blocks away. Mend it." else "All of those are right. '$missing more' are missing."
        1 -> if (size == r) "12 crossings at 3 blocks. How many at 4, at 5?" else "'${4 * size}' at $size blocks. Each block more adds '4'."
        else -> if (patch) "On paper these make 'one line'. In the town they fill whole 'patches'." else if (note.isNotEmpty()) note else "Two wells now. Tap crossings that are 'equally far' from both." }, when (step) { 0 -> if (on == null) "${picks.size} chalked." else ""; 1 -> if (size == r) "Let the ring grow and see." else "$size blocks: 4 × $size."; else -> if (patch) "Only 'how far' is new here." else "${fair.size} fair ${if (fair.size == 1) "place" else "places"} so far." }, high = 66, pad = { when (step) {
            0 -> if (good && there) Go("Go on") { step = 1 } else Go("Send the walkers", picks.isNotEmpty() && on == null) { sent = picks; if (picks == ring.toSet()) sound.good() else sound.thud() }
            1 -> Keys { Cap("One block more", enabled = size < 6) { size++; sound.pop() }; Go("Go on", size >= 5) { step = 2 } }; else -> if (patch) Go("Now you") { step = 3 } } }) {
        Streets("town", when (step) { 0 -> "A town with a well. ${picks.size} crossings are chalked."; 1 -> "A ring of ${4 * size} crossings, $size blocks from the well"; else -> "A town with two wells. ${fair.size} fair crossings are marked." }, if (step == 1) maxOf(4.6, size + 0.7) else NEAR, lean, step = step, onDown = { true }, onUp = { p, tapped -> if (tapped) tap(p) },
            spots = { plot -> if (step != 1) for (x in -3..3) for (y in -3..3) { val p = P(x, y); if (p.len < NEAR && !(step == 0 && p.len < 0.5) && !(step == 2 && (p.near(a) || p.near(b)))) QuietSpot("Crossing ${name(p)}", plot.at(to(p)), 44.dp) { tap(p) } } }) { plot ->
            if (step == 0) { if (on != null) for ((i, e) in on.withIndex()) { val w = Town.way(P.O, e, i); val good1 = e in ring; walk(plot, w, (if (good1) PAINT else INK).copy(alpha = 0.6f * part(run.value, 0f, 0.6f)), 3f, ::to) }
                for (e in picks) { val ok = on == null || !there || e in ring; val o = plot.at(to(e)); chalk(o, if (ok) PAINT else INK, 1f, ok); if (on != null && there && !ok) plate(set, "${Town.far(P.O, e).roundToInt()}", o + Offset(0f, -20.dp.toPx()), 16f) }; if (good && there) path(plot, listOf(P(r, 0), P(0, r), P(-r, 0), P(0, -r)).map(::to), CLOTH, 4.dp, closed = true); well(plot.at(P.O)) }
            else if (step == 1) { path(plot, listOf(P(size, 0), P(0, size), P(-size, 0), P(0, -size)).map(::to), CLOTH, 4.dp, closed = true); for (e in Town.ring(size)) chalk(plot.at(to(e)), PAINT, 0.9f); well(plot.at(P.O)) }
            else { if (patch) { for (x in -9..9) for (y in -9..9) { val p = P(x, y); if (Town.far(p, a) == Town.far(p, b) && fair.none { it.near(p) }) chalk(plot.at(to(p)), CLOTH.copy(alpha = 0.6f), 0.7f) } }; for (e in fair) chalk(plot.at(to(e)), CLOTH); bad?.let { chalk(plot.at(to(it)), INK, 1f, false) }; well(plot.at(to(a))); well(plot.at(to(b)), water = Color(0xFF38B6A0)) } } } }
