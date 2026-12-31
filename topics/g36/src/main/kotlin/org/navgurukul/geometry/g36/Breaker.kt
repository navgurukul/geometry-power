package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import kotlin.math.cos
import kotlin.math.exp

// Way in 2. An enamel sign makes a claim; two bulbs hang under it, one for each half. Whatever is drawn on the slate sends a current up.
// Both lit: it fits. Only the first: the sign breaks. First one dark: the claim never spoke about it.

internal val CHALK = Color(0xFFF5F2E6)
/** What the lamps say about one drawing. */
internal fun lampWords(c: Claim, case: Case) = when (case) { Case.FITS -> "Both lamps are lit: it 'fits', and a fit breaks nothing."; Case.OUT -> "The 'if' lamp is dark: the sign says 'nothing' about this one."; Case.BREAKS -> "'If' is lit and 'then' is dark: this 'one' triangle breaks the sign." }

/** The sign, hung on two nails. When it is broken it drops from one of them, swings and cracks. */
@Composable internal fun Sign(claim: Claim, fallen: Float, ifOn: Boolean?, thenOn: Boolean?, modifier: Modifier = Modifier) = Box(modifier.graphicsLayer { transformOrigin = TransformOrigin(0.03f, 0.1f); rotationZ = if (fallen <= 0f) 0f else 4.5f * (1 - exp(-4.5f * fallen) * cos(13f * fallen)) }.drawWithContent {
    val r = CornerRadius(8.dp.toPx()); drawRoundRect(Color(0x44000000), Offset(0f, 4.dp.toPx()), size, r); drawRoundRect(Color(0xFFC8302A), Offset.Zero, size, r); drawContent()
    for (x in listOf(10.dp.toPx(), size.width - 10.dp.toPx())) { drawCircle(Color(0xFF5B5F66), 4.dp.toPx(), Offset(x, 6.dp.toPx())); drawCircle(Color(0xFFD5D9DD), 1.6.dp.toPx(), Offset(x - 1.dp.toPx(), 5.dp.toPx())) }
    if (fallen > 0.05f) { crackPath.rewind(); val k = ((fallen - 0.05f) / 0.25f).coerceAtMost(1f); crackPath.moveTo(size.width * 0.5f, 0f); for (i in 1..7) if (i / 7f <= k + 0.01f) crackPath.lineTo(size.width * (0.5f + (if (i % 2 == 0) 0.016f else -0.026f)), size.height * i / 7f); drawPath(crackPath, WAX, style = Stroke(3.dp.toPx())) } }) {
    ClaimPaper(claim, Modifier.padding(start = 7.dp, end = 7.dp, top = 12.dp, bottom = 7.dp), ifOn = ifOn, thenOn = thenOn) }
private val crackPath = Path()

/** The two bulbs and their wires down to the slate. [run] is how far the current has come. */
@Composable internal fun Lamps(run: Float, case: Case?, thenLit: Boolean, modifier: Modifier, wired: Boolean = true) = Canvas(modifier.semantics { contentDescription = if (case == null || run < 1f) "Two lamps: if, and then" else "If lamp ${if (case == Case.OUT) "dark" else "lit"}, then lamp ${if (thenLit) "lit" else "dark"}" }) { val one = Offset(size.width * 0.25f, 20.dp.toPx()); val two = Offset(size.width * 0.75f, 20.dp.toPx()); val low = size.height; val mid = size.width / 2
    val ifLit = case != null && case != Case.OUT; val a = if (ifLit) part(run, 0.45f, 0.55f) else 0f; val b = if (thenLit && case != null) part(run, 0.88f, 1f) else 0f
    if (wired) for ((k, o) in listOf(one, two).withIndex()) { val path = if (k == 0) wireA else wireB; path.rewind(); path.moveTo(mid + (k * 2 - 1) * 14.dp.toPx(), low); path.cubicTo(mid + (k * 2 - 1) * 14.dp.toPx(), low - 24.dp.toPx(), o.x, low + 2.dp.toPx(), o.x, o.y + 18.dp.toPx()); drawPath(path, Color(0xFF2F4A41), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)) }
    if (case != null && run < 1f) { val k = if (run < 0.5f) run / 0.5f else (run - 0.5f) / 0.45f; val to = if (run < 0.5f) one else two; val s = if (run < 0.5f) -1 else 1; if (k in 0f..1f) { val x = mix(mid + s * 14.dp.toPx(), to.x, part(k, 0.1f, 0.9f)); val y = mix(low, to.y + 18.dp.toPx(), k); drawCircle(Color(0x88FFE27A), 8.dp.toPx(), Offset(x, y)); drawCircle(Color.White, 3.5.dp.toPx(), Offset(x, y)) } }
    bulb(one, a); bulb(two, b) }
private val wireA = Path(); private val wireB = Path()

/** A slate in a wooden frame. */
internal fun DrawScope.slate() { val r = CornerRadius(10.dp.toPx()); drawRoundRect(Color(0x40000000), Offset(0f, 4.dp.toPx()), size, r); drawRoundRect(Color(0xFFB07A45), Offset.Zero, size, r); drawRoundRect(Color(0xFF8A5A2C), Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()), r, Stroke(1.dp.toPx())); val m = 11.dp.toPx(); drawRoundRect(Color(0xFF2D373B), Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(4.dp.toPx())); for (i in 0..5) drawLine(Color(0x0AFFFFFF), Offset(m + 30f * i, size.height * (0.2f + 0.12f * i)), Offset(size.width * (0.4f + 0.1f * i), size.height * (0.12f + 0.12f * i)), 14.dp.toPx(), StrokeCap.Round) }

