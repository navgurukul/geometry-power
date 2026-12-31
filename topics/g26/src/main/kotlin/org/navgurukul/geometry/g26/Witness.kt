package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.log10
import kotlin.math.floor
import org.navgurukul.geometry.kit.display
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Which box do you believe? The same mat is laid straight twice: once as ropes, once as slices. Each witness has a weak spot, and Ella puts her finger on it:
// the learner answers her with the mat itself, by putting the slices back, by laying the rope's extra where it is short, and by cutting finer than any gap she names.

private enum class Court { OPEN, STACK, TOP, SLICES, DIAL, OFF, BEND, ROPES, END, ASK }
private val COURT = down(Color(0xFFEFF4F7), Color(0xFFDCE7EE), Color(0xFFBFD0DC))

/** The rope that is looked at closely: half of the mat's second ring, so many cm along its middle. Whatever the rope, half a turn takes the same 16 cm from its outside. */
internal val CLOSE = Mat.long(2)
/** The length of a thread of that rope, [aside] cm further out than its middle line, while the rope is bent through [bend] degrees: straight, all are alike. */
internal fun threadOf(aside: Double, bend: Double = 180.0) = CLOSE + aside * bend * PI / 180
/** How far the crusts stand out, in words, for a mat that reaches 50 cm. */
internal fun bump(cm: Double) = if (cm >= 1) "${nice(cm)} cm" else (cm * 10).let { mm -> "${nice(mm, if (mm < 0.2) 2 else 1)} mm" }
/** What all the bumps of a stack hold together: the round, less its straight-sided box. */
internal fun inBumps(s: Stack) = PI * s.r * s.r - s.long * s.high
internal fun inBumps(n: Int) = inBumps(Stack(50.0, n))
/** 783, 12.6, 0.79, 0.0031: two figures of whatever is small. */
internal fun figures(v: Double) = nice(v, if (v >= 20) 0 else if (v >= 1) 1 else 1 - floor(log10(v)).toInt())
/** The gap Ella names when she can no longer tell the difference, in cm². */
internal const val ELLAS = 0.01
/** The fewest times every one of [n] slices must be cut in half until all the bumps hold less than [gap]. */
internal fun cutsFor(gap: Double, n: Int = 256) = generateSequence(0) { it + 1 }.first { inBumps(n shl it) < gap }
private const val MOST = 6

/** What the learner has done with the mat to answer Ella. */
private class Proof { var shaved by mutableStateOf(false); var fold by mutableFloatStateOf(0f); var goal by mutableFloatStateOf(0f)
    /** For each loose corner of the rope: the gap it lies in, or -1. */
    val into = mutableStateListOf(-1, -1); var onTop by mutableStateOf(false); val back get() = goal == 1f && fold > 0.99f; val full get() = into.none { it < 0 } }

