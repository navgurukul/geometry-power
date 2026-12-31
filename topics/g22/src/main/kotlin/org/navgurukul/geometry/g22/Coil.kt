package org.navgurukul.geometry.g22

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// "Grow a shell". Every new edge is 1 long and stands square on the last rib, so the square on the rib grows by just 1 each time.

internal val SEA = Brush.verticalGradient(listOf(Color(0xFF03263F), Color(0xFF064766), Color(0xFF0B6A83)))
private val PEARL = listOf(Color(0xFFFFE3D6), Color(0xFFFFC2C9), Color(0xFFE3B8F0), Color(0xFFB3BEF7), Color(0xFF9FDCF0), Color(0xFFB4F0DC))
private fun pearl(i: Int): Color { val t = (i - 1) / 16f * (PEARL.size - 1); val k = t.toInt().coerceIn(0, PEARL.size - 2); return lerp(PEARL[k], PEARL[k + 1], t - k) }

@Composable
internal fun ShellWay(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val lean = remember { val k = stage.pose().tilt; -20 + 60 * k * (if (stage.rng.nextBoolean()) 1 else -1) }
    key(at) { if (stage.depth <= 2) when (at) { 0 -> Swings(stage, lean) { at = 1 }; 1 -> Wind(stage, lean) { at = 2 }; else -> { val q = remember { generateSequence { Make.root(stage.rng) }.first { it.form == NameRoot.Form.BETWEEN } }; AskView(stage, q) { stage.done(Keep.shell()) } } }
        else when (at) { 0 -> Find(stage, 17, lean, named = false, first = true) { at = 1 }; 1 -> Tenth(stage, lean) { at = 2 }; else -> Last(stage, lean) { stage.done(Keep.shell()) } } } }

