package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Judged
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import kotlin.math.abs
import kotlin.math.roundToInt

// "It had no choice": why two corners are enough, put in order and done by hand; then why a thread that faces the same way cuts off the same shape.

private val MINT = Color(0xFF7FE3C4); private val ROSE = Color(0xFFFF9C86)

@Composable
internal fun NoChoiceWay(stage: Stage) { if (stage.depth >= 4) Linked(stage) else Ordered(stage) }

/** A triangle in thin light. */
private fun DrawScope.lit(path: Path, plot: Plot, ps: List<P>, color: Color, fill: Float = 0.14f, w: Float = 3f) { path.again(ps.size, true) { plot.at(ps[it]) }; drawPath(path, color.copy(alpha = fill)); for (i in ps.indices) { val a = plot.at(ps[i]); val b = plot.at(ps[(i + 1) % ps.size]); drawLine(color.copy(alpha = 0.25f), a, b, (w * 2.6f).dp.toPx()); drawLine(color, a, b, w.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round); plot.ink.line(a, b, w.dp.toPx()) } }

internal val CHAIN = listOf("Grow the small one until AB\u00A0=\u00A0DE.", "Growing keeps every corner.", "Lay it on. Both lines now match.", "Two lines cross only once. So the third corner is there too.")
/** Why card [i] can not come yet when [step] steps are done. */
private fun early(i: Int, step: Int) = "Not yet: " + when (i) { 1 -> "nothing has grown."; 2 -> if (step == 0) "its base AB is still too short." else "growing might have changed its corners."; else -> "the two triangles do not lie on each other." }