@Composable
internal fun WitnessWay(stage: Stage) { val deep = stage.depth >= 4; val order = remember { if (deep) listOf(Court.STACK, Court.SLICES, Court.DIAL, Court.OFF, Court.BEND, Court.ROPES, Court.ASK) else listOf(Court.OPEN, Court.STACK, Court.TOP, Court.SLICES, Court.DIAL, Court.BEND, Court.ROPES, Court.END, Court.ASK) }
    var at by remember { mutableIntStateOf(0) }; val now = order[at]; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val flown = remember { mutableStateListOf(false, false, false, false) }; var given by remember { mutableStateOf("") }; var first by remember { mutableStateOf("") }; var gap by remember { mutableIntStateOf(-1) }; var n by remember { mutableIntStateOf(8) }; var most by remember { mutableIntStateOf(8) }; var bend by remember { mutableFloatStateOf(180f) }; val proof = remember { Proof() }; var told by remember { mutableStateOf(false) }; var cuts by remember { mutableIntStateOf(0) }; var cut by remember { mutableIntStateOf(0) }
    LaunchedEffect(now) { stage.asked() }
    if (now == Court.ASK) { val q = remember { Make.showing(if (deep) Bug.DOUBLE else Bug.WIDTH, stage.rng, stage.world) }; AskView(stage, q) { stage.done(Keep.slices(most, deep)) }; return }
    fun next() { at++; given = ""; told = false }
    val names = if (deep) listOf("100 cm²", "10 cm²", "1 cm²") else listOf("1 cm", "1 mm", "0.1 mm"); val gaps = if (deep) listOf(100.0, 10.0, 1.0) else listOf(1.0, 0.1, 0.01); val stack = remember(n) { Stack(50.0, n) }; val rough = if (deep) inBumps(stack) else stack.bulge; val roughly = if (deep) "${figures(rough)} cm²" else bump(rough); val beaten = gap >= 0 && rough < gaps[gap]; val enough = remember { cutsFor(ELLAS) }
    /** Only what they do first counts as their answer to Ella. */
    fun answer(given: String, right: String, luck: Double) { if (!told) { told = true; stage.answered(Q(Make.ROUND, if (deep) 0.6 else 0.5, right, emptyMap(), Task.Round(50, false), "", "", emptyList(), if (deep) 4 else 3), given, guess = luck, stage = if (deep) 4 else 3) } }
    fun home() { answer("put them back", "put them back", 0.5); proof.goal = 1f; if (stage.still) proof.fold = 1f; sounds.good() }
    fun corner(i: Int, gapAt: Int) { if (proof.into[i] >= 0 || gapAt in proof.into) return; proof.into[i] = gapAt; proof.onTop = false; if (proof.full) sounds.good() else sounds.pop(); buzz() }
    val settled = when (now) { Court.SLICES -> proof.back; Court.ROPES -> proof.full; Court.OFF -> cut >= enough; else -> false }; val left = inBumps(256 shl cut)
    val say = when (now) {
        Court.OPEN -> "One mat, laid 'straight' in two ways: as ropes, and as slices. Which box do you believe?"
        Court.STACK -> if (flown.none { it }) (if (deep) "Turn the four upper slices into the 'gaps', and look hard at the top." else "The mat in 8 slices. Turn the upper four into the 'gaps'.") else if (flown.all { it }) "Points up, points down: they 'fill' each other's gaps." else "It fits. And the next?"
        Court.TOP -> if (given.isEmpty()) "How much of the whole 'red rim' lies along the 'top'?" else if (given == "half") "Yes, 'half' of it: 4 of the 8 crusts. The other half lies below." else "Count the crusts: 4 of 8 lie on top. That is 'half the rim'."
        Court.SLICES -> if (settled) (if (proof.shaved) "The '${figures(inBumps(8))} cm²' you cut off left eight bites. Moving slices never did that." else "The round is whole, with nothing left over. No slice came to 'cover' less.") else if (proof.shaved) "Now put the slices 'back', and see what that did to the mat." else "What will show Ella that nothing is 'missing'?"
        Court.DIAL -> if (gap < 0) (if (deep) "Together the bumps hold '$roughly'. Name a 'gap' that you would not mind." else "But the top is not flat. Name a 'gap' so small that you would not mind it.") else if (!beaten) "$n slices: the bumps ${if (deep) "hold" else "stand out"} '$roughly'. Cut 'finer' until they fit in your gap." else if (deep) "'$roughly', inside your gap! See how fast the bumps shrink." else "'$roughly', inside your gap! Name any gap, and enough slices will beat it."
        Court.OFF -> if (settled) (if (cut == enough) "'${figures(left)} cm²', below her gap!" else "Below her gap, and '$enough' cuts would do.") + " However small a gap, enough cuts go 'below' it." else if (cut > 0) "'${figures(left)} cm²' is still more than her gap. Each cut leaves a 'quarter'." else "Each 'cut' halves every slice. How 'few' cuts will beat her gap?"
        Court.BEND -> if (bend >= 179f) "Now a rope, seen close. Pull it 'straight', and watch its two sides." else if (bend > 1f) "'Outside' shorter, 'inside' longer. The black line keeps its length." else "Outside '16 cm' shorter, inside '16 cm' longer. The black line never changed."
        Court.ROPES -> if (settled) "It 'fills' the box. What the outside had 'more', the inside had 'less'." else if (proof.onTop) "There it lies on top of rope. Which place is still 'empty'?" else if (proof.into.any { it >= 0 }) "It fits. And the other corner?" else "Each thread, pulled 'straight'. Where do the two 'corners' belong?"
        Court.END -> if (given.isEmpty()) (if (first.isEmpty()) "You believed 'neither' at first." else "At first you believed '$first'.") + " Which box do you believe now?" else (when (given) { "The ropes" -> "The slices say the same"; "The slices" -> "The ropes say the same"; else -> "Both are one box" }) + ": half the 'rim' long, one 'radius' wide."
        Court.ASK -> "" }
    val ella = when (now) { Court.SLICES -> if (settled) "So the bumps are part of the mat!" else if (proof.shaved) "Flat! But is that the whole mat?" else "Bumps! Then some of the mat is missing."; Court.ROPES -> if (settled) "So bending squashed nothing away!" else "Bending must squash some rope away!"; Court.OFF -> if (settled) "Then no gap at all can be left!" else "Maybe a gap of $ELLAS cm² is left, and we can't see it."; else -> null }
    Place(say, COURT, high = if (now == Court.OFF) 190 else if (ella != null) 150 else 76, pad = { if (ella != null) EllaSays(ella, Modifier.fillMaxWidth(), if (settled) EllaMood.HAPPY else EllaMood.THINKING, 56.dp); when {
        settled -> { if (now == Court.OFF) Sum("the box: 'πr' × 'r' = 'πr²'"); Go("Go on") { next() } }
        now == Court.SLICES -> if (proof.goal < 1f) Reach { if (!proof.shaved) Pick("Shave them flat", says = "Shave the bumps flat") { answer("shave them", "put them back", 0.5); proof.shaved = true; sounds.pop(); buzz() }; Pick("Put them back", says = "Put the slices back") { home() } }
        now == Court.ROPES -> Pick("Lay one for me") { val i = proof.into.indexOf(-1); corner(i, if (i in proof.into) 1 - i else i) }
        now == Court.OFF -> Reach { Pick("−", enabled = cuts > 0, says = "One cut fewer") { cuts-- }; Pick("+", enabled = cut + cuts < MOST, says = "One more cut") { cuts++ }; Go(if (cuts == 0) "Cut" else if (cuts == 1) "Cut once" else "Cut $cuts times", cuts > 0) { answer("${cut + cuts}", "$enough", 0.15); cut += cuts; cuts = 0; most = max(most, 256 shl cut); if (cut >= enough) sounds.good() else sounds.pop() } }
        now == Court.OPEN -> Reach { for (t in listOf("The ropes", "The slices", "Neither yet")) Pick(t) { first = if (t.startsWith("The")) t.lowercase() else ""; next() } }
        now == Court.STACK -> if (flown.all { it }) Go("Go on") { next() } else Pick("Turn one for me") { flown[flown.indexOf(false)] = true; sounds.pop(); buzz() }
        now == Court.TOP -> if (given.isEmpty()) Reach { for ((w, t) in listOf("all" to "All of it", "half" to "Half of it", "quarter" to "A quarter")) Pick(t) { given = w; stage.answered(Q(Make.ROUND, 0.3, "half", emptyMap(), Task.Round(50, false), say, "", emptyList(), 2), w, guess = 1 / 3.0, stage = 2); if (w == "half") sounds.good() else sounds.pop() } } else Go("Go on") { next() }
        now == Court.DIAL -> if (gap < 0) Reach { for (i in 0..2) Pick(names[i]) { gap = i; sounds.pop() } } else if (!beaten) Reach { if (n > 8) Pick("Fewer") { n /= 2 }; Pick("Twice as many slices") { n *= 2; most = max(most, n); sounds.note(260.0 + 40 * kotlin.math.log2(n / 8.0)); buzz() } } else Reach { if (gap < 2) Pick("A smaller gap") { gap++ }; Go("Go on") { next() } }
        now == Court.BEND -> if (bend <= 1f) Go("Go on") { next() } else Pick("Straighter") { bend = (bend - 45f).coerceAtLeast(0f); sounds.pop() }
        now == Court.END -> if (given.isEmpty()) Reach { for (t in listOf("The ropes", "The slices", "Both")) Pick(t) { given = t; sounds.pop() } } else Go("Go on") { next() }
        else -> {} } }) {
        if (now == Court.OFF) Ladder(stage.still, cut, enough) else CourtScene(stage.still, now, flown, given, if (now == Court.DIAL) n else 8, if (gap >= 0) names[gap] else "", if (gap >= 0) gaps[gap] else 0.0, rough, roughly, deep, bend, proof, onFly = { flown[it] = true; sounds.pop(); buzz() }, onBend = { if ((it / 15).toInt() != (bend / 15).toInt()) buzz(); bend = it }, onHome = ::home, onCorner = ::corner) } }