/** The shell up to rib [n]. [deg]: a new edge stands on rib n and opens so far; null when there is none. [laid]: the rib that lies on the ruler. */
@Composable
private fun BoxWithConstraintsScope.Coil(n: Int, lean: Double, still: Boolean, step: Any?, deg: Double? = null, laid: Int = 0, lay: Float = 1f, named: Boolean = true, ruler: Boolean = false, onSwing: ((Double) -> Unit)? = null, onRib: ((Int) -> Unit)? = null, onWind: (() -> Unit)? = null, unknown: Boolean = false) {
    val d = LocalDensity.current.density; val font = LocalDensity.current.fontScale; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val awake = rememberAwake(); val time by rememberFrames(!still, awake)
    val ribs = remember(lean) { List(Shell.LAST + 1) { if (it == 0) P.O else spin(Shell.rib(it), P.O, lean) } }; fun rib(i: Int) = ribs[i]
        fun span(k: Int): Span { val ps = (1..k).map { rib(it) } + P.O + (if (k < Shell.LAST) listOf(spin(Shell.edge(k, 90.0), P.O, lean), spin(Shell.edge(k, 140.0), P.O, lean)) else emptyList()); return Span.of(ps).wider(0.42) }
    val low = if (ruler) (52 + 16 * font) * d else 0f; val views = remember { arrayOf(span(n), span(n)) }; remember(n) { views[0] = views[1]; views[1] = span(n); 0 }; val zoom by rememberRun(n, still, 420); val plot = Plot(Rect(16 * d, 12 * d, w - 16 * d, h - low - 10 * d), mix(views[0], views[1], ease(zoom).toDouble())); val mode = remember { intArrayOf(0) }
    val o = rib(n); val end = if (deg == null) null else spin(Shell.edge(n, deg), P.O, lean); fun open(p: Offset) = norm(o.dir + 180 - (plot.back(p) - o).dir).let { if (it > 270) 0.0 else it }
    Canvas(Modifier.fillMaxSize().wakes(awake).testTag("shell").semantics { contentDescription = "A shell of ${n - 1} triangles. Its last rib is ${if (unknown) "not named yet" else side(n)}. " + if (deg != null) "A new edge of 1 stands on it." else "" }.stroke(step, onDown = { p -> mode[0] = if (onSwing != null && end != null && min((plot.at(end) - p).getDistance().toDouble(), gapToPiece(plot.back(p), o, end) * plot.scale) < 48 * d) 1 else if (onWind != null) 2 else if (onRib != null) 3 else 0; mode[0] > 0 },
        onMove = { p, _ -> if (mode[0] == 1) onSwing?.invoke(open(p)) else if (mode[0] == 2) { val z = norm(plot.back(p).dir - o.dir); if (plot.back(p).len > 0.5 && z > Shell.turn(n + 1) - Shell.turn(n) && z < 120) onWind?.invoke() } },
        onUp = { p, tapped -> if (tapped && mode[0] == 3) { val z = plot.back(p); val i = (1..n).minBy { gapToPiece(z, rib(it) * 0.35, rib(it) * 1.12) }; if (gapToPiece(z, rib(i) * 0.35, rib(i) * 1.12) * plot.scale < 40 * d) onRib?.invoke(i) }; mode[0] = 0 })) { val u = d; sea(u, time)
        for (i in 1 until n) { path.trace(listOf(plot.at(P.O), plot.at(rib(i)), plot.at(rib(i + 1)))); drawPath(path, pearl(i)); drawPath(path, Color(0xFF0A3A55), style = Stroke(1.2f * u, join = StrokeJoin.Round)) }
        // A gleam runs along the shell, slowly.
        if (n > 2) { val g = ((time * 0.7f) % 6f) / 6f * n; for (i in 1 until n) { val k = 1 - abs(i - g); if (k > 0) { path.trace(listOf(plot.at(P.O), plot.at(rib(i)), plot.at(rib(i + 1)))); drawPath(path, Color.White.copy(alpha = 0.30f * k)) } } }
        for (i in 1 until n) { val a = plot.at(rib(i)); val b = plot.at(rib(i + 1)); drawLine(Hue.aRim, a, b, 5 * u, StrokeCap.Round); if (plot.scale > 30 * u) squareMark(a, plot.at(P.O), b, u, Color(0xFF0A3A55).copy(alpha = 0.7f), if (plot.scale > 60 * u) 13f else 7f) }; drawLine(Hue.aRim, plot.at(P.O), plot.at(rib(1)), 5 * u, StrokeCap.Round)
        for (i in 2..n) drawLine(if (i == laid) Hue.cLight else Color(0xFFB77A10), plot.at(P.O), plot.at(rib(i)), (if (i == laid) 6f else 2.6f) * u, StrokeCap.Round)
        if (end != null && deg != null) { val v = plot.at(o); val e = plot.at(end); elastic(plot.at(P.O), e, Hue.cRim, u, 4.5f); stick(v, e, Hue.aRim, u, 9f); val b = Block.into(P.O, o, end, min(0.42, 34 * u / plot.scale.toDouble())); block(b.corners.map(plot::at), path, u, b.fits); if (!b.fits) { val way = unit(e - v); handle(e, Offset(-way.y, way.x), u, mode[0] == 1) }; label(set, "1", mix(v, e, 0.55f) + unit(v - plot.at(P.O)) * (22 * u), u, Hue.a) }
        val wide = 30 * u * font; for (i in 1..n) { val r = rib(i); val show = if (named) plot.scale > wide || i == n || i == laid || i % 4 == 0 && n < 17 || i in intArrayOf(4, 9, 16) else i == laid || i == 1; if (show && !(i == 1 && n > 12 && named)) { val out = unit(plot.at(r) - plot.at(P.O))
            // Where a new edge stands on this rib, its name goes to the other side of the edge.
            val c = plot.at(r) + if (i == n && end != null) unit(out + Offset(-out.y, out.x)) * (24 * u) else out * ((if (named && plot.scale < wide * 1.3f) 13 else 17) * u); label(set, if (i == n && unknown) "?" else if (named || i == laid) (if (isSquare(i) && i > 1 && i == laid) "√$i = ${side(i)}" else if (i == 1) "1" else "√$i") else "1", c, u, if (i == laid) Hue.c else Color(0xFFEAFBFF), if (i == laid) Color(0xFFFFF1CF) else null, if (i == laid) 17f else 14f) } }
        drawCircle(Color.White, 4 * u, plot.at(P.O))
        if (ruler) { val y = h - low + 16 * u; val s = plot.scale; val long = min(5.0, floor((w - 44 * u) / s.toDouble())); val x0 = (w - long.toFloat() * s) / 2; drawRoundRect(Color(0xFFF0C979), Offset(x0 - 12 * u, y - 2 * u), Size(long.toFloat() * s + 24 * u, 26 * u + 15 * font * u), CornerRadius(8 * u)); for (i in 0..(long * 10).toInt()) { val x = x0 + i * s / 10; val tall = if (i % 10 == 0) 15 else if (i % 5 == 0) 11 else 7; if (s > 34 * u || i % 5 == 0) drawLine(Hue.ink, Offset(x, y - 1 * u), Offset(x, y + tall * u), (if (i % 10 == 0) 2f else 1.1f) * u); if (i % 10 == 0) geo(set, "${i / 10}", Offset(x, y + (18 + 7 * font) * u), display(14.sp, Hue.ink)) }
            if (laid > 0) { val k = ease(lay); val a = mix(plot.at(P.O), Offset(x0, y - 7 * u), k); val b = mix(plot.at(rib(laid)), Offset(x0 + sqrt(laid.toFloat()) * s, y - 7 * u), k); stick(a, b, Hue.cLight, u, 7f); if (k >= 1f) drawLine(Color(0xFFFFE27A), b, Offset(b.x, y + 17 * u), 2.4f * u) } } }
    if (onRib != null) for (i in 1..n) QuietSpot("Rib $i", plot.at(rib(i) * 0.9)) { onRib(i) } }
