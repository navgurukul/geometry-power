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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Each wrong rule is built as it says, to size, and the scene shows what comes of it. The learner's own hand then finds the true one.

@Composable
internal fun Mend(stage: Stage, bug: String) { var asked by remember { mutableStateOf(false) }
    if (asked) { val q = remember { Make.showing(stage.rng, stage.world, bug) }; AskView(stage, q, "Done") { stage.done(Keep.mended(bug)) } } else { val on = { asked = true }
        when (bug) {
            Bug.ADD -> Round(stage, 3.0, 4.0, 7.0, Lines("3 and 4 make '7'? Push the big tray in until it is just full.", set = "Full at '5', not 7. And look: now there is a gap. Does the 'block' fit?", fits = "7 is the way 'round'. Straight across, facing the square corner, is only '5'.", next = "Try one"), poured = true) { on() }
            Bug.DOUBLE -> Rows(stage, on); Bug.STOP -> TooLong(stage, on); Bug.HALF -> Spread(stage, on); Bug.WRONG -> Facing(stage, on); Bug.ALWAYS -> Reaching(stage, on); Bug.NOCORNER -> Sway(stage, on); else -> Meet(stage, on) } } }

/** 5² is not 5 × 2: a tray 5 wide is filled row by row. */
@Composable
private fun Rows(stage: Stage, onDone: () -> Unit) { var rows by remember { mutableIntStateOf(0) }; val n = 5; val run by rememberRun(if (rows == 0) null else rows, stage.still, 420); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awakeTime = 0f
    fun pour() { if (rows < n) { rows++; sounds.note(261.6 * 2.0.pow(rows * 2 / 12.0), 180, 0.2f); if (rows == n) buzz() } }
    val say = when (rows) { 0 -> "How much does a tray 5 hands wide hold? 'Tap' it to pour in one row."; 1 -> "One row is 5 ladles. Another?"; 2 -> "Two rows: '5 × 2 = 10'. Is the tray full?"; n -> "Five rows of 5: '5 × 5 = 25'. That is what '5²' means."; else -> "$rows rows of 5 make ${5 * rows}. Go on until it is 'full'." }
    Hall(say, SHED, light = true, high = 138, pad = { if (rows > 0) Sum("5 × $rows = 'c:${5 * rows}'", light = true); if (rows < n) Go("Pour a row") { pour() } else Go("Try one", onClick = onDone) }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val s = min(w - 80 * d, h - 70 * d); val plot = Plot(Rect((w - s) / 2, (h - s) / 2 - 6 * d, (w + s) / 2, (h + s) / 2 - 6 * d), Span(P(0, 0), P(5, 5)))
        Canvas(Modifier.fillMaxSize().testTag("rows").semantics { contentDescription = "A square tray 5 hands wide. $rows of its 5 rows are full." }.stroke(Unit, onDown = { true }, onUp = { _, t -> if (t) pour() })) { val u = d; boards(u); tray(plot, listOf(P(0, 0), P(5, 0), P(5, 5), P(0, 5)), Side.C, path, u, ((if (rows == 0) 0f else rows - 1 + ease(run)) / 5f), 5.0, awakeTime)
            for (i in 1..rows) geo(set, "5", plot.at(P(2.5, i - 0.5)), display(22.sp, Hue.ink)); label(set, "5 wide", plot.at(P(2.5, 0.0)) + Offset(0f, 24 * u), u, Hue.c, Color(0xFFFFF1CF)) } } }

/**
 * 169 as a length. Close by, the stick on the third side runs off the table; the view draws back until its end is seen, and the triangle is tiny beside it.
 * The end is pulled in under the finger. The view stands still while it is held, and comes nearer when it is let go.
 */
