package org.navgurukul.geometry.g11

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Kind
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietSpot

import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.tall
import kotlin.random.Random

/** "Whatever is a [kind] and keeps all of [words] is a [then] too." One shape for which that fails breaks it. */
internal class Claim(val kind: Kind, val words: List<Vow>, val then: Kind) {
    val holds = SORTS.filter { kind in it.names && it keeps words }.all { then in it.names }
    /** Whether the claim says anything about this shape. */
    fun about(q: List<Pegs.Peg>) = kind in Pegs.names(q) && words.all { corners(q) keeps it }
    fun breaks(q: List<Pegs.Peg>) = about(q) && then !in Pegs.names(q)
    val say = if (words.isEmpty()) "Every '${kind.say}' is ${then.quoted}." else (if (words == listOf(Vow.EVEN)) "If all 'four sides' are equal" else "If the 'diagonals' " + words.joinToString(" and ") { DOES.getValue(it) }) + ", it must be ${then.quoted}."
    val answer = if (holds) HOLDS else BREAKS
    /** The one shape the claim is about, when it holds: to someone who thinks one name shuts out another, it breaks the claim. */
    val bugs: Map<String, String> = buildMap {
        if (holds) { val a = (if (words.isEmpty()) kind else Kind.SQUARE).a; put(Bug.EXCLUDE, a); if (kind == Kind.RECTANGLE && then == Kind.PARALLELOGRAM) put(Bug.LEAN, a); if (then == Kind.RECTANGLE) put(Bug.LONG, a) }
        else if (words.isNotEmpty()) BELIEFS.filter { must(then, words, among = believed(it)) == "must" }.forEach { put(it, HOLDS) }
        else { if (kind in then.names) put(Bug.REVERSE, HOLDS); if (kind == Kind.RHOMBUS && then == Kind.SQUARE) put(Bug.EVEN, HOLDS) } }
    fun given(q: List<Pegs.Peg>?) = if (q == null) HOLDS else if (breaks(q)) BREAKS else top(Pegs.names(q)).a
    /** What this shape does to the claim, or what it does not. With null: nothing was found to break it. */
    fun tell(q: List<Pegs.Peg>?): String = when {
        holds && q == null -> if (words.isEmpty()) "Nothing can: every '${kind.say}' has ${then.vow}." else "Nothing can: that is enough for ${then.quoted}."
        q == null -> if (words.isEmpty()) "The ringed one is ${kind.quoted} but no '${then.say}'." else "The ringed one has all that and is no '${then.say}'."
        breaks(q) -> if (words.isEmpty()) "This is ${kind.quoted} but no '${then.say}'." else "It has all that and is no '${then.say}'."
        about(q) -> "That one is ${then.quoted} too: it has ${then.vow}."
        else -> "The claim says nothing about it: " + (if (kind !in Pegs.names(q)) "it is no '${kind.say}'" else LACKS.getValue(words.first { !(corners(q) keeps it) })) + "." }
    /** What that means for the claim, in a quiet line below. */
    fun more(q: List<Pegs.Peg>?): String = when { holds && q == null -> ""; q == null || breaks(q) -> "'One' is enough to break '${if (words.isEmpty()) "every" else "must"}'."; !holds -> "The ringed one breaks the claim."; about(q) -> ""; else -> "Nothing can break this claim." }

