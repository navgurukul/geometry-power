package org.navgurukul.geometry.g30

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.abs
import kotlin.math.min

/** A button for a screen with paper on it: a stray touch does nothing, holding for a second does. A screen reader presses it at once. */
@Composable internal fun Hold(text: String, onDone: () -> Unit) { var down by remember { mutableStateOf(false) }; var full by remember { mutableFloatStateOf(0f) }; val buzz = rememberBuzz(); val shape = CutCornerShape(9.dp)
    rememberFrames(on = down || full > 0f) { dt -> val was = full; full = (full + if (down) dt / 0.8f else -dt * 3).coerceIn(0f, 1f); if (was < 1f && full >= 1f) { down = false; full = 0f; buzz(); onDone() } }
    Box(Modifier.heightIn(min = 54.dp).background(Color(0xFF8C5A56), shape).drawBehind { drawRect(Hue.go, size = Size(size.width * full, size.height)) }.border(2.dp, Hue.brassPale, shape).semantics { contentDescription = text; onClick { onDone(); true } }.testTag("hold").finger({ down = true; true }, onUp = { _, _ -> down = false }).padding(horizontal = 20.dp, vertical = 12.dp), Alignment.Center) { T(text, display(19.sp, Color.White)) } }

private const val WIDE = 200.0
/** "Put paper on your phone": the screen is a light-table for real paper, and folding is the judge. Without paper, a strip on the screen folds under the finger. */
@Composable internal fun LightTable(stage: Stage) { var way by remember { mutableIntStateOf(0) }; val corner = stage.depth >= 3; val tilt = remember { posed(stage, Make.gap(WIDE)).by }; var keep by remember { mutableStateOf<Keepsake?>(null) }
    val q = remember { when (stage.depth) { 1 -> Make.arc(stage.rng, short = true, crowded = false); 2 -> Make.cut(stage.rng, equal = false, words = false); else -> Make.of(stage.rng, Make.HOLDS, stage.world, 0.5, Bug.FAR) } }; val k = keep
    // Marks in dp from the middle, so that they are as far apart on every phone.
    val marks = remember { if (!corner) mapOf("A" to P.polar(WIDE / 2, tilt + 180), "B" to P.polar(WIDE / 2, tilt)) else { val o = P.polar(92.0, tilt + 180); mapOf("O" to o, "X" to o + P.polar(196.0, tilt - 24), "Y" to o + P.polar(124.0, tilt + 30)) } }
    when { k != null -> Question(stage, q, "Finish") { _, _ -> stage.done(k) }
        way == 0 -> Place(if (corner) "'Halve' a real corner, on real paper." else "Your phone is now a 'light-table'.", "Have you thin paper and a pencil?", pad = { Reach { Pick("Not now") { way = 2 }; Go("Yes, here") { way = 1 } } }) { Glass(marks, lit = 0f) }
        way == 1 -> OnPaper(stage, marks, corner) { keep = it }
        else -> Strip(stage, marks, corner) { keep = it } } }

/** The lit glass with its marks. [lit]: how far the true line has come up. */
@Composable private fun Glass(marks: Map<String, P>, lit: Float, says: String = "Marks to copy: ${both(marks.keys)}", over: androidx.compose.ui.graphics.drawscope.DrawScope.(Plot) -> Unit = {}) { val names = rememberNames(); val glow = remember { listOf(Color.White, Color(0xFFFFF3CF), Color(0xFFFFDF98)) }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = says }) { val d = density; val r = paperRect(); drawRoundRect(Hue.brassDark, r.topLeft - Offset(3 * d, 3 * d), Size(r.width + 6 * d, r.height + 6 * d), CornerRadius(9 * d)); drawRoundRect(Brush.radialGradient(glow, r.center, r.height * 0.72f), r.topLeft, r.size, CornerRadius(6 * d))
        val plot = glass(size, d); plot.ink.clear(); val o = marks["O"]; if (o != null) for (n in listOf("X", "Y")) side(plot, o, marks.getValue(n), Hue.ink, 3.dp)
        if (lit > 0f) { val (a, b) = truth(marks); val c = (a + b) / 2.0; run(plot, c + (a - c) * 1.0, c + (b - c) * 1.0, r, Hue.lath.copy(alpha = lit), 4.dp, by = lit) }
        over(plot); for (p in marks.values) mark(plot, p, ground = Color.White); names(plot, names, marks.map { (n, p) -> name(n, p, Hue.ink, 22f) }, paper = Color(0xFFFFF6DC)) } }
private fun glass(size: Size, dp: Float): Plot { val r = paperRect(size, dp); val s = min(r.width, r.height); val k = min(1f, s / (232f * dp)) * dp; val half = P(s / k / 2.0, s / k / 2.0); return Plot(androidx.compose.ui.geometry.Rect(r.center - Offset(s / 2, s / 2), Size(s, s)), Span(P(0, 0) - half, half)) }
/** Two places on the line that halves the gap, or the corner. */
private fun truth(m: Map<String, P>): Pair<P, P> { val o = m["O"]; if (o == null) { val a = m.getValue("A"); val b = m.getValue("B"); val c = mid(a, b); val u = (b - a).unit.left * 90.0; return c - u to c + u }; val u = ((m.getValue("X") - o).unit + (m.getValue("Y") - o).unit).unit; return o to o + u * 160.0 }