@Composable
private fun TooLong(stage: Stage, onDone: () -> Unit) { val most = 169.0; val just = 13.0; val still = stage.still; var long by remember { mutableDoubleStateOf(most) }; var reach by remember { mutableDoubleStateOf(if (still) most else just) }; var tray by remember { mutableFloatStateOf(0f) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val job = remember { arrayOfNulls<Job>(1) }; val there = long <= just
    val tri = remember { listOf(P.O, P(5, 0), P(0, 12)) }; val way = remember { (tri[1] - tri[2]).unit }; val sq = remember { squareOn(tri[2], tri[1], tri[0]) }
    fun view(to: Double, ms: Int, wait: Long = 0, then: suspend () -> Unit = {}) { job[0]?.cancel(); job[0] = scope.launch { if (!still) { delay(wait); val from = reach; Animatable(0f).animateTo(1f, tween(ms)) { reach = from * (to / from).pow(value.toDouble()) } }; reach = to; then() } }
    fun pull(v: Double) { if (long <= just) return; val t = v.coerceIn(just, most); if (floor(t / 8) != floor(long / 8)) sounds.note(700 - 3 * t, 40, 0.1f)
        if (t < 13.35) { long = just; sounds.good(); buzz(); view(just, 450) { if (!still) Animatable(0f).animateTo(1f, tween(900)) { tray = value }; tray = 1f } } else long = t }
    LaunchedEffect(Unit) { if (!still) view(most, 1700, 900) }
    Hall(if (there) "It just reaches at '13'. And '169' is what the square on it 'holds': 13 × 13." else if (long == most && reach < most * 0.98) "Here is a stick '169' long, for the 'third' side." else if (long > 100) "Far too long! 'Pull' its end in until it just fits the third side." else "Still too long. Pull on, until it 'just' reaches.", BIRCH, high = 138, pad = { if (there) { Sum("'c:√169' = 13"); Go("Try one", tray >= 1f, onDone) } else Reach { Hold("Shorter", "Make the stick shorter") { job[0]?.cancel(); pull(long * 0.93 - 0.05); if (long > just) reach = long } } }) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }
        val far = tri[2] + way * long; val span = Span.of(tri + (tri[2] + way * max(reach, just))).let { if (tray > 0) mix(it, Span.of(tri + sq), ease(tray).toDouble()) else it }; val plot = Plot(Rect(40 * d, 26 * d, w - 40 * d, h - 30 * d), span); val grab = remember { doubleArrayOf(0.0) }; fun along(p: Offset) = (plot.back(p) - tri[2]) dot way
        Canvas(Modifier.fillMaxSize().testTag("long").semantics { contentDescription = "A triangle with sides 5 and 12 at a square corner, and a stick ${num(long)} long along its third side." }.stroke(there, onDown = { p -> if (!there) { job[0]?.cancel(); grab[0] = along(p) - long }; !there }, onMove = { p, _ -> pull(along(p) - grab[0]) }, onUp = { _, _ -> if (long > just) view(long, 420) })) { val u = d; grain(u)
            if (tray > 0f) tray(plot, sq, Side.C, path, u, ease(tray), 13.0, faint = ease(tray)); path.trace(plot, tri); drawPath(path, Color(0xFFFFE9B0)); val thin = (plot.scale * 12 / (200 * u)).coerceIn(0.35f, 1f); stick(plot.at(tri[0]), plot.at(tri[1]), Hue.aRim, u, 9 * thin); stick(plot.at(tri[0]), plot.at(tri[2]), Hue.bRim, u, 9 * thin); stick(plot.at(tri[2]), plot.at(far), Hue.cRim, u, 8f)
            if (plot.scale > 9 * u) { squareMark(plot.at(tri[0]), plot.at(tri[1]), plot.at(tri[2]), u, Hue.ink); beside(set, plot, tri[0], tri[1], tri[2], "5", u, Hue.a); beside(set, plot, tri[0], tri[2], tri[1], "12", u, Hue.b) }
            if (tray > 0.5f) label(set, "169", plot.at(centroid(sq)), u, Hue.c); val e = unit(plot.at(tri[1]) - plot.at(tri[2])); val n = Offset(-e.y, e.x).let { if (it.x < 0) -it else it }; if (tray <= 0f) label(set, num(long, if (long > 20) 0 else 1), plot.at(tri[2] + way * min(long * 0.55, reach * 0.55)) + n * (30 * u), u, Hue.c); if (!there) handle(plot.at(far), e, u) } } }