    companion object {
        const val HOLDS = "nothing breaks it"; const val BREAKS = "one that breaks it"
        private val DOES = mapOf(Vow.HALVED to "cut each other in half", Vow.SAME to "are equally long", Vow.SQUARE_ON to "cross 'square-on'")
        private val LACKS = mapOf(Vow.HALVED to "not both its diagonals are cut in half", Vow.SAME to "its diagonals are not equally long", Vow.SQUARE_ON to "its diagonals do not cross square-on", Vow.EVEN to "its four sides are not all equal")
        fun corners(q: List<Pegs.Peg>) = vows(q.map { it.p })
        val ALL by lazy { val any = Kind.QUADRILATERAL; val none = emptyList<Vow>(); listOf(Claim(any, listOf(Vow.SAME, Vow.SQUARE_ON), Kind.SQUARE), Claim(any, listOf(Vow.SAME), Kind.RECTANGLE), Claim(any, listOf(Vow.SQUARE_ON), Kind.RHOMBUS), Claim(any, listOf(Vow.EVEN), Kind.SQUARE), Claim(Kind.RHOMBUS, none, Kind.SQUARE), Claim(Kind.KITE, none, Kind.RHOMBUS), Claim(Kind.PARALLELOGRAM, none, Kind.RECTANGLE),
            Claim(Kind.SQUARE, none, Kind.RHOMBUS), Claim(Kind.SQUARE, none, Kind.RECTANGLE), Claim(Kind.RECTANGLE, none, Kind.PARALLELOGRAM), Claim(Kind.RHOMBUS, none, Kind.KITE), Claim(any, listOf(Vow.HALVED, Vow.SAME), Kind.RECTANGLE), Claim(any, listOf(Vow.HALVED, Vow.SQUARE_ON), Kind.RHOMBUS)) }
        /** Three claims, at least one that holds and one that breaks, no two about the same pair of names. */
        fun three(rng: Random): List<Claim> { while (true) { val c = ALL.shuffled(rng).take(3); if (c.any { it.holds } && c.any { !it.holds } && c.map { it.then to (it.words.isEmpty() && it.kind != Kind.RHOMBUS) }.toSet().size == 3) return c } }
        /** Big enough to read, no dent, and nothing about it only nearly so. */
        fun clear(q: List<Pegs.Peg>): Boolean { val w = q.maxOf { it.x } - q.minOf { it.x }; val h = q.maxOf { it.y } - q.minOf { it.y }; val ps = q.map { it.p }; if (maxOf(w, h) < 3 || minOf(w, h) < 2 || !Pegs.convex(q) || area(ps) < 2.9) return false; return vows(ps, 0.07) == vows(ps) }
        private val some by lazy { Pegs.every(Kind.TRAPEZIUM) + Pegs.every(Kind.KITE) }
        /** Four shapes on squared paper. For a claim that fails: one that breaks it, one that bears it out, and two it says nothing about. For one that holds: one it is about, one that only has the second name, and two that have neither. */
        fun deal(c: Claim, rng: Random): List<List<Pegs.Peg>> { val pool = some.shuffled(rng); val out = ArrayList<List<Pegs.Peg>>()
            fun add(test: (List<Pegs.Peg>, Set<Kind>) -> Boolean) { out += pool.first { q -> val n = Pegs.names(q); test(q, n) && clear(q) && out.none { Pegs.twins(it, q) } } }
            if (c.holds) { val k = if (c.words.isEmpty()) c.kind else Kind.SQUARE; add { q, n -> top(n) == k && c.about(q) }; add { q, n -> c.then in n && !c.about(q) || c.words.isNotEmpty() && top(n) == c.then }; repeat(2) { add { q, n -> c.then !in n && out.none { top(Pegs.names(it)) == top(n) } } } }
            else { add { q, _ -> c.breaks(q) }; add { q, n -> c.about(q) && c.then in n }; repeat(2) { i -> add { q, n -> !c.about(q) && (i == 0 || out.none { top(Pegs.names(it)) == top(n) }) } } }
            return out.shuffled(rng) }
    }
}