private fun DrawScope.sea(u: Float, time: Float) { for (i in 0..3) { val x = size.width * (0.1f + 0.28f * i); path4(x, u, i, time) }; for (i in 0..13) { val y = size.height - ((time * (9 + i % 5) * u + i * 71 * u) % (size.height + 40 * u)); val x = size.width * ((0.07f + 0.31f * i) % 1f) + sin(time * 0.8f + i) * 5 * u; drawCircle(Color.White.copy(alpha = 0.16f), (2 + i % 4) * u, Offset(x, y), style = Stroke(1.1f * u)) } }
private fun DrawScope.path4(x: Float, u: Float, i: Int, time: Float) { val sway = sin(time * 0.3f + i) * 8 * u; drawLine(Color.White.copy(alpha = 0.035f), Offset(x + sway, -20 * u), Offset(x - 90 * u + sway, size.height + 20 * u), (26 + 9 * i) * u) }

/** Two edges are swung by hand: √3, and then the first rib that comes out whole. */
@Composable
private fun Swings(stage: Stage, lean: Double, onDone: () -> Unit) { var n by remember { mutableIntStateOf(2) }; var deg by remember { mutableDoubleStateOf(38.0) }; var on by remember { mutableStateOf(true) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); var lay by remember { mutableFloatStateOf(0f) }; var moved by remember { mutableStateOf(false) }
    fun swing(to: Double) { if (!on) return; val t = to.coerceIn(24.0, 150.0); moved = true; val v = if (abs(t - 90) < 1.6 || (deg - 90) * (t - 90) < 0) 90.0 else t; deg = v; if (v == 90.0) { sounds.strikes(18.0, 420.0, 520.0); buzz(); on = false; n++; sounds.note(262.0 * 1.08 * n / 2, 200, 0.12f); if (n == 4) scope.launch { if (!stage.still) Animatable(0f).animateTo(1f, tween(800)) { lay = value }; lay = 1f } } }
    val say = when { !on && n == 4 -> "Click. Its square holds '4', so this rib is just '2': the first 'whole' one."; !on -> "Click. The new rib's square holds 'c:2' and 'a:1' together: '3'. So the rib is '√3'."; n == 2 -> "Two edges of 1 gave '√2'. Swing the 'new' edge until the block fits."; else -> "One more edge of 1. What will the next square hold? 'Swing' and see." }
    Hall(say, SEA, light = true, high = 138, pad = { if (on) Reach { Hold("Close", "Close the edge") { swing(deg - 3) }; Hold("Open", "Open the edge") { swing(deg + 3) } } else { Sum("'c:${n - 1}' + 'a:1²' = 'c:$n'", light = true); if (n == 3) Go("Next edge") { deg = 140.0; on = true } else Go("Grow the shell", lay >= 1f, onDone) } }) {
        Coil(n, lean, stage.still, on, if (on) deg else null, laid = if (!on) n else 0, lay = lay, ruler = !on && n == 4 || on && n > 9, onSwing = if (on) ::swing else null) } }