/** One slice: its point, the way its crust looks, and half of how far it opens. [shaved]: its crust cut off straight. */
private fun DrawScope.tooth(p: Pens, a: Offset, dir: Float, half: Float, r: Float, k: Int, ringed: Boolean, shaved: Boolean = false) { val from = -dir - half; val w = r / 5; val e1 = way(dir - half) * r; val e2 = way(dir + half) * r
    if (shaved) { p.a.rewind(); p.a.moveTo(a.x, a.y); p.a.lineTo(a.x + e1.x, a.y + e1.y); p.a.lineTo(a.x + e2.x, a.y + e2.y); p.a.close(); drawPath(p.a, COIR.fill) }
    if (ringed) { for (i in 0 until if (shaved) 4 else 5) { val m = (i + 0.5f) * w; val t = toneOf(i); drawArc(t.edge, from, 2 * half, false, a - Offset(m, m), Size(2 * m, 2 * m), style = Stroke(w)); drawArc(t.fill, from, 2 * half, false, a - Offset(m, m), Size(2 * m, 2 * m), style = Stroke(w - 1.6f * p.d)) }
        drawLine(Color.White, a, a + e1, 1.8f * p.d); drawLine(Color.White, a, a + e2, 1.8f * p.d) } else drawArc(if (k % 2 == 0) COIR.fill else TAR.fill, from, 2 * half, true, a - Offset(r, r), Size(2 * r, 2 * r))
    if (shaved) drawLine(Hue.ink, a + e1, a + e2, 2 * p.d) else drawArc(Hue.rim, from, 2 * half, false, a - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3.4f * p.d)) }
/** A crust that was shaved off: [m] is the middle of its straight side. */
private fun DrawScope.shaving(p: Pens, m: Offset, dir: Float, half: Float, r: Float) { val a = m - way(dir) * (r * cos(half * PI / 180).toFloat()); p.a.rewind(); p.a.arcTo(Rect(a, r), -dir - half, 2 * half, true); p.a.close(); drawPath(p.a, COIR.fill); drawPath(p.a, Hue.rim, style = Stroke(2 * p.d)) }

