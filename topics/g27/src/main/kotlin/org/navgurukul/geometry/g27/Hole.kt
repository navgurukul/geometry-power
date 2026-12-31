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

// Way 3. Eighteen nails round a red lacquer board. A thread pulled between two of them is laid again from every nail, and a round hole opens that nobody drew.

private enum class Weave { BEAD, FREE, SMALL, BIG, RING, NUMBER, ALL }
private val YARN = listOf(Color(0xFFFFF1D0), Color(0xFF7FE0D2), Color(0xFFFFC857), Color(0xFFFFA9C6))

@Composable
internal fun HoleWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { if (stage.depth <= 1) Make.of(stage.rng, Make.NEARER, stage.world, stage.level()) else Make.of(stage.rng, Make.SAME, stage.world, 0.25, Bug.PARALLEL) }
        AskView(stage, q) { stage.done(Keepsake("Threads of one length are all equally far from the centre, so they leave a round hole. A longer thread lies nearer the centre.", if (stage.depth <= 1) "" else "equal chords ↔ equally far", "18 nails on a 28 cm ring: threads of 14 cm leave a hole 24.2 cm wide, threads of 24.2 cm one 14 cm wide.")) } }
    else Board27(stage) { ask = true } }

@Composable
private fun Board27(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val deep = stage.depth >= 2; val wood = remember { Brush.verticalGradient(listOf(Color(0xFF8E1F22), Color(0xFF6D1218), Color(0xFF4E0B12))) }
    val tilt = remember { stage.rng.nextDouble(0.0, 20.0) }; var step by remember { mutableStateOf(if (deep) Weave.BEAD else Weave.FREE) }
    var skip by remember { mutableIntStateOf(if (deep) 5 else 0) }; var laid by remember { mutableIntStateOf(0) }; var from by remember { mutableIntStateOf(-1) }; var tip by remember { mutableStateOf<Offset?>(null) }; var start by remember { mutableIntStateOf(4) }
    var before by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; var most by remember { mutableIntStateOf(0) }; var bead by remember { mutableDoubleStateOf(0.13) }; var near by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; var shown by remember { mutableStateOf(false) }; var ring by remember { mutableDoubleStateOf(Nails.hole(3)) }; var hue by remember { mutableIntStateOf(0) }
    val run by rememberRun(if (laid > 0) laid else null, stage.still, 1500); val t by rememberFrames(!stage.still, awake)
    // The lamp that is to fit: first one that needs a longer thread than the learner's own, then one that needs a shorter.
    val want = when (step) { Weave.SMALL -> (before + 2).coerceIn(4, 7); Weave.BIG -> 3; Weave.NUMBER -> 6; else -> 0 }; val fits = want > 0 && skip == want && laid > 0; val settled = run >= 1f || laid == 0
    val look = remember { stage.pose(); Look.of(listOf(P.polar(1.0, tilt), P.polar(1.0, tilt + 100), P(0, 0))) }

    fun pull(a: Int, b: Int) { val n = Nails.skip(a, b); if (n < 1) return; start = a; val was = skip; skip = n; laid++; most = max(most, n); hue = (hue + 1) % YARN.size; for (i in 0 until 3) sound.note(170.0 + 1900 / Nails.thread(n) + i * 4, 260, 0.14f)
        if (step == Weave.SMALL && tries++ == 0) stage.answered(Make.scene(Make.NEARER, 0.25, "longer", mapOf(Bug.FAR to "shorter")), if (n > was) "longer" else if (n < was) "shorter" else "the same", guess = 0.5, look = look, stage = 2) }
    /** Which way the ring was set from where the shorter threads pass. */
    fun way() = if (ring < Nails.hole(3) - 0.2) "nearer" else if (ring > Nails.hole(3) + 0.2) "farther" else "the same"
    fun more(by: Int) { if (skip + by in 1..9) pull(start, start + skip + by) }
    val wide = nice(2 * Nails.hole(skip)); val long = nice(Nails.thread(skip))
    val words = when (step) {
        Weave.BEAD -> if (!shown) "18 'equal' threads left a round hole. Move the bead to where the red thread 'touches' it." else (if (near) "Yes, with its 'middle'!" else "It touches with its 'middle'.") + " All the middles are 'equally far' from the centre."
        Weave.RING -> if (!shown) "Threads of '14 cm' pass 12.1 cm from the centre. Pull the ring to where threads of '24.2 cm' will pass." else if (way() == "nearer") "Nearer the centre, yes: '7 cm' out." else "The 'longer' thread passes 'nearer' the centre: 7 cm out, not 12.1."
        Weave.FREE -> if (laid == 0) "18 nails. Pull a 'thread' from one nail to any other." else if (!settled) "The same thread, from every nail…" else if (skip == 9) "All of them cross at the 'centre'. Try a shorter thread." else "A 'round' hole, and nobody drew it. Try another thread if you like."
        Weave.SMALL -> if (tries == 0) "This lamp is 'smaller' than your hole. Pull one thread so that the hole just takes it." else if (!settled) "The same thread, from every nail…" else if (fits) "It fits! The 'longer' thread runs nearer the 'centre'." else if (skip < want) "The lamp rattles. The hole must be 'smaller'." else "The threads cut the lamp. The hole must be 'bigger'."
        Weave.BIG, Weave.NUMBER -> if (fits && settled) (if (step == Weave.BIG) "It fits! 'Shorter' threads keep farther from the centre." else "It fits. 24.2 cm of thread, a hole '14 cm' wide.") else if (!settled) "The same thread, from every nail…" else if (skip == before) (if (step == Weave.BIG) "A 'wider' lamp. Which thread now?" else "This lamp is '14 cm' wide. Which thread leaves it just enough room?") else if (skip < want) "The lamp rattles. The hole must be 'smaller'." else "The threads cut the lamp. The hole must be 'bigger'."
        Weave.ALL -> if (most < 9 && skip < 9) "Now one nail 'more' each time. What becomes of the hole?" else if (skip == 9) "It is gone! The 'longest' threads all go through the 'centre'." else "Threads of '$long cm', a hole '$wide cm' wide." }
    Place(words, { Plain(wood) }, light = true, high = 126, pad = { when (step) {
        Weave.BEAD -> { if (!shown) Reach { Pick("←", says = "Bead back") { moved = true; bead = max(0.0, bead - 0.05) }; Pick("→", says = "Bead on") { moved = true; bead = min(1.0, bead + 0.05) } }; if (!shown) Go("Here", moved) { near = stage.estimated(Sense.LENGTH, bead * 10, 5.0) && abs(bead - 0.5) <= 0.12; shown = true; if (near) sound.good() else sound.thud() } else Go("Go on") { shown = false; moved = false; skip = 3; laid++; step = Weave.RING } }
        Weave.RING -> { if (!shown) Reach { Pick("Smaller ring") { moved = true; ring = max(1.0, ring - 1) }; Pick("Bigger ring") { moved = true; ring = min(14.0, ring + 1) } }; if (!shown) Go("There", moved) { val g = way(); stage.answered(Make.scene(Make.NEARER, 0.35, "nearer", mapOf(Bug.FAR to "farther")), g, guess = 0.5, look = look, stage = 2); shown = true; before = 3; skip = 6; laid++; if (g == "nearer") sound.good() else sound.thud() } else Go("Go on", settled) { skip = 2; before = 2; laid++; step = Weave.NUMBER } }
        Weave.FREE -> { if (laid > 0) Reach { Pick("One nail less", enabled = skip > 1) { more(-1) }; Pick("One nail more", enabled = skip < 9) { more(1) } }; Go("Go on", laid > 0 && settled && skip < 9) { if (skip > 5) { skip = 3; laid++ }; before = skip; tries = 0; step = Weave.SMALL } }
        Weave.SMALL, Weave.BIG, Weave.NUMBER -> { Reach { Pick("One nail less", enabled = skip > 1 && settled && !fits) { more(-1) }; Pick("One nail more", enabled = skip < 9 && settled && !fits) { more(1) } }; Go("Go on", fits && settled) { sound.good(); before = skip; if (step == Weave.SMALL) step = Weave.BIG else { most = 0; step = Weave.ALL } } }
        Weave.ALL -> { Reach { Pick("One nail less", enabled = skip > 1) { more(-1) }; Pick("One nail more", enabled = skip < 9) { more(1) } }; Go("Go on", most == 9, onDone) } } }) {
        val size = constraints.box(); val d = k.d; val u = min((size.width - 40 * d) / 28f, (size.height - 34 * d) / 28f); val v = V(Offset(size.width / 2, size.height / 2), u); 
        fun nail(i: Int) = P.polar(Nails.R, tilt + i * 20.0)
        fun at(i: Int) = v.at(nail(i))
        fun nearest(q: Offset) = (0 until Nails.N).minByOrNull { near2(at(it), q) }!!
        val free = step != Weave.BEAD && step != Weave.RING
        val a0 = nail(start); val b0 = nail(start + skip); val glow = remember(size) { Brush.radialGradient(listOf(Color(0xFFFFF3B8), Color(0xFFFFB93C), Color(0x00FF8A1E)), v.o, 13.5f * u) }
        Canvas(Modifier.fillMaxSize().testTag("nails").wakes(awake).semantics { contentDescription = "Eighteen nails round a board" }.fingerFor(step, onDown = { q -> if (free) { val i = nearest(q); if (near(at(i), q, 44 * d)) { if (from >= 0 && from != i) { pull(from, i); from = -1; false } else { from = i; tip = q; true } } else { from = -1; false } } else true },
            onMove = { q, _ -> if (free) tip = q else if (step == Weave.BEAD && !shown) { moved = true; val p = v.back(q); bead = (((p - a0) dot (b0 - a0)) / (b0 - a0).len2()).coerceIn(0.0, 1.0) } else if (step == Weave.RING && !shown) { moved = true; ring = v.back(q).len.coerceIn(1.0, 14.0) } },
            onUp = { q, tapped -> if (free && !tapped && from >= 0) { val i = nearest(q); if (i != from && near(at(i), q, 60 * d)) pull(from, i); from = -1 }; tip = null })) {
            // The board, its hole for the lamp, and the light in it.
            drawCircle(Color(0x44000000), v.px(15.2), v.o + Offset(0f, 5 * d)); drawCircle(Color(0xFF3A070C), v.px(15.2), v.o); drawCircle(Color(0xFFB8393A), v.px(15.2), v.o, style = k.flat(2.5f)); drawCircle(Color(0x33FFD9A0), v.px(14.0), v.o, style = k.flat(1.2f))
            val lamp = if (want > 0) Nails.hole(want) else 0.0; if (want > 0) { val lit = fits && settled; if (lit) drawCircle(glow, 13.5f * u, v.o, alpha = 0.75f + 0.12f * sin(t * 5f)); drawCircle(if (lit) Color(0xFFFFE28A) else Color(0xFF6B5A50), v.px(lamp) - 2 * d, v.o); drawCircle(if (lit) Color(0xFFFFFBE6) else Color(0xFF8C7A6E), v.px(lamp * 0.62), v.o); drawCircle(Hue.brass, v.px(lamp) - 2 * d, v.o, style = k.flat(2.4f)) }
            val yarn = YARN[hue]; val n = if (stage.still || laid == 0) Nails.N else min(Nails.N, (run * (Nails.N + 1)).toInt())
            if (skip > 0) for (i in 0 until n) { val a = at(start + i); val b = at(start + i + skip); drawLine(Color(0x55000000), a + Offset(0f, 1.6f * d), b + Offset(0f, 1.6f * d), 2.2f * d); drawLine(yarn, a, b, 2.2f * d) }
            if (skip > 0 && n < Nails.N) { val f = run * (Nails.N + 1) - n; drawLine(yarn, at(start + n), mix(at(start + n), at(start + n + skip), f.coerceIn(0f, 1f)), 2.2f * d) }
            // One thread told in full: its length, its middle, and how far that is from the centre.
            if (skip > 0 && settled && want == 0 && (step != Weave.BEAD || shown) || fits && settled) { val a = v.at(a0); val b = v.at(b0); val m = mix(a, b, 0.5f); if (step == Weave.BEAD || step == Weave.RING) for (i in 0 until Nails.N) drawCircle(Hue.threadLight, 3.6f * d, mix(at(start + i), at(start + i + skip), 0.5f)); drawLine(Hue.threadLit, a, b, 4.4f * d, StrokeCap.Round); if (skip < 9) drawLine(Hue.gold, v.o, m, 2.6f * d, StrokeCap.Round); if (skip < 9) squareMark(k, m, (a0 - b0).dir, Hue.gold, 9f); drawCircle(Hue.chalk, 5 * d, m); home(k, v.o, 5f)
                if (step != Weave.BEAD) { val up = Offset.Zero.toward((a0 + b0).let { if (it.len < 1e-6) (a0 - b0).dir + 90 else it.dir }, 1f); tag(k, "$long cm", (if (skip < 9) m else mix(a, b, 0.25f)) + up * (if (skip < 9) 17 * d else 24 * d), Hue.thread, 14f); if (skip in 1..7) tag(k, "${nice(Nails.hole(skip))} cm", mix(v.o, m, 0.5f), Hue.goldDark, 13f) } }
            if (step == Weave.BEAD && !shown) { val a = v.at(a0); val b = v.at(b0); drawLine(Hue.threadLit, a, b, 5 * d, StrokeCap.Round); val x = mix(a, b, bead.toFloat()); drawCircle(Hue.chalk.copy(alpha = 0.25f), 20 * d, x); drawCircle(Hue.ink, 10 * d, x); drawCircle(Hue.gold, 8.4f * d, x) }
            if (step == Weave.BEAD && shown && !near) { val x = mix(v.at(a0), v.at(b0), bead.toFloat()); drawCircle(Hue.gold, 9 * d, x, style = k.flat(2.6f)) } // where the learner put it
            if (step == Weave.RING) { val r = v.px(ring); if (!shown) { drawCircle(Hue.gold, r, v.o, style = k.dashed(3f)); for (q in 0..3) handle(k, v.o.toward(45.0 + q * 90, r), 45.0 + q * 90, 0.5f + 0.4f * sin(t * 3)) } else if (settled) drawCircle(Hue.gold.copy(alpha = 0.8f), r, v.o, style = k.dashed(2f)) }
            for (i in 0 until Nails.N) { val p = at(i); val lit = i == from; if (lit) drawCircle(Hue.chalk.copy(alpha = 0.3f), 19 * d, p); drawCircle(Color(0x66000000), 5.5f * d, p + Offset(0f, 1.6f * d)); drawCircle(Hue.brassDark, 5.6f * d, p); drawCircle(if (lit) Hue.chalk else Hue.brass, 4.2f * d, p) }
            if (from >= 0) tip?.let { drawLine(Hue.threadLit, at(from), it, 3 * d, StrokeCap.Round); drawCircle(Hue.threadLit, 6 * d, it) }
            if (step == Weave.FREE && laid == 0 && from < 0) { val q = if (stage.still) 0.7f else (t * 0.45f) % 1f; val a = at(4); val b = at(8); drawCircle(Hue.chalk.copy(alpha = 0.35f), 16 * d, a); drawLine(Hue.chalk.copy(alpha = 0.55f), a, mix(a, b, easy(q * 1.3f)), 2 * d, StrokeCap.Round, k.dash); drawCircle(Hue.chalk.copy(alpha = 0.7f), 7 * d, mix(a, b, easy(q * 1.3f))) } }
        if (free) for (i in 0 until Nails.N) QuietSpot("Nail ${i + 1}", at(i)) { if (from >= 0 && from != i) { pull(from, i); from = -1 } else from = i } } }
private fun near2(a: Offset, b: Offset) = (a - b).getDistance()
private fun P.len2() = this dot this