/** A cork board with squared paper pinned to it. */
private object Cork { val ground = Color(0xFFE8CB9F); val speck = Color(0xFFD3AE7A); val ink = Color(0xFF2B1A0C); val glow = Color(0xFF8C1D40); val card = Color(0xFFFFFDF6); val edge = Color(0xFFCBB38C); val rule = Color(0xFFBFD6E6); val sheet = Color(0xFFFCFEFF); val fill = Color(0xFFFFC94D); val pin = Color(0xFFD6253C); val main = Color(0xFF8C1D40); val holds = Color(0xFF1E6B3A) }
private fun DrawScope.cork() { drawRect(Cork.ground); for (i in 0..70) { val o = Offset(size.width * ((i * 0.6180f + 0.03f) % 1f), size.height * ((i * 0.7549f + 0.05f) % 1f)); drawCircle(Cork.speck.copy(alpha = 0.55f), (1.5f + i % 3).dp.toPx(), o) } }
private fun DrawScope.pin(o: Offset) { drawCircle(Color.Black.copy(alpha = 0.22f), 6.dp.toPx(), o + Offset(2f, 5f)); drawCircle(Cork.pin, 6.dp.toPx(), o); drawCircle(Color.White.copy(alpha = 0.7f), 1.8.dp.toPx(), o - Offset(1.8.dp.toPx(), 1.8.dp.toPx())) }

/** The two sides of a tear down the middle of a card. */
private fun rip(left: Boolean) = GenericShape { s, _ -> val n = 7; val x = { i: Int -> s.width * (if (i % 2 == 0) 0.53f else 0.485f) }; if (left) { moveTo(-s.width, -s.height); lineTo(x(0), -s.height) } else { moveTo(s.width * 2, -s.height); lineTo(x(0), -s.height) }; for (i in 0..n) lineTo(x(i), s.height * i / n); lineTo(x(n), s.height * 2); lineTo(if (left) -s.width else s.width * 2, s.height * 2); close() }
private val RIPS = listOf(rip(true), rip(false))
@Composable private fun Face(text: String, hot: Boolean, holds: Boolean, modifier: Modifier) = Box(modifier.fillMaxWidth().drawBehind { val r = CornerRadius(10.dp.toPx()); drawRoundRect(Color(0xFF6B4A1F).copy(alpha = 0.22f), Offset(0f, 4.dp.toPx()), size, r); drawRoundRect(Cork.card, cornerRadius = r); drawRoundRect(if (hot) Cork.glow else Cork.edge, cornerRadius = r, style = Stroke((if (hot) 3f else 1.2f).dp.toPx())); pin(Offset(size.width / 2, 3.dp.toPx()))
        if (holds) { val o = Offset(size.width - 20.dp.toPx(), 2.dp.toPx()); val z = 6.dp.toPx(); drawCircle(Cork.holds, 12.dp.toPx(), o); drawPath(outline(listOf(o + Offset(-z, 0f), o + Offset(-z * 0.2f, z * 0.8f), o + Offset(z, -z * 0.8f)), false), Color.White, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }.padding(horizontal = 16.dp, vertical = 13.dp)) { Say(text, Modifier.fillMaxWidth(), sans(19.sp, Cork.ink, FontWeight.SemiBold), Cork.glow) }
/** The claim on its card. [torn] from 0 to 1 pulls the two halves apart. */
@Composable private fun ClaimCard(text: String, torn: Float, hot: Boolean, holds: Boolean) = Box(Modifier.fillMaxWidth()) { if (torn <= 0f) Face(text, hot, holds, Modifier) else for (i in 0..1) { val d = if (i == 0) -1f else 1f
    Face(text, false, false, (if (i == 0) Modifier else Modifier.clearAndSetSemantics { }).graphicsLayer { rotationZ = 2.6f * d * torn; translationX = 5.dp.toPx() * d * torn; translationY = 3.dp.toPx() * torn; shape = RIPS[i]; clip = true }) } }

/** A square of squared paper turned by [deg], with one shape from its corners' counted places. [ring]: this is the one that breaks the claim. [open]: its marks show, and with [sticks] its diagonals too. */
private fun DrawScope.scrap(c: Offset, s: Float, q: List<Pegs.Peg>, deg: Double, lift: Float, chosen: Boolean, ring: Boolean, open: Boolean, sticks: Boolean, dim: Float) { val o = c - Offset(0f, 5.dp.toPx() * lift); val half = HALF.toFloat(); val m = middle(q); val cell = s / (2 * half)
    rotate(-deg.toFloat(), o) { val a = o - Offset(s / 2, s / 2); drawRect(Color(0xFF6B4A1F).copy(alpha = 0.24f), a + Offset(1f, (3 + 7 * lift).dp.toPx()), Size(s, s)); drawRect(Cork.sheet, a, Size(s, s)); for (i in 0..4) { val x = (i - m.x).toFloat() * cell; val y = (m.y - i).toFloat() * cell; if (x > -s / 2 && x < s / 2) drawLine(Cork.rule, Offset(o.x + x, a.y), Offset(o.x + x, a.y + s), 1.2.dp.toPx()); if (y > -s / 2 && y < s / 2) drawLine(Cork.rule, Offset(a.x, o.y + y), Offset(a.x + s, o.y + y), 1.2.dp.toPx()) }
        if (chosen || ring) drawRect(Cork.glow, a - Offset(2.dp.toPx(), 2.dp.toPx()), Size(s + 4.dp.toPx(), s + 4.dp.toPx()), style = Stroke(4.dp.toPx())); if (ring) drawRect(Cork.glow, a - Offset(8.dp.toPx(), 8.dp.toPx()), Size(s + 16.dp.toPx(), s + 16.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx())))) }
    val plot = Plot(Rect(o.x - s / 2, o.y - s / 2, o.x + s / 2, o.y + s / 2), Span(P(-half.toDouble(), -half.toDouble()), P(half.toDouble(), half.toDouble()))); val ps = laid(q, deg); val t = ps.map(plot::at); drawPath(outline(t), Cork.fill.copy(alpha = 0.55f))
    if (open && sticks) for (i in 0..1) drawLine(if (i == 0) Wood.goldDark else Wood.red, t[i], t[i + 2], 3.dp.toPx(), StrokeCap.Round); if (open) marks(plot, ps, vows(ps), if (sticks) setOf(Mark.CORNERS) else setOf(Mark.EQUAL, Mark.CORNERS), nook = 9.dp); drawPath(outline(t), Wood.thread, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)); for (p in t) drawCircle(Wood.thread, 3.6.dp.toPx(), p)
    if (dim > 0f) rotate(-deg.toFloat(), o) { drawRect(Cork.ground.copy(alpha = 0.5f * dim), o - Offset(s / 2, s / 2), Size(s, s)) } }