@Composable private fun OnPaper(stage: Stage, marks: Map<String, P>, corner: Boolean, end: (Keepsake) -> Unit) { var i by remember { mutableIntStateOf(0) }; var fit by remember { mutableStateOf<String?>(null) }; var at by remember { mutableStateOf<P?>(null) }; val first = stage.depth == 1; val sounds = LocalSounds.current
    val steps = if (first) listOf("Lay thin paper on the glass, and copy 'both marks'." to "Stray touches do nothing now.", "Lift it 'off' the phone, and fold it so that the two marks touch." to "Press the fold flat, then open it.")
        else listOf((if (corner) "Lay thin paper on the glass, and copy O and 'both arms'." else "Lay thin paper on the glass, and copy 'both marks'.") to "Stray touches do nothing now.", "Lift the paper 'off' the phone before you take anything sharp." to "No compass: two holes in a strip of card.",
            (if (corner) "Swing from O across both arms, then 'one' opening from those two marks." else "Swing the 'same' opening from both marks: more than half the gap.") to if (corner) "Then rule a 'line' from O to the crossing." else "Then rule the 'line' through the crossings.")
    val checking = i == steps.size; val lit by rememberRun(if (i >= steps.size) 1 else null, stage.still, 1200)
    val (a, b) = truth(marks)
    val say = if (i < steps.size) steps[i].first else if (checking) (if (first) "Lay it back on the marks. Does your 'fold' lie on this line?" else "Lay it back on the marks. Does your 'line' lie on this one?") else when (fit) { "It misses" -> "Tap the true line anywhere: each place is 'fair'."; else -> "Tap this line anywhere: each place is 'fair'." }
    Place(say, if (i < steps.size) steps[i].second else if (checking) "" else if (at == null) (when (fit) { "It does" -> ""; "Nearly" -> "A pencil line has some width too."; else -> if (first) "Your marks did not quite touch." else "An 'opening' slipped, or a pin." }) else if (corner) "Square-on to each arm, it is equally far." else "The two gaps are 'one opening'.", pad = { when { i < steps.size -> Hold(if (i == 0) "Hold when copied" else "Hold when done") { i++ }; checking -> Reach { for (t in listOf("It does", "Nearly", "It misses")) Pick(t) { fit = t; i++; if (t != "It misses") sounds.good() } }
        else -> Go("Go on", at != null) { val how = if (first) "Folded" else "Drawn"; end(Keepsake(if (corner) "Two marks one opening from O, then a place fair to both: that line halves the corner." else if (first) "Fold so that two marks touch: the fold is fair to both of them, everywhere." else "Equal swings from two marks: the line through the crossings halves the gap, square-on.", if (corner) "∠XOR = ∠ROY" else "AC = BC,  AM = MB", when (fit) { "It does" -> "$how on your own paper, and it lay on the true line."; "Nearly" -> "$how on your own paper, a pencil's width from the true line."; else -> "Your paper missed the true line, so you saw where it goes." })) } } }) {
        val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { glass(size, dp) }; val free = i > steps.size; val span = (b - a).len; val u = (b - a).unit
        fun put(p: P) { val f = foot(p, a, b); val v = ((f - a) dot u).coerceIn(if (corner) 0.3 * span else -0.1 * span, 1.1 * span); at = a + u * v }
        Box(Modifier.fillMaxSize().testTag("glass").finger({ free }, { o, _ -> put(plot.back(o)) }, { o, _ -> put(plot.back(o)) })) {
            Glass(marks, lit) { p -> at?.let { c -> val (m, n) = if (corner) marks.getValue("O").let { o -> foot(c, o, marks.getValue("X")) to foot(c, o, marks.getValue("Y")) } else marks.getValue("A") to marks.getValue("B"); side(p, c, m, Hue.one, 3.dp); side(p, c, n, Hue.two, 3.dp); equalTick(p, c, m, 1, Hue.ink); equalTick(p, c, n, 1, Hue.ink); found(p, c, ground = Color.White) } }
            if (free) for ((k, t) in listOf(0.35, 0.6, 0.95).withIndex()) QuietSpot("Place ${k + 1} on the line", plot.at(a + u * (span * t)), 40.dp) { put(a + u * (span * t)) } } } }