@Composable
private fun BoxWithConstraintsScope.CourtScene(still: Boolean, now: Court, flown: List<Boolean>, given: String, n: Int, gapName: String, gap: Double, rough: Double, roughly: String, deep: Boolean, bend: Float, proof: Proof, onFly: (Int) -> Unit, onBend: (Float) -> Unit, onHome: () -> Unit, onCorner: (Int, Int) -> Unit) {
    val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val lens = remember { Path() }; val box5 = remember { Unrolled(0.0, 50.0, 0.0, 360.0, 5) }
    // What moves by itself: the slices as they fall into place, the round as it opens and closes, the threads and the corners of the rope. Nothing else asks for frames.
    val s = remember { List(4) { mutableFloatStateOf(0f) } }; var fan by remember { mutableFloatStateOf(if (still) 1f else 0f) }; var spun by remember { mutableFloatStateOf(if (still) 1f else 0f) }; val laid = remember { List(2) { mutableFloatStateOf(0f) } }; val off = remember { List(2) { mutableStateOf(Offset.Zero) } }; var held by remember { mutableIntStateOf(-1) }; var by by remember { mutableStateOf(Offset.Zero) }
    val busy = when (now) { Court.STACK -> fan < 1f || (0..3).any { flown[it] && s[it].floatValue < 1f }; Court.SLICES -> held < 0 && proof.fold != proof.goal; Court.ROPES -> spun < 1f || (0..1).any { proof.into[it] >= 0 && laid[it].floatValue < 1f || held != it && proof.into[it] < 0 && off[it].value != Offset.Zero }; else -> false }
    rememberFrames(busy && !still) { dt -> when (now) {
        Court.STACK -> { if (fan < 1f) fan = min(1f, fan + dt / 1.3f); for (i in 0..3) if (flown[i] && s[i].floatValue < 1f) s[i].floatValue = min(1f, s[i].floatValue + dt / 0.7f) }
        Court.SLICES -> proof.fold = if (proof.fold < proof.goal) min(proof.goal, proof.fold + dt / 1.1f) else max(proof.goal, proof.fold - dt / 0.6f)
        Court.ROPES -> { if (spun < 1f) spun = min(1f, spun + dt / 2.6f); for (i in 0..1) if (proof.into[i] >= 0) laid[i].floatValue = min(1f, laid[i].floatValue + dt / 0.6f) else if (held != i) off[i].value = (off[i].value * (1 - 9 * dt).coerceAtLeast(0f)).let { if (it.getDistance() < d) Offset.Zero else it } }
        else -> {} } }
    if (still) { for (i in 0..3) if (flown[i]) s[i].floatValue = 1f; for (i in 0..1) { if (proof.into[i] >= 0) laid[i].floatValue = 1f else if (held != i) off[i].value = Offset.Zero }; if (held < 0) proof.fold = proof.goal }
    val one by rememberGlide(if (now == Court.END && given.isNotEmpty()) 1f else 0f, still, 900); val shorn by rememberGlide(if (proof.shaved) 1f else 0f, still, 500)
    // The row of slices: n of them, half a slice apart, points up and points down in turn.
    val first = remember { Stack(1.0, 8) }; val r = min((w - 24 * d) / (first.long + first.step).toFloat(), (h - 40 * d) / 3.1f); val st = remember(n) { Stack(1.0, n) }; val step = (st.step * r).toFloat(); val x0 = (w - (n + 1) * step) / 2; val high = (st.high * r).toFloat(); val c = Offset(w / 2, 10 * d + r); val top = if (now == Court.TOP) (h - high) / 2 else min(h - 20 * d - r, c.y + r + 0.35f * r + (h - 3.1f * r - 40 * d) * 0.4f)
    val half = 180f / n
    fun lower(j: Int, k: Float): Pair<Offset, Float> { val a = 180f + (2 * j + 1) * half; val e = ease(k); return mix(c, Offset(x0 + (2 * j + 1) * step, top), e) to mix(a, 270f, e) }
    fun upper(j: Int, k: Float): Pair<Offset, Float> { val a = 180f - (2 * j + 1) * half; val e = ease(k); return mix(c, Offset(x0 + (2 * j + 2) * step, top + high), e) to mix(a, 90f, e) }
    // The rope seen close, 62.8 cm along its outside. In the box each corner is a triangle, 7.9 cm long and half the rope high.
    val u = (w - 64 * d) / threadOf(5.0).toFloat(); val mid = (CLOSE * u).toFloat(); val thick = 10 * u; val jut = (threadOf(5.0) - CLOSE).toFloat() / 2 * u; val bent = Lie(mix(Offset(w / 2, h * 0.30f), Offset(w / 2, h * 0.38f), 1 - bend / 180), 90f, bend); val arch = Offset(w / 2, max(h * 0.18f, 32 * d + thick / 2)); val strip = Offset(w / 2, h * 0.70f)
    fun gapAt(g: Int) = strip + Offset((if (g == 0) -1 else 1) * (mid / 2 - jut / 3), thick / 3)
    fun loose(i: Int, k: Float) = strip + Offset((if (i == 0) -1 else 1) * (mid / 2 + jut / 3), -thick / 3) + Offset(0f, -64 * d) * ease(k)
    fun drop(i: Int, p: Offset) { val g = (0..1).filter { it !in proof.into }.minByOrNull { (gapAt(it) - p).getDistance() }; if (g != null && (gapAt(g) - p).getDistance() < 34 * d) onCorner(i, g) else if (abs(p.x - strip.x) < mid / 2 && abs(p.y - strip.y) < thick / 2 + 12 * d) proof.onTop = true }
    val says = when (now) { Court.OPEN, Court.END -> "Two boxes of the same mat: five straight ropes with flat ends, and eight slices with a bumpy top."; Court.STACK -> "Four slices stand in a row, points up. ${flown.count { !it }} slices are still above."; Court.DIAL -> "$n slices in a row, and a lens over one bump: $roughly."; Court.BEND -> "One rope seen close, bent through ${bend.toInt()} degrees. Outside ${nice(threadOf(5.0, bend.toDouble()), 0)} cm, middle ${nice(CLOSE, 0)} cm, inside ${nice(threadOf(-5.0, bend.toDouble()), 0)} cm."
        Court.ROPES -> "The bent rope with every thread laid straight, over a box ${nice(CLOSE, 0)} cm long. ${if (proof.full) "It fills the box." else "Loose corners: ${proof.into.count { it < 0 }}, and as many empty places."}"; Court.SLICES -> if (proof.back) (if (proof.shaved) "The round mat with eight flat bites out of its rim." else "The round mat, whole again.") else if (proof.shaved) "Eight slices in a row, shaved flat, and eight shavings." else "Eight slices in a row, bumpy on top and below."; else -> "The box of $n slices, bumpy on top and below." }
    Canvas(Modifier.fillMaxSize().testTag("court").semantics { contentDescription = says }.fingerFor(now, onDown = { p -> when (now) { Court.STACK -> { val v = p - c; val deg = ((Math.toDegrees(kotlin.math.atan2(-v.y.toDouble(), v.x.toDouble())) + 360) % 360).toFloat(); val j = if (v.getDistance() < r + 14 * d && deg < 180f) ((180f - deg) / 45f).toInt().coerceIn(0, 3) else -1; held = if (j >= 0 && !flown[j]) j else -1; by = Offset.Zero; held >= 0 }
            Court.BEND -> bend > 0f; Court.SLICES -> { if (proof.goal < 1f) held = 9; held == 9 }; Court.ROPES -> { held = if (spun < 1f) -1 else (0..1).filter { proof.into[it] < 0 }.minByOrNull { (loose(it, 1f) + off[it].value - p).getDistance() }?.takeIf { (loose(it, 1f) + off[it].value - p).getDistance() < 40 * d } ?: -1; held >= 0 }; else -> false } },
        onMove = { p, m -> when (now) { Court.STACK -> by += m; Court.SLICES -> if (held == 9) proof.fold = (proof.fold - m.y / (top + high / 2 - c.y)).coerceIn(0f, 1f); Court.ROPES -> if (held >= 0) off[held].value += m
            Court.BEND -> { val a = p - m - bent.m; val out = if (p.x > w / 2) m.x else -m.x; val lift = if (a.y > 0) -m.y else 0f; onBend((bend - (out + lift) / d * 0.9f).coerceIn(0f, 180f)) }; else -> {} } },
        onUp = { _, tapped -> val j = held; held = -1; if (now == Court.STACK && j >= 0) { if (tapped || by.y > 0.5f * r) onFly(j) else by = Offset.Zero } else if (now == Court.SLICES && j == 9) { if (proof.fold > 0.5f) onHome() } else if (now == Court.ROPES && j in 0..1) { if (tapped) onCorner(j, if (j in proof.into) 1 - j else j) else drop(j, loose(j, 1f) + off[j].value) } })) {
        when (now) {
            Court.OPEN, Court.END -> { val rr = min((w - 24 * d) / 3.45f, (h - 120 * d) / 2.3f); val y1 = mix(h / 2 - rr - 26 * d, h / 2 - rr / 2, one); val y2 = h / 2 + 44 * d; val a = Offset((w - PI.toFloat() * rr) / 2, y1); val q = (first.step * rr).toFloat(); val b = (w - 9 * q) / 2; val hh = (first.high * rr).toFloat()
                fun card(y: Float, t: String, k: Float) { drawRoundRect(Color.White.copy(alpha = 0.55f * k), Offset(8 * d, y - 34 * d), Size(w - 16 * d, rr + 52 * d), androidx.compose.ui.geometry.CornerRadius(18 * d)); if (one < 0.3f) plate(set, t, Offset(w / 2, y - 22 * d), Hue.cover, d, 16f, Color(0x00FFFFFF)) }
                card(y1, "ropes", 1f); card(y2, "slices", 1 - one); unroll(pens, box5, Offset.Zero, Box2(a, true), rr / 50f, 1f); for (y in listOf(0f, rr)) drawLine(Hue.rim, a + Offset(0f, y), a + Offset(PI.toFloat() * rr, y), 3.4f * d)
                val y = mix(y2 + 6 * d, y1 + (rr - hh) / 2, one); for (j in 0..3) { tooth(pens, Offset(b + (2 * j + 1) * q, y), 270f, 22.5f, rr, j, true); tooth(pens, Offset(b + (2 * j + 2) * q, y + hh), 90f, 22.5f, rr, j, true) }
                // In the end one lies on the other, and the box of the ropes is drawn round both.
                if (one > 0.9f) { drawRect(Color.White, a, Size(PI.toFloat() * rr, rr), style = Stroke(5 * d)); drawRect(Hue.deep, a, Size(PI.toFloat() * rr, rr), style = Stroke(2.6f * d, pathEffect = pens.long)); plate(set, "half the rim", Offset(w / 2, y1 - 20 * d), Hue.rim, d, 16f); plate(set, "radius", a + Offset(6 * d, rr / 2), Hue.reach, d, 16f, side = 1) } }
            Court.BEND -> { val a = bent; rope(pens, a.copy(m = a.m + Offset(3 * d, 6 * d)), mid, thick, SHADOW, twist = false); rope(pens, a, mid, thick, COIR, twist = false)
                // Marks at equal steps along the middle: wedges while it is bent, squares when it is straight.
                for (i in 0..10) { val q = (i / 10f - 0.5f) * mid; drawLine(Hue.coirEdge, a.at(q, mid, -thick / 2), a.at(q, mid, thick / 2), 1.8f * d) }
                for (o in -1..1) { val arc = pens.a; arc.rewind(); for (i in 0..40) { val z = a.at((i / 40f - 0.5f) * mid, mid, o * thick / 2); if (i == 0) arc.moveTo(z.x, z.y) else arc.lineTo(z.x, z.y) }; drawPath(arc, if (o > 0) Hue.rim else if (o < 0) Hue.reach else Hue.ink, style = Stroke((if (o == 0) 2 else 4) * d, pathEffect = if (o == 0) pens.long else null)) }
                val e = a.at(mid / 2, mid); val f = a.at(-mid / 2, mid); if (bend > 0) { grip(e, d, Hue.deep); grip(f, d, Hue.deep) }
                val y = h * 0.66f; val k = (w - 60 * d) / 66f; for (i in 0..2) { val long = threadOf(5.0 - 5 * i, bend.toDouble()); val col = if (i == 0) Hue.rim else if (i == 1) Hue.ink else Hue.reach; val yy = y + i * 44 * d; drawLine(col, Offset(30 * d, yy), Offset(30 * d + (long * k).toFloat(), yy), 6 * d, StrokeCap.Round); plate(set, "${if (i == 0) "outside" else if (i == 1) "middle" else "inside"} ${nice(long, 0)} cm", Offset(30 * d, yy - 17 * d), col, d, 15f, side = 1) }
                val z = 30 * d + (CLOSE * k).toFloat(); drawLine(Hue.ink.copy(alpha = 0.5f), Offset(z, y - 14 * d), Offset(z, y + 100 * d), 1.6f * d, pathEffect = pens.fine) }
            Court.ROPES -> { // Above, the rope as it was bent. Below, the same threads, each as long as it was, laid straight one on the other: their ends slope.
                rope(pens, Lie(arch, 90f, 180f), mid, thick, FADED, twist = false); drawRect(Color.White, strip - Offset(mid / 2, thick / 2), Size(mid, thick)); val e = ease(part(spun, 0f, 0.75f)); val lift = part(spun, 0.75f, 1f)
                if (lift <= 0f) { val turn = PI.toFloat() * (1 - e); val m = mix(arch, strip, e); val each = thick / 10
                    for (i in 0 until 10) { val o = (i + 0.5f) * each - thick / 2; val long = (threadOf((i + 0.5) - 5.0) * u).toFloat(); val col = if (i == 9) Hue.rim else if (i == 0) Hue.reach else if (i % 2 == 0) COIR.fill else THREAD
                        if (turn < 0.02f) drawLine(col, m + Offset(-long / 2, -o), m + Offset(long / 2, -o), each + 0.6f) else { val rb = mid / turn; val q = rb + o; val sweep = Math.toDegrees((long / q).toDouble()).toFloat(); drawArc(col, -90f - sweep / 2, sweep, false, m + Offset(-q, rb - q), Size(2 * q, 2 * q), style = Stroke(each + 0.6f)) } } }
                else { val b = pens.b; b.rewind(); val x = mid / 2; b.moveTo(strip.x - x, strip.y - thick / 2); b.lineTo(strip.x + x, strip.y - thick / 2); b.lineTo(strip.x + x, strip.y); b.lineTo(strip.x + x - jut, strip.y + thick / 2); b.lineTo(strip.x - x + jut, strip.y + thick / 2); b.lineTo(strip.x - x, strip.y); b.close(); drawPath(b, COIR.fill)
                    for (i in 1..9) { val o = (i / 10f - 0.5f) * thick; val l = x - jut * max(0f, o / (thick / 2)); drawLine(Hue.coirEdge.copy(alpha = 0.6f), strip + Offset(-l, o), strip + Offset(l, o), d) }
                    drawLine(Hue.rim, strip + Offset(-x, -thick / 2), strip + Offset(x, -thick / 2), 4 * d); drawLine(Hue.reach, strip + Offset(-x + jut, thick / 2), strip + Offset(x - jut, thick / 2), 4 * d) }
                drawRect(Hue.deep, strip - Offset(mid / 2, thick / 2), Size(mid, thick), style = Stroke(2.4f * d, pathEffect = pens.long))
                if (lift > 0f) for (i in 0..1) { val g = proof.into[i]; val z = ease(laid[i].floatValue); val from = loose(i, lift) + off[i].value; val at = if (g >= 0) mix(from, gapAt(g), z) else from; val over = part(off[i].value.y, 24 * d, 80 * d); val side = if (i == 0) -1f else 1f
                    if (g < 0 && lift >= 1f) { drawCircle(Hue.deep.copy(alpha = if (held == i) 0.22f else 0.12f), 30 * d, at); drawCircle(Hue.deep.copy(alpha = 0.6f), 30 * d, at, style = Stroke(1.6f * d, pathEffect = pens.fine)) }
                    withTransform({ translate(at.x, at.y); rotate(side * 180f * mix(over, 1f, z), Offset.Zero); if (g >= 0 && g != i) scale(1 - 2 * z, 1f, Offset.Zero) }) { val b = pens.b; b.rewind(); b.moveTo(-side * jut / 3, thick / 3); b.lineTo(-side * jut / 3, -thick / 6); b.lineTo(side * jut * 2 / 3, -thick / 6); b.close(); if (held == i) drawPath(b, Hue.deep.copy(alpha = 0.35f), style = Stroke(9 * d)); drawPath(b, COIR.fill); for (t in 1..4) { val y = -thick / 6 + t * thick / 10; drawLine(Hue.coirEdge.copy(alpha = 0.6f), Offset(-side * jut / 3, y), Offset(side * jut * (2 / 3f - t / 5f), y), d) }; drawPath(b, Hue.coirEdge, style = Stroke(1.4f * d)); drawLine(Hue.rim, Offset(-side * jut / 3, -thick / 6), Offset(side * jut * 2 / 3, -thick / 6), 4 * d) } }
                plate(set, "outside ${nice(threadOf(5.0), 0)} cm", arch - Offset(0f, thick / 2 + 14 * d), Hue.rim, d, 15f); plate(set, "inside ${nice(threadOf(-5.0), 0)} cm", arch + Offset(0f, mid / PI.toFloat() + 14 * d), Hue.reach, d, 15f); plate(set, "${nice(CLOSE, 0)} cm × 10 cm", strip + Offset(0f, thick / 2 + 24 * d), Hue.deep, d, 16f) }
            else -> { val ringed = n <= 16; val f = if (now == Court.STACK) fan else if (now == Court.SLICES) 1 - proof.fold else 1f; val shaved = now == Court.SLICES && proof.shaved; if (now == Court.SLICES && proof.shaved) drawCircle(Color.White, r, c); if (now == Court.STACK || now == Court.SLICES) drawCircle(if (shaved) Hue.rim else Hue.ink.copy(alpha = 0.25f), r, c, style = Stroke(1.5f * d, pathEffect = pens.fine))
                for (j in 0 until n / 2) { val (a, dir) = lower(j, part(f, 0.15f * j / (n / 2), 0.85f + 0.15f * j / (n / 2))); tooth(pens, a, dir, half, r, 0, ringed, shaved) }
                if (now == Court.STACK && f >= 1f) for (j in 0..3) if (!flown[j]) { val x = x0 + (2 * j + 2) * step; drawArc(Hue.deep, -90f - half, 2 * half, true, Offset(x - r, top + high - r), Size(2 * r, 2 * r), style = Stroke(1.8f * d, pathEffect = pens.fine)) }
                for (j in 0 until n / 2) { val (a, dir) = upper(j, if (now == Court.STACK) s[j].floatValue else f); tooth(pens, if (now == Court.STACK && j == held) a + by else a, dir, half, r, 1, ringed, shaved) }
                if (shaved) { val g = ease(proof.fold); for (j in 0..7) { val up = j < 4; val i = j % 4; val m = Offset(x0 + (2 * i + if (up) 2 else 1) * step, if (up) top - 14 * d * shorn else top + high + 14 * d * shorn); shaving(pens, mix(m, Offset(w / 2 + (i - 1.5f) * 0.82f * r, top + high * 0.36f + (j / 4) * 26 * d), g), mix(if (up) 90f else 270f, 90f, g), half, r) }; if (g > 0.9f) plate(set, "cut off: ${figures(inBumps(8))} cm²", Offset(w / 2, top + high * 0.36f + 58 * d), Hue.cover, d, 16f) }
                if (now == Court.TOP) { val y = top; if (given.isNotEmpty()) { arrowTo(Offset(w / 2, y - 34 * d), Offset(x0 + step, y - 34 * d), Hue.rim, d); arrowTo(Offset(w / 2, y - 34 * d), Offset(x0 + (n + 1) * step, y - 34 * d), Hue.rim, d); plate(set, "half the rim", Offset(w / 2, y - 34 * d), Hue.rim, d, 16f); val z = Offset(x0 + step, top); drawLine(Hue.reach, z, z + Offset(-step, high), 4 * d, StrokeCap.Round); plate(set, "radius", z + Offset(-step / 2, high / 2), Hue.reach, d, 15f) } else for (j in 0 until n / 2) plate(set, "?", Offset(x0 + (2 * j + 2) * step, top - 24 * d), Hue.rim, d, 15f) }
                if (now == Court.DIAL) glass(pens, lens, set, Offset(w / 2, (top - 18 * d) / 2), min((top - 44 * d) / 2, w * 0.40f), Offset(x0 + (2 * (n / 4) + 2) * step, top), st, gap, gapName, rough, roughly, deep) } } }
    if (now == Court.STACK) for (j in 0..3) if (!flown[j]) QuietSpot("Upper slice ${j + 1}", c + way(180f - (2 * j + 1) * 22.5f) * (0.62f * r)) { onFly(j) }
    if (now == Court.ROPES && spun >= 1f) for (i in 0..1) if (proof.into[i] < 0) QuietSpot("Loose corner ${i + 1}", loose(i, 1f) + off[i].value) { onCorner(i, if (i in proof.into) 1 - i else i) } }