private val dashes = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))
/** One sign and a slate. Calls [onBroken] with the triangle that did it, once the learner taps on. */
@Composable internal fun SignAct(stage: Stage, claim: Claim, ask: String, first: Boolean, go: String, onBroken: (List<P>) -> Unit) { var drawn by remember { mutableStateOf<List<P>?>(null) }; var odd by remember { mutableIntStateOf(-1) }; var tries by remember { mutableIntStateOf(0) }; var ghost by remember { mutableStateOf<List<P>?>(null) }; var kept by remember { mutableStateOf<List<P>?>(null) }; val run by rememberRun(drawn, stage.still, 1500); val sound = LocalSounds.current
    val clean = remember(drawn) { drawn?.let { tidied(it) } }; val case = clean?.let { claim.of(sortOf(it, 1e-6)) }; val lit = run >= 1f; val broke = lit && case == Case.BREAKS; val fall by rememberRun(if (broke) drawn else null, stage.still, 1400)
    LaunchedEffect(drawn, lit) { if (lit && drawn != null) { tries++; if (case == Case.BREAKS) { kept = clean; sound.thud() } else sound.pop() } }
    val q = clean?.let { claim.q.test(sortOf(it, 1e-6)) } == true
    Place(Rooms.wall, if (drawn == null) ask else if (!lit) "The current runs up from your triangle." else lampWords(claim, case!!), when { drawn == null -> if (odd == 0) "That did not close: go once round, or tap three corners." else if (odd > 0) "That one has $odd corners: go round just three." else if (ghost != null) "Trace the faint one, and watch the lamps." else if (claim.lanky) LANKY_IS else if (first) "One stroke round, or three taps." else ""; !lit || broke -> ""; tries > 1 -> "Keep the 'if', and spoil the 'then'."; else -> "" }, high = 72,
        pad = { if (broke) Go(go) { kept?.let(onBroken) } else Reach { // After three that did not break it, one may be asked for: a faint one to trace.
            if (tries >= 3 && ghost == null && (drawn == null || lit)) Pick("Show me one") { ghost = posed(stage, Pool.make(claim.breakers(Pool.clear).random(stage.rng), stage.rng)).ps; drawn = null; odd = -1 }; Go("Wipe the slate", drawn != null && lit) { drawn = null; odd = -1 } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) { Sign(claim, fall, if (lit) case != null && case != Case.OUT && drawn != null else null, if (lit && drawn != null) q else null, Modifier.fillMaxWidth()); Lamps(run, if (drawn == null) null else case, q, Modifier.fillMaxWidth().height(62.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) { Canvas(Modifier.fillMaxSize()) { slate() }
                ThreeCorners(Modifier.fillMaxSize().padding(12.dp), "draw", clean?.let { "Slate. ${told(it)}" } ?: "A slate to draw a triangle on", tries, drawn == null, CHALK, { odd = it }, { odd = -1; drawn = it }) { p -> val g = ghost; if (g != null && clean == null) { val at = Plot.fit(g, size, 34.dp.toPx()); val o = g.map(at::at); for (i in 0..2) drawLine(CHALK.copy(alpha = 0.55f), o[i], o[(i + 1) % 3], 2.5.dp.toPx(), StrokeCap.Round, dashes) }; if (clean != null) sorted(p, clean, CHALK, Color(0x22F5F2E6), 4.dp, tick = Color(0xFFFFD54A)) } } } } }

@Composable internal fun DrawBreaker(stage: Stage) { var round by remember { mutableIntStateOf(0) }; var mine by remember { mutableStateOf<Pair<Claim, List<P>>?>(null) }
    val signs = remember { if (stage.depth <= 1) listOf(Claim(Prop.SQUARE, Prop.TWO), Claim.K) else listOf(Claim.K, Claim(Prop.TWO, Prop.NOT_LANKY), Claim(Prop.WIDE, Prop.DIFF)) }
    if (round < signs.size) key(round) { SignAct(stage, signs[round], if (round == 0) (if (stage.depth <= 1) "Draw a triangle, and see which lamps it 'lights'." else "Draw 'one' triangle that breaks this sign.") else if (round == 1) "Now break this one: keep the 'if', and spoil the 'then'." else "One more: what must a breaker 'have', and what must it 'not' have?", round == 0, if (round + 1 < signs.size) "Next sign" else "Now without lamps") { mine = signs[round] to it; round++ } }
    else Question(stage, remember { if (stage.depth <= 1) Make.tap(Claim(Prop.SQUARE, Prop.DIFF), stage.rng, 4) else Make.draw(listOf(Claim(Prop.TWO, Prop.NO_SQUARE), Claim(Prop.NOT_LANKY, Prop.TWO), Claim(Prop.SQUARE, Prop.NOT_LANKY)).random(stage.rng)) }) {
        stage.done(Keepsake("A breaker has the 'if' and not the 'then'. One is enough.", "A → B breaks at: A, not B", mine?.let { (c, t) -> "“${c.say()}” One breaker: ${sortOf(t, 1e-6).words}." } ?: "")) } }