/** A strip of paper on the screen. A goes where the finger takes it, and the paper folds itself halfway between. */
@Composable private fun Strip(stage: Stage, marks: Map<String, P>, corner: Boolean, end: (Keepsake) -> Unit) { val from = if (corner) "X" else "A"; val to = if (corner) "Y" else "B"; val p0 = marks.getValue(from); val p1 = marks.getValue(to); val o = marks["O"]; var at by remember { mutableStateOf(p0) }; var part by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val swing by rememberRun(if (part == 1) 1 else null, stage.still, 1600)
    val goal = if (o == null) p1 else o + (p1 - o).unit * (p0 far o); val home = at.near(goal, 1e-6)
    fun go(p: P) { val was = home; val q = if (o == null) p else o + (p - o).unit * (p0 far o); at = if ((q far goal) < 13) goal else if ((q far p0) < 4) p0 else q; if (home && !was) { buzz(); sounds.good() } }
    fun crease(): Pair<P, P>? = if (at.near(p0, 1e-6)) null else if (o != null) o to mid(p0, at) else { val c = mid(p0, at); c to c + (at - p0).left.unit * 50.0 }
    val say = if (part == 0) (if (!home && crease() != null) (if (corner) "Go on, until one arm lies 'on' the other." else "Go on, until A lies 'on' B.") else if (!home) (if (corner) "No matter. Take X over, and fold one arm 'onto' the other." else "No matter: here is a strip. Take A over and fold it 'onto' B.") else if (corner) "The arms lie together. The 'fold' halves the corner." else "A lies on B. The 'fold' halves the gap, square-on.") else if (corner) "Two fair marks, one opening from both: the arcs cross 'on the fold'." else "One opening from A and from B: the arcs cross 'on the fold'."
    Place(say, if (part == 0 && !home && crease() != null) "The fold always lies halfway between." else "", pad = { Reach { if (part == 0) { if (!home) Pick("A bit further", tight = true) { val n = min(1.0, ((at far p0) / (goal far p0)) + 0.25); go(if (o == null) p0 + (goal - p0) * n else o + P.polar(p0 far o, (p0 - o).dir + short((goal - o).dir - (p0 - o).dir) * n)) }; Go("Open it, and swing", home) { part = 1 } } else Go("Go on") { end(Keepsake(if (corner) "The fold that lays one arm on the other halves the corner. Arcs find the same line." else "The fold that lays A on B is fair to both. Equal swings find the same line.", if (corner) "∠XOR = ∠ROY" else "AC = BC,  AM = MB", "First folded, then swung: both gave one line.")) } } }) {
        val dp = LocalDensity.current.density; val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val plot = remember(size, dp) { glass(size, dp) }; val names = rememberNames(); val grab = remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().testTag("strip").fingerFor(part, { f -> grab.value = plot.at(at) - f; part == 0 && grab.value.getDistance() < 54 * dp }, { f, _ -> go(plot.back(f + grab.value)) })) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = if (home) "The paper, folded so that $from lies on $to" else "A strip of paper with ${both(marks.keys)}" }) { plot.ink.clear(); val r = paperRect(); paper(r); if (o != null) for (n in listOf("X", "Y")) side(plot, o, marks.getValue(n), Hue.ink, 3.dp) else side(plot, p0, p1, Hue.ink, 2.4.dp, dash = true)
                val c = crease(); val (a, b) = truth(marks)
                if (part == 1) { run(plot, a, b, r, Hue.lath.copy(alpha = 0.8f), 2.4.dp, dash = true)
                    if (o == null) for ((m, col) in listOf(p0 to Hue.one, p1 to Hue.two)) { val x = b; val rad = m far x; val (s, _) = sweepOf(m, x, a); val dir = ((a + b) / 2.0 - m).dir; val h = abs(short(s - dir)) + 16; swung(plot, Circle(m, rad), dir - h, 2 * h * part(swing, 0f, 0.9f), col) }
                    else { val s = 78.0; val f1 = o + (p0 - o).unit * s; val f2 = o + (p1 - o).unit * s; val d0 = (p0 - o).dir; swung(plot, Circle(o, s), d0 - 14, (short((p1 - o).dir - d0) + 28) * part(swing, 0f, 0.4f), Hue.ink); val x = o + (b - a).unit * 142.0; if (swing > 0.4f) for ((m, col) in listOf(f1 to Hue.one, f2 to Hue.two)) swung(plot, Circle(m, m far x), (x - m).dir - 20, 40.0 * part(swing, 0.4f, 0.95f), col); found(plot, f1); found(plot, f2); if (swing > 0.9f) found(plot, x) }
                    if (o == null && swing > 0.85f) { found(plot, a); found(plot, b) } }
                for (p in marks.values) mark(plot, p)
                if (part == 0 && c != null) folded(plot, r, c.first, c.second, p0, 1f) { val (x, y) = c; run(plot, x, y, r, Hue.lath, 3.dp); if (o != null) side(plot, o, at, Hue.one, 3.dp) else side(plot, at, mid(p0, at) + (p1 - p0) * 0.0, Hue.one.copy(alpha = 0.6f), 2.4.dp, dash = true); mark(plot, flip(p0, x, y), Hue.one, ground = Hue.paperBack) }
                if (part == 0) drawCircle(Hue.one.copy(alpha = 0.6f), 22 * dp, plot.at(at), style = Stroke(2 * dp))
                names(plot, names, marks.filter { part == 1 || it.key != from || c == null }.map { (n, p) -> name(n, p, Hue.ink, 21f) } + if (part == 0 && c != null) listOf(name(from, at, Hue.one, 21f, "moved")) else emptyList(), paper = Hue.paper) } } } }