@Composable
private fun Ordered(stage: Stage) { val t = Hue.slate; val sounds = LocalSounds.current; val buzz = rememberBuzzed(); val names = rememberNames(); val path = remember { Path() }; val big = remember { val raw = triangle(50.0, 60.0, 10.0); raw.map(stage.sits(raw, 0.0)) }; val k0 = 0.55; val order = remember { listOf(0, 1, 2, 3).shuffled(stage.rng).let { if (it == listOf(0, 1, 2, 3)) it.reversed() else it } }
    var step by remember { mutableIntStateOf(0) }; var act by remember { mutableStateOf(false) }; var wrong by remember { mutableStateOf<Int?>(null) }; var k by remember { mutableDoubleStateOf(k0) }; val lay = rememberEase(0.0, stage.still); var tug by remember { mutableStateOf<P?>(null) }; var seen by remember { mutableIntStateOf(0) }; val back = rememberEase(1.0, stage.still); var part by remember { mutableStateOf("ORDER") }
    if (part == "ASK") { val q = remember { Make.showing(Bug.ONE, stage.rng, stage.world) }; AskView(stage, q, Hue.mist) { stage.done(Keepsake("Fix two corners and one side, and the third corner has 'no choice'. So two equal corners make the same shape.", "∠A = ∠D, ∠B = ∠E, so △ABC ~ △DEF", "50° and 60° leave only 70°.")) }; return }
    if (part == "BREAK") { BreakIt(stage) { part = "ASK" }; return }
    fun next() { act = false; wrong = null; step++; sounds.good() }
    val say = if (act) when (step) { 0 -> "Pull corner B until AB is as long as DE."; 1 -> "Tap the two marked corners. Did growing 'change' them?"; 2 -> "Now lay the grown one on the other."; else -> if (seen < 1) "Try to pull its top somewhere else." else "It 'springs back'. The two lines cross here and nowhere else." }
        else if (step == 4) "That is the whole proof: two equal corners, and the third 'had no choice'." else wrong?.let { early(it, step) } ?: if (step == 0) "Why are 'two' equal corners enough? Tap the step that must come 'first'." else "Good. What comes next?"
    Place(t, say, if (act && step == 1 && seen > 0) "Still ${if (seen == 1) "50°" else "60°"}. And the other?" else "", low = 230, pad = {
        if (step == 4) Go(t, "Now try to break it") { part = "BREAK" }
        else if (act) when (step) { 0 -> Line { Key("Smaller", Icon.LESS, k > k0) { k = (k - 0.05).coerceAtLeast(k0) }; Plate("× ${one(k / k0)}"); Key("Bigger", Icon.MORE, k < 1) { k = (k + 0.05).coerceAtMost(1.0); buzz(); if (k > 0.985) { k = 1.0; next() } } }; 2 -> Go(t, "Lay it on", !lay.busy) { lay.go(1.0, 1100) { next() } }; 3 -> if (seen >= 1) Go(t, "Next") { next() } else Go(t, "Pull it") { tug = P(0.0, 1.0); seen = 1; back.set(0.0); back.go(1.0, 700) { tug = null } }; else -> {} }
        else for (i in order) if (i >= step) Card(CHAIN[i], size = 16) { if (i == step) { act = true; wrong = null; seen = 0; sounds.pop() } else { wrong = i; sounds.thud() } } }) { area -> val dens = LocalDensity.current; val small = big.map { it * k }; val both = remember(area) { sideBySide(big, big, area, 26 * dens.density) }; val plot = both.plot; val shift = both.a[0] - big[0]; val rest = small.map { it + shift + (big[0] * (1 - k)) }; val move = both.b[0] - both.a[0]; val now = rest.map { it + move * lay.v }
        val pull = tug?.let { t0 -> val u = (both.b[2] - (both.b[0] + both.b[1]) / 2.0).unit; u.left * (2.2 * (1 - back.v)) * (if (t0.y > 0) 1.0 else -1.0) } ?: P.O; val top = now[2] + pull
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two triangles, ABC and DEF, both with corners of 50° and 60°"; shows(Seen(if (act) "ACT$step" else "ORDER", plot::at, now, k)) }.fingerFor(step to act, { act && (step == 0 || step == 2 || step == 3) }, { o, by -> when (step) { 0 -> { val u = both.a[1] - both.a[0]; val v = plot.back(o) - now[0]; val to = ((v dot u) / (u dot u)).coerceIn(k0, 1.0); if (abs(to - k) > 0.004) k = to; if (k > 0.975) { k = 1.0; next() } }; 2 -> { val u = plot.at(both.b[0]) - plot.at(both.a[0]); lay.set((lay.v + (by.x * u.x + by.y * u.y) / u.getDistanceSquared()).coerceIn(0.0, 1.0)); if (lay.v > 0.95) { lay.set(1.0); next() } }; else -> {} } }, { _, _ -> if (act && step == 3) { tug = P(0.0, 1.0); seen = 1; back.set(0.0); back.go(1.0, 700) { tug = null } } })) { plot.ink.clear()
            lit(path, plot, both.b, MINT, 0.10f); lit(path, plot, listOf(now[0], now[1], top), ROSE, 0.16f); if (step >= 3 || lay.v == 1.0) { val u = (both.b[2] - both.b[0]).unit; val v = (both.b[2] - both.b[1]).unit; for ((p, w) in listOf(both.b[0] to u, both.b[1] to v)) dashed(plot.at(p), plot.at(p + w * 13.0), t.ink.copy(alpha = 0.5f), 1.5f) }
            corner(plot, both.b[1], both.b[0], both.b[2], Hue.LIT[0], 1); corner(plot, both.b[0], both.b[1], both.b[2], Hue.LIT[1], 2); if (lay.v < 1) { corner(plot, now[1], now[0], now[2], Hue.LIT[0], 1); corner(plot, now[0], now[1], now[2], Hue.LIT[1], 2) }
            val tags = arrayListOf<Tag>(); for ((i, n) in listOf("D", "E", "F").withIndex()) tags += if (i == 2 && act && step == 3) { val o = (both.b[2] - centroid(both.b)).unit; near(n, both.b[2] + o * plot.steps(20.dp.toPx()), o.dir, MINT, 19f) } else name(n, both.b[i], MINT); if (lay.v == 0.0) for ((i, n) in listOf("A", "B", "C").withIndex()) if (!(act && step == 0 && i == 1)) tags += name(n, now[i], ROSE); names(plot, names, tags, t.mid); if (act && step == 0) grab(plot.at(now[1]), plot.at(now[1]) - plot.at(now[0]), Hue.gold); if (act && step == 1) for (i in 0..1) if (seen and (1 shl i) == 0) ringOn(plot.at(now[i]), 20f); if (act && step == 3 && tug == null) grab(plot.at(top), null, Hue.gold) }
        if (act && step == 1) for (i in 0..1) org.navgurukul.geometry.kit.Spot(if (i == 0) "Corner A" else "Corner B", plot.at(now[i]), 56.dp) { if (seen and (1 shl i) == 0) { seen = seen or (1 shl i); sounds.pop(); if (seen == 3) next() } }
        if (act && step == 0) QuietSpot("Corner B", plot.at(now[1])) {} } }