/** From the middle of a paper to its edge, in squares. The shape lies in the middle, so four squares across still leave a margin. */
private const val HALF = 2.35
private fun middle(q: List<Pegs.Peg>) = P((q.minOf { it.x } + q.maxOf { it.x }) / 2.0, (q.minOf { it.y } + q.maxOf { it.y }) / 2.0)
/** The corners as they lie on the board, turned by [deg] about the middle of their paper. */
private fun laid(q: List<Pegs.Peg>, deg: Double) = middle(q).let { m -> q.map { spin(it.p - m, P.O, deg) } }

/** Three claims, one after another, on a cork board. A claim falls when one shape is laid on it that does what the claim asks and is not what it says. */
@Composable internal fun BreakTheClaim(stage: Stage) { val claims = remember { Claim.three(stage.rng) }; var step by remember { mutableIntStateOf(0) }; val c = claims[step]; val four = remember(step) { Claim.deal(c, stage.rng) }; val degs = remember(step) { List(4) { i -> (3 + 9 * stage.rng.nextDouble()) * if ((i + step) % 2 == 0) 1 else -1 } }
    var pick by remember(step) { mutableIntStateOf(-1) }; var said by remember(step) { mutableStateOf<Int?>(null) }; var held by remember(step) { mutableIntStateOf(-1) }; var finger by remember { mutableStateOf(Offset.Zero) }; var over by remember { mutableStateOf(false) }; val still = LocalStill.current; val sound = LocalSounds.current; val buzz = rememberBuzz(); val torn = remember(step) { Animatable(0f) }
    LaunchedEffect(step) { stage.asked() }; LaunchedEffect(said) { if (said != null && !c.holds) { if (still) torn.snapTo(1f) else torn.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) } }
    val breaker = four.indexOfFirst { c.breaks(it) }; val sticks = c.words.any { it.sticks }
    fun answer(i: Int) { if (said != null) return; said = i; pick = -1; val q = four.getOrNull(i); val given = c.given(q); if (given == c.answer) sound.good() else sound.thud(); buzz(); stage.answered(Told(if (c.words.isEmpty()) Fam.EVERY else Fam.MUST, if (c.words.isEmpty()) 0.45 else 0.6, c.answer, c.bugs), given, guess = 0.2, look = q?.let { Look.of(laid(it, degs[i]), room = 2 * HALF, marked = 0.0) }, stage = 3) }
    val under = if (said != null) c.more(four.getOrNull(said!!)) else if (c.then == Kind.KITE || c.kind == Kind.KITE) "Kite: two pairs of equal neighbours." else if (sticks && step == 0) "A diagonal joins two opposite corners." else ""
    Box(Modifier.fillMaxSize().drawBehind { cork() }) { Bay(if (said == null) "Lay on the claim a shape that 'breaks' it, or say that nothing can." else c.tell(four.getOrNull(said!!)), under, ink = Cork.ink, glow = Cork.glow, pad = { Box(Modifier.heightIn(min = 62.dp), Alignment.Center) {
        if (said != null) MainButton(if (step < 2) "Next claim" else "Done", { if (step < 2) step++ else stage.done() }, color = Cork.main) else if (pick >= 0) MainButton("This one breaks it", { answer(pick) }, color = Cork.main) else Side { Pick("Nothing can break it") { answer(-1) } } } }) {
        Column(Modifier.tall(470, 1.2f).fillMaxWidth(), Arrangement.spacedBy(12.dp)) { ClaimCard(c.say, torn.value, over, said != null && c.holds)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val s = minOf(w / 2, h / 2) / 1.17f; val d = LocalDensity.current; val at = List(4) { i -> Offset(w * (0.25f + 0.5f * (i % 2)), h * (0.25f + 0.5f * (i / 2))) }; val lift = List(4) { i -> animateFloatAsState(if (i == held || i == pick) 1f else 0f, if (still) snap() else tween(160), label = "lift").value }
                Canvas(Modifier.fillMaxSize().testTag("claims").semantics { contentDescription = "Four shapes on squared paper" }.finger(onDown = { o -> val i = at.indices.minBy { (at[it] - o).getDistance() }; if (said != null || (at[i] - o).getDistance() > s * 0.62f) false else { held = i; finger = at[i]; true } }, onMove = { _, by -> finger += by; val now = finger.y < s * 0.1f; if (now != over) { over = now; buzz() } },
                    onUp = { _, tapped -> val i = held; val on = over; held = -1; over = false; if (tapped) { pick = if (pick == i) -1 else i; sound.pop() } else if (on) answer(i) })) {
                    for (i in four.indices.sortedBy { if (it == held) 1 else 0 }) { val ring = said != null && i == breaker; val told = said == i; scrap(if (i == held) finger else at[i], s, four[i], degs[i], lift[i], i == pick || told, ring, ring || told, sticks, if (said != null && !ring && !told && !(c.holds && said == -1)) 1f else 0f) } }
                if (said == null) for (i in 0..3) QuietSpot("shape ${i + 1}: " + Claim.corners(four[i]).let { b -> Vow.entries.filter { b keeps it }.joinToString(", ") { it.order } }.ifEmpty { "nothing special" } + if (i == pick) ", chosen" else "", at[i], with(d) { s.toDp() }) { pick = if (pick == i) -1 else i } } } } } }