/** 36 ladles in a tray half of 36 wide: two rows and no more. */
@Composable
private fun Spread(stage: Stage, onDone: () -> Unit) { val n = 36; var c by remember { mutableDoubleStateOf(18.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val full = c == 6.0
    fun pull(v: Double) { if (full) return; val t = ((v * 2).roundToInt() / 2.0).coerceIn(6.0, 18.0); if (t != c) { c = t; sounds.note(196.0 + 14 * (18 - t), 50, 0.12f); if (t == 6.0) { sounds.good(); buzz() } } }
    Hall(if (full) "Full at '6': six rows of 6. The side is the number that makes 36 'times itself'." else if (c == 18.0) "'18 wide' is half of 36. But 36 ladles make just 'two' rows: pull it 'in'." else "${num(c)} wide, and the jaggery reaches ${num(n / c)} up. It must be a 'full' square.", SHED, light = true, high = 138, pad = { Sum("${num(c)} × ${num(c)} = 'c:${num(c * c, 2)}'", light = true); if (full) Go("Try one", onClick = onDone) else Reach { Hold("Narrower", "Make the tray narrower") { pull(c - 0.5) }; Hold("Wider", "Make the tray wider", c < 18) { pull(c + 0.5) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val start = remember { floatArrayOf(0f, 0f) }; val most = min(w - 52 * d, h - 76 * d) / 18f; val hand = max(most, min((h - 90 * d) / c.toFloat(), 26 * d)).coerceAtMost((w - 52 * d) / c.toFloat()); val s = hand * c.toFloat(); val plot = Plot(Rect((w - s) / 2, h - 24 * d - s, (w + s) / 2, h - 24 * d), Span(P(0, 0), P(c, c)))
        Canvas(Modifier.fillMaxSize().testTag("spread").semantics { contentDescription = "A square tray ${num(c)} hands wide with $n ladles in it. The jaggery reaches ${num(n / c)} hands up." }.stroke(full, onDown = { p -> start[0] = p.x; start[1] = c.toFloat(); !full }, onMove = { p, _ -> val out = if (start[0] >= w / 2) 1 else -1; pull(start[1] + 2.0 * out * (p.x - start[0]) / hand) })) { val u = d; boards(u); tray(plot, listOf(P(0, 0), P(c, 0.0), P(c, c), P(0.0, c)), Side.C, path, u, (n / (c * c)).toFloat(), c)
            label(set, "36 ladles", plot.at(P(c / 2, n / c / 2)), u, Hue.c, Color.White.copy(alpha = 0.94f)); label(set, "${num(c)} wide", plot.at(P(c / 2, c)) - Offset(0f, 24 * u), u, Hue.c, Color(0xFFFFF1CF)); if (!full) { handle(plot.at(P(0.0, c / 2)), Offset(1f, 0f), u); handle(plot.at(P(c, c / 2)), Offset(1f, 0f), u) } } } }

/** 5 and 12 at the block, and a third side shorter than 12: the block says no. */
@Composable
private fun Facing(stage: Stage, onDone: () -> Unit) { val lean = remember { 200 + stage.pose().tilt * 40 }; val s = remember { Hinged(5.0, 12.0, lean, Trio.corner(5.0, 12.0, sqrt(119.0))) }; var step by remember { mutableIntStateOf(0) }; var astray by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz()
    fun put(i: Int) { if (step != 0) return; sounds.thud(); if (i == 0) step = 1 else astray = true }; fun swing(to: Double) { if (step != 1) return; val v = s.swing(to, 0); s.deg = v; if (v == 90.0) { step = 2; sounds.strikes(18.0, 420.0, 520.0); buzz() } }
    Hall(when (step) { 0 -> if (astray) "That is another corner. Put the block 'between' the 5 and the 12." else "144 − 25 makes the 'c:third' side 10.9. Put the 'block' between 5 and 12."; 1 -> "It does not fit: this corner is not square. 'Swing' the 5 until it is."; else -> "Square! The 'c:third' side is 13, the longest of all: it 'faces' the block." }, BIRCH, high = 138, pad = { if (step == 1) Reach { Hold("Open", "Open the hinge") { swing(s.deg + 3) }; Hold("Close", "Close the hinge", s.deg > 20) { swing(s.deg - 3) } } else if (step == 2) { Sum("'a:25' + 'b:144' = 'c:169'"); Go("Try one", onClick = onDone) } }) {
        Bench(s, step, stage.still, if (step == 0) -1 else 0, num(s.across), swing = if (step == 1) ::swing else null, want = 0, onBlock = if (step == 0) ::put else null, sweep = 40..100 step 10) } }

/** The long side is 10 and another is 6. Where does the 10 reach the other arm? Not at 11.7. */
@Composable
private fun Reaching(stage: Stage, onDone: () -> Unit) { val c = 10.0; val a = 6.0; val wrong = sqrt(c * c + a * a); var x by remember { mutableDoubleStateOf(wrong) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val there = x == 8.0; val lean = remember { 58 + stage.pose().tilt * 26 }; val e = remember { P.polar(1.0, lean) }; val n = remember { P.polar(1.0, lean + 90) }; val top = n * a; val end = e * x; val long = (end - top).len
    fun pull(v: Double) { if (there) return; val t = v.coerceIn(3.0, 13.0); val z = if (abs(t - 8) < 0.12 || (x - 8) * (t - 8) < 0) 8.0 else t; if ((z * 2).toInt() != (x * 2).toInt()) sounds.note(240 + 30 * z, 40, 0.1f); x = z; if (z == 8.0) { sounds.strikes(18.0, 420.0, 520.0); buzz() } }
    Hall(if (there) "The 'c:10' reaches just to '8'. It faces the block, so nothing here is longer." else if (x == wrong) "To reach '11.7' the long stick must be '${num(long)}', but it is 'c:10'. 'Pull' the end in." else if (x > 8) "Here a stick of 'c:${num(long)}' would reach. Ours is 'c:10': go 'nearer'." else "Here even 'c:${num(long)}' would reach. Ours is 'c:10': go 'farther'.", BIRCH, high = 138, pad = { if (there) { Sum("'c:100' − 'a:36' = 'b:64'"); Go("Try one", onClick = onDone) } else Reach { Hold("Nearer", "Pull the end nearer") { pull(x - 0.1) }; Hold("Farther", "Push the end farther", x < 13) { pull(x + 0.1) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val plot = remember(w, h) { Plot(Rect(34 * d, 34 * d, w - 34 * d, h - 44 * d), Span.of(listOf(P.O, n * a, e * 13.4))) }; val from = remember { doubleArrayOf(0.0, 0.0) }
        Canvas(Modifier.fillMaxSize().testTag("reach").semantics { contentDescription = "A square corner with an arm of 6. The end on the other arm is ${num(x)} away, and a stick from the top would need ${num(long)}." }.stroke(there, onDown = { p -> from[0] = plot.back(p) dot e; from[1] = x; !there }, onMove = { p, _ -> pull(from[1] + (plot.back(p) dot e) - from[0]) })) { val u = d; grain(u); path.trace(plot, listOf(P.O, end, top)); drawPath(path, Color(0xFFFFE9B0).copy(alpha = 0.7f)); drawLine(Color(0xFF9C7B4A), plot.at(P.O), plot.at(e * 13.4), 3 * u)
            for (i in 1..13) { val o = plot.at(e * i.toDouble()); val dn = plot.at(e * i.toDouble() - n * 0.28); drawLine(Color(0xFF9C7B4A), o, dn, 1.6f * u) }; block(Block.into(end, P.O, top, 40 * u / plot.scale.toDouble()).corners.map(plot::at), path, u, true); stick(plot.at(P.O), plot.at(top), Hue.aRim, u, 11f); stick(plot.at(P.O), plot.at(end), Hue.bRim, u, 8f)
            // The stick that is there is always 10 long; what is still missing is dashed.
            val way = (end - top).unit; val tip = top + way * min(c, long); stick(plot.at(top), plot.at(if (long < c) top + way * c else tip), Hue.cRim, u, 9f); if (long > c + 1e-6) drawLine(Color(0xFF7A35C4), plot.at(tip), plot.at(end), 4 * u, pathEffect = dash(u)); beside(set, plot, P.O, top, end, "6", u, Hue.a); beside(set, plot, top, top + way * c, P.O, "10", u, Hue.c); label(set, num(x), plot.at(mix(P.O, end, 0.6) - n * 1.0), u, Hue.b); if (!there) handle(plot.at(end), plot.at(e) - plot.at(P.O), u) } } }

/** The same two trays round other corners: they always hold 25 together, and the third tray does not. */
@Composable
private fun Sway(stage: Stage, onDone: () -> Unit) { val a = 3.0; val b = 4.0; var deg by remember { mutableDoubleStateOf(60.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); var high by remember { mutableDoubleStateOf(60.0) }; var there by remember { mutableStateOf(false) }; val lean = remember { stage.pose().tilt * 30 - 20 }
    fun swing(v: Double) { if (there) return; val t = v.coerceIn(25.0, 150.0); val z = if (high > 100 && (abs(t - 90) < 1.6 || (deg - 90) * (t - 90) < 0)) 90.0 else t; if ((z / 6).toInt() != (deg / 6).toInt()) sounds.note(200 + 2 * z, 40, 0.1f); deg = z; if (z == 90.0 && high > 100) { there = true; sounds.strikes(18.0, 420.0, 520.0); buzz() }; high = max(high, z) }
    val c2 = Trio.across(a, b, deg).let { it * it }; val far = high > 100
    Hall(if (there) "Only here is it true: '9 + 16 = 25'. The corner is 'square'." else if (!far) "The small ones hold '25' together, the big one 'c:${num(c2)}'. Swing the 'a:3' wide 'open'." else "Now find the corner where the big tray holds exactly '25'.", SHED, light = true, high = 138, pad = { Sum("'a:9' + 'b:16' = 25,   big: 'c:${num(c2)}'", light = true); if (there) Go("Try one", onClick = onDone) else Reach { Hold("Close", "Close the corner") { swing(deg - 3) }; Hold("Open", "Open the corner") { swing(deg + 3) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; fun ps(t: Double) = listOf(P.O, P.polar(a, lean + t), P.polar(b, lean))
            fun trays(t: Double): List<List<P>> { val (v, p, q) = ps(t); return listOf(squareOn(v, p, q), squareOn(v, q, p), squareOn(p, q, v)) }; val plot = remember(w, h) { Plot(Rect(12 * d, 12 * d, w - 12 * d, h - 12 * d), Span.of((25..150 step 5).flatMap { trays(it.toDouble()).flatten() })) }; val hold = remember { doubleArrayOf(0.0) }; val now = ps(deg); val ts = trays(deg)
        Canvas(Modifier.fillMaxSize().testTag("sway").semantics { contentDescription = "Three trays round a triangle. The corner between the two small ones is ${if (there) "square" else if (deg < 90) "narrower than square" else "wider than square"}. The big one holds ${num(c2)}." }.stroke(there, onDown = { p -> hold[0] = norm(plot.back(p).dir - lean) - deg; !there && plot.back(p).len > 0.4 }, onMove = { p, _ -> val t = norm(plot.back(p).dir - lean - hold[0]); swing(if (t > 270) 25.0 else t) })) { val u = d; boards(u); val (v, p, q) = now
            path.trace(plot, now); drawPath(path, Color(0xFFFFE9BF).copy(alpha = 0.16f)); tray(plot, ts[2], Side.C, path, u, 1f, sqrt(c2)); tray(plot, ts[1], Side.B, path, u, 1f, b); tray(plot, ts[0], Side.A, path, u, 1f, a); val bl = Block.into(q, v, p, 0.9); block(bl.corners.map(plot::at), path, u, bl.fits)
            label(set, "9", plot.at(centroid(ts[0])), u, Hue.a); label(set, "16", plot.at(centroid(ts[1])), u, Hue.b); label(set, num(c2), plot.at(centroid(ts[2])), u, Hue.c); if (!there) { val o = plot.at(mix(v, p, 1.0)); val e = unit(plot.at(p) - plot.at(v)); handle(o, Offset(-e.y, e.x), u) } } } }

/** Three sticks whose squares do not match. Raise the two shorter ones: do their ends meet? */
@Composable
private fun Meet(stage: Stage, onDone: () -> Unit) { var round by remember { mutableIntStateOf(0) }; key(round) { val (a, b, c) = if (round == 0) Triple(12.0, 18.0, 20.0) else Triple(6.0, 12.0, 20.0); val closes = a + b > c; val ta = if (closes) Trio.corner(a, c, b) else 0.0; val tb = if (closes) Trio.corner(b, c, a) else 0.0; var pa by remember { mutableDoubleStateOf(if (closes) 85.0 else 50.0) }; var pb by remember { mutableDoubleStateOf(if (closes) 20.0 else 40.0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val met = if (closes) pa == ta && pb == tb else pa <= 1.0 && pb <= 1.0; val gap = c - a - b
        fun settle(x: Double, y: Double) { if (met) return; pa = x.coerceIn(0.0, 120.0); pb = y.coerceIn(0.0, 120.0); if (closes && abs(pa - ta) < 5 && abs(pb - tb) < 5) { pa = ta; pb = tb; sounds.strikes(18.0, 420.0, 520.0); buzz() } else if (!closes && pa < 4 && pb < 4) { pa = 0.0; pb = 0.0; sounds.thud(); buzz() } }
        Hall(if (met) (if (closes) "They 'meet'! No match only means that the corner is not 'square'." else "Even lying 'flat' they leave a gap of ${num(gap)}. These three can never close.") else if (closes) "The squares don't match. Bring the ends together: can these still 'close'?" else "And 'a:6', 'b:12' and 'c:20'? Bring the ends as near as they go.", BIRCH, high = 138, pad = { if (met) { Sum(if (closes) "'a:12' + 'b:18' > 'c:20'" else "'a:6' + 'b:12' < 'c:20'"); Go(if (round == 0) "And these?" else "Try one") { if (round == 0) round = 1 else onDone() } } else { Reach { Hold("${num(a)} up", "Raise the ${num(a)}") { settle(pa + 2, pb) }; Hold("${num(a)} down", "Lower the ${num(a)}") { settle(pa - 2, pb) } }; Reach { Hold("${num(b)} up", "Raise the ${num(b)}") { settle(pa, pb + 2) }; Hold("${num(b)} down", "Lower the ${num(b)}") { settle(pa, pb - 2) } } } }) {
            val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val path = remember { Path() }; val plot = remember(w, h) { Plot(Rect(30 * d, 30 * d, w - 30 * d, h - 50 * d), Span(P(0, 0), P(c, max(b * 0.75, 8.0)))) }; val l = P.O; val r = P(c, 0.0); val ea = P.polar(a, pa); val eb = r + P.polar(b, 180 - pb); val mode = remember { intArrayOf(0) }
            Canvas(Modifier.fillMaxSize().testTag("meet").semantics { contentDescription = "A stick of ${num(c)}, with a stick of ${num(a)} hinged at its left end and one of ${num(b)} at its right. " + if (met && closes) "Their ends meet." else "Their ends are apart." }.stroke(round to met, onDown = { p -> mode[0] = if ((plot.at(ea) - p).getDistance() <= (plot.at(eb) - p).getDistance()) 1 else 2; !met }, onMove = { p, _ -> val z = plot.back(p); if (mode[0] == 1) settle(norm(z.dir).let { if (it > 270) 0.0 else it }, pb) else settle(pa, norm(180 - (z - r).dir).let { if (it > 270) 0.0 else it }) })) { val u = d; grain(u)
                if (met && closes) { path.trace(plot, listOf(l, r, ea)); drawPath(path, Color(0xFFFFE9B0)); val f = Block.into(l, ea, r, 34 * u / plot.scale.toDouble()); block(f.corners.map(plot::at), path, u, f.fits) } else for ((v, t) in listOf(l to a, r to b)) drawCircle(Color(0xFFB08A50).copy(alpha = 0.35f), plot.px(t), plot.at(v), style = Stroke(1.6f * u, pathEffect = dash(u)))
                stick(plot.at(l), plot.at(r), Hue.cRim, u, 10f); stick(plot.at(l), plot.at(ea), Hue.aRim, u, 10f); stick(plot.at(r), plot.at(eb), Hue.bRim, u, 10f); pin(plot.at(l), u); pin(plot.at(r), u); label(set, num(c), plot.at(P(c / 2, 0.0)) + Offset(0f, 24 * u), u, Hue.c); label(set, num(a), plot.at(ea * 0.5) + Offset(-18 * u, -18 * u), u, Hue.a); label(set, num(b), plot.at(mix(r, eb, 0.5)) + Offset(18 * u, -18 * u), u, Hue.b)
                if (!met) for ((o, t) in listOf(ea to pa, eb to 180 - pb)) { val f = P.polar(1.0, t + 90); handle(plot.at(o), Offset(f.x.toFloat(), -f.y.toFloat()), u) } } } } }