@Composable private fun rememberBuzzed() = org.navgurukul.geometry.kit.rememberBuzz()

/** Only one corner is fixed: the other line swings, and the shape with it. */
@Composable
private fun BreakIt(stage: Stage, onNext: () -> Unit) { val t = Hue.slate; val buzz = rememberBuzzed(); val names = rememberNames(); val path = remember { Path() }; val sit = remember { Sit(stage.sits(listOf(P.O, P(10.0, 0.0), P.polar(17.0, 50.0)), 0.0)) }; var free by remember { mutableDoubleStateOf(Free50.FROM) }; val seen = remember { mutableStateListOf(Free50.FROM) }; val enough = seen.size >= 3
    fun put(v: Double) { free = v.coerceIn(Free50.LEAST, Free50.MOST); if (Free50.isNew(free, seen)) { seen += free; buzz() } }
    Place(t, if (enough) "One corner stays 50°, and yet no two of these have the same shape. 'One' is not enough; two leave no choice." else "Now fix only 'one' corner, 50°. Swing the other line: must the shape stay?", if (!enough && Free50.isOldFlipped(free, seen)) "You had this one: it is only 'flipped'." else "", pad = {
        Line { Key("Close the corner", Icon.ANTI, free > Free50.LEAST + 0.5) { put(free - 5) }; Plate("50°, ${free.roundToInt()}°"); Key("Open the corner", Icon.CLOCK, free < Free50.MOST - 0.5) { put(free + 5) } }; if (enough) Go(t, "Next", onTap = onNext) }) { area -> val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(P.O, P(10.0, 0.0), P.polar(17.5, 50.0)).map(sit::at), Rect(Offset.Zero, area), 34 * dens.density) }; val o = sit.at(P.O); val base = sit.at(P(10.0, 0.0)); val apex = sit.at(Free50.far(free))
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle with one corner of 50° and another of ${free.roundToInt()}°"; shows(Seen("BREAK", plot::at, apex, free)) }.fingerFor(Unit, { true }, { at, _ -> val v = sit.back(plot.back(at)) - P(10.0, 0.0); if (v.len > 0.5) put((180 - v.dir + 360) % 360) })) { plot.ink.clear(); for (f in seen) drawLine(ROSE.copy(alpha = 0.4f), plot.at(base), plot.at(sit.at(Free50.far(f))), 1.5f.dp.toPx())
            val ps = listOf(o, base, apex); drawLine(MINT.copy(alpha = 0.4f), plot.at(o), plot.at(sit.at(P.polar(17.5, 50.0))), 2.dp.toPx()); lit(path, plot, ps, MINT); drawLine(ROSE, plot.at(base), plot.at(apex), 4.dp.toPx()); corner(plot, base, o, apex, Hue.LIT[0], 1); corner(plot, o, base, apex, Hue.LIT[1], 2); names(plot, names, inCorner("50°", base, o, apex, color = t.ink), inCorner("${free.roundToInt()}°", o, base, apex, color = t.ink), paper = t.mid); grab(plot.at(mix(base, apex, 0.7)), (plot.at(apex) - plot.at(base)).let { Offset(-it.y, it.x) }, ROSE) } } }