private val THREAD = Color(0xFFDDA544); private val SHADOW = Tone(Color(0x30203040), Color(0x30203040))

/** What the bumps held, cut after cut, as squares drawn true to each other, and the line that Ella drew. */
@Composable
private fun BoxWithConstraintsScope.Ladder(still: Boolean, cut: Int, enough: Int) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val run by rememberGlide(cut.toFloat(), still, 380 * max(1, cut)); val held = remember { List(3 + MOST) { inBumps(64 shl it) } }; val most = 50 * d
    val says = "After each cut, what the bumps hold: " + (0..2 + cut).joinToString { "${pretty("${64 shl it}")} slices, ${figures(held[it])} cm²" } + ". Ella's gap: $ELLAS cm²."
    Canvas(Modifier.fillMaxSize().testTag("ladder").semantics { contentDescription = says }) { val rows = 3 + run.toInt(); val line = 25 * d * fontScale; val room = h - 56 * d; fun side(i: Int) = (most * sqrt(held[i] / held[0])).toFloat()
        // When they do not all fit, the first ones leave.
        fun need(from: Int, row: Float): Float { var sum = 0f; for (i in from until rows) sum += max(row, side(i) + 6 * d); return sum }
        var from = 0; while (from < rows - 3 && need(from, line) > room) from++; val row = min(max(line, 32 * d), line + max(0f, room - need(from, line)) / (rows - from)); val all = need(from, row) + 48 * d; var y = ((h - all) * 0.4f).coerceAtLeast(6 * d); drawRoundRect(Color.White.copy(alpha = 0.72f), Offset(14 * d, y - 4 * d), Size(w - 28 * d, all + 8 * d), androidx.compose.ui.geometry.CornerRadius(18 * d)); var lined = false
        fun line() { drawLine(Hue.deep, Offset(26 * d, y), Offset(w - 26 * d, y), 2.4f * d, pathEffect = pens.long); plate(set, "Ella's gap: $ELLAS cm²", Offset(w / 2, y), Hue.deep, d, 15f); lined = true }
        for (i in from until rows) { if (!lined && held[i] < ELLAS) { y += 17 * d; line(); y += 17 * d }; val side = side(i); val tall = max(row, side + 6 * d); val m = y + tall / 2; drawRect(COIR.fill, Offset(50 * d - side / 2, m - side / 2), Size(side, side)); drawRect(Hue.rim, Offset(50 * d - side / 2, m - side / 2), Size(side, side), style = Stroke(min(2 * d, max(side / 4, 1f))))
            val b = set.set("${pretty("${64 shl i}")} slices", display(16.sp, Hue.ink)); b.draw(this, Offset(84 * d, m - b.h / 2)); val t = set.set("${figures(held[i])} cm²", display(16.sp, Hue.cover)); t.draw(this, Offset(w - 28 * d - t.w, m - t.h / 2)); y += tall }
        if (!lined) { for (i in 0..2) drawCircle(Hue.ink.copy(alpha = 0.5f), 1.8f * d, Offset(50 * d, y + (4 + 6 * i) * d)); y += 30 * d; line() } } }