/** The rest grows by winding a finger round, or by holding the button. A bet is made first: which rib will be 3? */
@Composable
private fun Wind(stage: Stage, lean: Double, onDone: () -> Unit) { LaunchedEffect(Unit) { stage.asked() }; var bet by remember { mutableIntStateOf(0) }; var n by remember { mutableIntStateOf(4) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val bets = remember { listOf(6, 9, 12, 8) .sorted() }; var look by remember { mutableStateOf(false) }
    fun grow() { if (bet > 0 && n < Shell.LAST) { n++; sounds.note(196.0 * Math.pow(2.0, n / 12.0), 160, 0.12f); buzz() } }
    if (look) { Find(stage, Shell.LAST, lean, named = true, first = false, bet = bet, onDone = onDone); return }
    Hall(if (bet == 0) "Each new rib's square holds 1 more. Which rib will be exactly '3' long?" else if (n == 4) "Your bet: '√$bet'. Now wind your finger round the shell to grow it." else if (n < Shell.LAST) "Every step is a 'square' corner and an edge of 1." else "Sixteen triangles, and it nearly closes. Was '√$bet' the rib that is 3?", SEA, light = true, high = 138, pad = {
        if (bet == 0) Reach { for (b in bets) Pick("√$b") { bet = b; sounds.pop(); stage.answered(RibThree, "$b", guess = 0.25, stage = 2) } } else { Sum("Rib: '√$n'", light = true); if (n < Shell.LAST) Hold("Grow", "Grow one triangle") { grow() } else Go("Measure a rib") { look = true } } }) {
        Coil(n, lean, stage.still, bet, onWind = if (bet > 0) ::grow else null) } }

/** Which rib is exactly 3 long? Told by what its square holds. Half of 6 is 3 as well. */
internal object RibThree : Problem { override val family = Fam.ROOT; override val difficulty = 0.30; override val answer = "9"; override val bugAnswers = mapOf(Bug.HALF to "6") }

/** Tap a rib and it is laid on the ruler. Which one is just 3? */
@Composable
private fun Find(stage: Stage, n: Int, lean: Double, named: Boolean, first: Boolean, bet: Int = 0, onDone: () -> Unit) { var laid by remember { mutableIntStateOf(0) }; var lay by remember { mutableFloatStateOf(0f) }; val scope = rememberCoroutineScope(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val right = laid == 9
    if (first) LaunchedEffect(Unit) { stage.asked() }
    // Without names on the ribs the first tap is an answer; what comes after is looking.
    fun put(i: Int) { if (right) return; if (first && laid == 0) stage.answered(RibThree, "$i", guess = 1 / 16.0, stage = 2); laid = i; lay = 0f; scope.launch { if (!stage.still) Animatable(0f).animateTo(1f, tween(650)) { if (laid == i) lay = value }; if (laid == i) lay = 1f; if (i == 9) { sounds.good(); buzz() } else sounds.thud() } }
    val wide = num(sqrt(laid.toDouble()))
    val say = when { right -> "Its square holds '9', and 3 × 3 is 9. So '√9' is '3'${if (bet == 6) ", and √6 is only 2.4" else ""}."; laid > 0 && named -> "'√$laid' is ${if (isSquare(laid)) "just" else "about"} $wide long. Its square holds $laid. Which one holds '3 × 3'?"; laid > 0 -> "That is rib $laid, so its square holds '$laid': it is ${if (isSquare(laid)) "just" else "about"} $wide. Which one holds '3 × 3'?"
        named -> "Tap a rib, and it lies down on the ruler. Which one is exactly '3'?"; else -> "Every edge on the rim is 'a:1' long. Tap the rib that is exactly '3' long." }
    Hall(say, SEA, light = true, high = 76, pad = { if (right) Go("Go on", lay >= 1f, onDone) }) { Coil(n, lean, stage.still, right, laid = laid, lay = lay, named = named, ruler = true, onRib = ::put) } }

/** A rib that is not whole: how long, to a tenth? Then it is laid down. */
@Composable
private fun Tenth(stage: Stage, lean: Double, onDone: () -> Unit) { val q = remember { NameRoot(listOf(6, 8, 10, 11, 12, 14).random(stage.rng), NameRoot.Form.TENTH) }; var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; val lay by rememberRun(given, stage.still, 800); val sounds = LocalSounds.current; val g = given; LaunchedEffect(Unit) { stage.asked() }
    Hall(if (g == null) "Rib ${q.n} is '√${q.n}' long. How long is that, to the nearest 'tenth'?" else q.told(g), SEA, light = true, pad = { if (g == null) Keys(typed, { typed = it }, root = false) { given = q.heard(it) ?: return@Keys; if (given == q.answer) sounds.good() else sounds.thud(); stage.answered(q, given!!, stage = 2, turned = 0.0, look = Look.of(listOf(P.O, Shell.rib(q.n - 1), Shell.rib(q.n)))) } else { Sum(q.sum, light = true); Go("Go on", lay >= 1f, onDone) } }) { Coil(17, lean, stage.still, g, laid = q.n, lay = if (g == null) 0f else lay, named = false, ruler = g != null) } }

/** One more would not fit: the shell has come all the way round. */
@Composable
private fun Last(stage: Stage, lean: Double, onDone: () -> Unit) { var said by remember { mutableStateOf<String?>(null) }; val k by rememberRun(said, stage.still, 900); val need = Shell.turn(18) - Shell.turn(17); val left = 360 - Shell.turn(17)
    Hall(if (said == null) "The shell ends at '√17'. Is there 'room' for one more triangle?" else if (k < 1f) "Swinging it in…" else "It comes down on top of the first one. ${num(left, 0)}° are left, and it needs ${num(need, 0)}°.", SEA, light = true, pad = { if (said == null) Reach { Pick("Yes, there is") { said = "yes" }; Pick("No, it is full") { said = "no" } } else { Sum("'c:17' + 'a:1²' = 'c:18'", light = true); Go("Done", k >= 1f, onDone) } }) { Coil(17, lean, stage.still, said, deg = if (said == null) null else 150 - 60 * ease(k).toDouble(), named = false) } }