// ------------------------------------------------------------------------------------------------ depth 4: PQ ∥ BC

/** What is claimed, one after the other, the reason that carries it, and reasons that do not. Each pick is judged by [Reasoner], not by this list. */
internal class Claim4(val fact: String, val say: String, val reason: Reason, val from: List<String>, val others: List<Reason>)
private fun said(text: String) = Fact.read(text)!!
internal object Links { val figure: Figure by lazy { Figure().free("A", 3.4, 7.0).free("B", 0, 0).free("C", 9, 0).let { f -> val a = f["A"]; val k = 0.6; f.free("P", mix(a, f["B"], k).x, mix(a, f["B"], k).y).free("Q", mix(a, f["C"], k).x, mix(a, f["C"], k).y) } }
    val GIVEN = listOf("A-P-B", "A-Q-C", "PQ ∥ BC").map(::said)
    val STEPS = listOf(Claim4("∠APQ = ∠ABC", "PQ ∥ BC is told. Why is '∠APQ' as big as '∠ABC'?", Reason.CORRESPONDING, listOf("PQ ∥ BC", "A-P-B"), listOf(Reason.LOOKS, Reason.ACROSS)), Claim4("∠PAQ = ∠BAC", "Why is '∠PAQ' as big as '∠BAC'?", Reason.SHARED, listOf("A-P-B", "A-Q-C"), listOf(Reason.LOOKS, Reason.ACROSS)), Claim4("△APQ ~ △ABC", "So why do △APQ and △ABC have the 'same shape'?", Reason.AA, listOf("∠APQ = ∠ABC", "∠PAQ = ∠BAC"), listOf(Reason.LOOKS, Reason.SSS)))
    fun judge(i: Int, r: Reason): Boolean { val c = STEPS[i]; val given = GIVEN + (if (i == 2) c.from.map(::said) else emptyList()); return Reasoner(given, figure).check(said(c.fact), r, c.from.map(::said)) is Judged.Right } }