/** The lens comes closer as the bumps shrink, until the named gap is as high as a thumb is wide. Bump and gap are always drawn to one scale, and the bigger of them fits. */
private fun DrawScope.glass(p: Pens, clip: Path, set: org.navgurukul.geometry.kit.geo.GeoSetter, c: Offset, r: Float, to: Offset, st: Stack, gap: Double, name: String, rough: Double, roughly: String, deep: Boolean) { val d = p.d; val e = to - c; val far = e.getDistance(); if (far > r) drawLine(Hue.ink.copy(alpha = 0.6f), c + e / far * r, to, 2 * d); drawCircle(Color.White, 7 * d, to, style = Stroke(5 * d)); drawCircle(Hue.ink, 7 * d, to, style = Stroke(2.4f * d))
    clip.rewind(); clip.addOval(Rect(c, r)); drawCircle(Color(0x33203040), r + 4 * d, c + Offset(2 * d, 5 * d)); drawCircle(Color(0xFFFFFDF6), r, c); val named = gap > 0; val fits = if (deep) 0.95f * r / sqrt(rough).toFloat() else (if (named) 0.95f else 0.7f) * r / rough.toFloat(); val unit = if (named) min(fits, 44 * d / (if (deep) sqrt(gap) else gap).toFloat()) else fits
    clipPath(clip) { if (deep) { // All the bumps poured into one square, beside a square as big as the gap.
            val a = (sqrt(rough) * unit).toFloat(); val b = (sqrt(gap) * unit).toFloat(); val y = c.y + r * 0.42f; val x = if (named) c.x + (a - b - 12 * d) / 2 else c.x + a / 2; drawRect(COIR.fill, Offset(x - a, y - a), Size(a, a)); drawRect(Hue.rim, Offset(x - a, y - a), Size(a, a), style = Stroke(2.4f * d)); if (named) { drawRect(Hue.deep.copy(alpha = 0.18f), Offset(x + 12 * d, y - b), Size(b, b)); drawRect(Hue.deep, Offset(x + 12 * d, y - b), Size(b, b), style = Stroke(2.4f * d)) } }
        else { val base = c.y + r * 0.42f; val big = 50f * unit; val flat = big * cos(st.half).toFloat(); val tall = (gap * unit).toFloat(); p.a.rewind(); val reach = min(r * 1.05f, big * sin(st.half).toFloat()); for (i in 0..40) { val x = -reach + 2 * reach * i / 40; val y = sqrt((big * big - x * x).coerceAtLeast(0f)) - flat; if (i == 0) p.a.moveTo(c.x + x, base - y) else p.a.lineTo(c.x + x, base - y) }
            p.b.rewind(); p.b.addPath(p.a); p.b.lineTo(c.x + reach, c.y + r); p.b.lineTo(c.x - reach, c.y + r); p.b.close(); drawPath(p.b, COIR.fill); if (named) { drawRect(Hue.deep.copy(alpha = 0.20f), Offset(c.x - r, base - tall), Size(2 * r, tall)); drawLine(Hue.deep, Offset(c.x - r, base - tall), Offset(c.x + r, base - tall), 2.4f * d, pathEffect = p.long) }
            drawPath(p.a, Hue.rim, style = Stroke(4 * d)); drawLine(Hue.ink, Offset(c.x - r, base), Offset(c.x + r, base), 2 * d) } }
    drawCircle(Color.White, r, c, style = Stroke(7 * d)); drawCircle(Hue.ink, r, c, style = Stroke(3 * d)); plate(set, (if (deep) "bumps hold " else "bump ") + roughly, c + Offset(0f, r * 0.72f), Hue.rim, d, 15f); if (named) plate(set, "your gap: $name", c - Offset(0f, r * 0.80f), Hue.deep, d, 15f) }