@Composable
private fun Linked(stage: Stage) { val t = Hue.slate; val sounds = LocalSounds.current; val names = rememberNames(); val path = remember { Path() }; val m = remember { stage.sits(listOf("A", "B", "C").map { Links.figure[it] }, 0.0) }; var step by remember { mutableIntStateOf(0) }; var pick by remember { mutableStateOf<Reason?>(null) }; var bad by remember { mutableStateOf<Reason?>(null) }; var why by remember { mutableStateOf(false) }; var slip by remember { mutableDoubleStateOf(0.0) }; var part by remember { mutableStateOf("LINK") }; val cards = remember { Links.STEPS.map { (it.others + it.reason).shuffled(stage.rng) } }
    LaunchedEffect(pick) { val p = pick ?: return@LaunchedEffect; val ok = withContext(Dispatchers.Default) { Links.judge(step, p) }; if (ok) { why = true; bad = null; sounds.good() } else { bad = p; sounds.thud() }; pick = null }
    if (part == "ASK") { val q = remember { Make.showing(Bug.LINE, stage.rng, stage.world) }; AskView(stage, q, Hue.mist) { stage.done(Keepsake("A line across a triangle that 'faces the same way' as a side cuts off the same shape. It must be told, or proved, that it does.", "PQ ∥ BC, so △APQ ~ △ABC, so AP/AB = AQ/AC = PQ/BC", "Without ∥, Q may slide, and nothing is sure.")) }; return }
    val q0 = 0.6; val f = Links.figure; val a = m(f["A"]); val b = m(f["B"]); val c = m(f["C"]); val p = m(f["P"]); val q = mix(a, c, q0 + slip); val at = angle(a, p, q); val same = abs(slip) < 0.005; val ratio = one2(q0 + slip); val say = if (part == "DROP") (if (abs(slip) < 0.12) "Now nobody says '∥'. Slide Q along AC: does AQ/AC stay 0.6?" else "AP/AB is still 0.6, but AQ/AC is $ratio. Without '∥' the shape is not sure.") else if (step == 3) "Two corners each, so the 'same shape', and one number does every side: AP/AB = AQ/AC = PQ/BC." else if (why) when (step) { 0 -> "Yes. One line, BA, crosses two that face the same way: 'corresponding' corners."; 1 -> "Yes. It is one and the 'same corner', in both triangles."; else -> "Yes. 'Two' corners are enough: the third has no choice." } else bad?.let { if (it == Reason.LOOKS) "How it 'looks' proves nothing. The drawing may be off by a hair." else "That reason does not carry this one. Look at where the two corners are." } ?: Links.STEPS[step].say
    Place(t, say, low = 230, pad = {
        if (part == "DROP") { Line { Key("Q towards A", Icon.LESS, slip > -0.3) { slip = (slip - 0.04).coerceAtLeast(-0.3) }; Plate("AQ/AC = $ratio"); Key("Q towards C", Icon.MORE, slip < 0.36) { slip = (slip + 0.04).coerceAtMost(0.36) } }; if (abs(slip) >= 0.12) Go(t, "Next") { part = "ASK" } }
        else if (step == 3) Go(t, "Take the ∥ away") { part = "DROP" } else if (why) Go(t, "Next") { why = false; step++ } else for (r in cards[step]) Card(PLAIN.getValue(r), size = 16, on = pick == null) { pick = r } }) { area -> val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(a, b, c), Rect(Offset.Zero, area), 40 * dens.density) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Triangle ABC with P on AB and Q on AC"; shows(Seen(part, plot::at, listOf(a, c, q), slip)) }.fingerFor(part, { part == "DROP" }, { o, _ -> val u = c - a; slip = (((plot.back(o) - a) dot u) / (u dot u) - q0).coerceIn(-0.3, 0.36) })) { plot.ink.clear(); lit(path, plot, listOf(a, b, c), MINT, 0.08f); lit(path, plot, listOf(a, p, q), ROSE, 0.16f)
            if (part == "LINK") { arrows(plot, p, q, 1, Hue.gold, at = 0.42); arrows(plot, b, c, 1, Hue.gold, at = 0.42) } else if (!same) dashed(plot.at(p), plot.at(mix(a, c, q0)), Hue.gold.copy(alpha = 0.7f)); if (step == 0 || step >= 2) { corner(plot, a, p, q, Hue.LIT[1], 2); corner(plot, a, b, c, Hue.LIT[1], 2) }; if (step >= 1) corner(plot, b, a, c, Hue.LIT[0], 1, size = if (step == 1) 34.dp else null)
            names(plot, names, listOf(name("A", a, t.ink), name("B", b, t.ink), name("C", c, t.ink), name("P", p, t.ink), if (part == "DROP") { val o = (q - centroid(listOf(a, b, c))).unit; near("Q", q + o * plot.steps(20.dp.toPx()), o.dir, t.ink, 19f) } else name("Q", q, t.ink)), t.mid); if (part == "DROP") grab(plot.at(q), plot.at(c) - plot.at(a)) }
        if (part == "DROP") QuietSpot("Q", plot.at(q)) {} } }
/** The reasons in words that fit on a card. */
internal val PLAIN = mapOf(Reason.CORRESPONDING to "One line crosses two ∥ lines", Reason.LOOKS to "They look the same", Reason.ACROSS to "They lie across a crossing", Reason.SHARED to "It is the same corner", Reason.AA to "Two corners of one equal two of the other", Reason.SSS to "All three sides are equal")
