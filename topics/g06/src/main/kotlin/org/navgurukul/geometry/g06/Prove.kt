package org.navgurukul.geometry.g06

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.Written
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Arrows
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.min

/** One straight snip takes one corner off: one corner goes, two come. [n] is what is asked about; [back] asks how many there were. */
class Snip(val n: Int, val back: Boolean) : Problem { override val family = COUNT_NAME; override val difficulty = if (back) 0.65 else 0.45; override val answer = "${if (back) n - 1 else n + 1}"; override val bugAnswers = emptyMap<String, String>() }
/** The most sides that two triangles can share, or whether they could share more. */
class MostSides(val could: Boolean) : Problem { override val family = COUNT_NAME; override val difficulty = 0.6; override val answer = if (could) "no" else "6"; override val bugAnswers = emptyMap<String, String>() }
/** Three true sides, very long and very thin, told in words. */
class Told(override val family: String, override val answer: String, override val difficulty: Double, override val bugAnswers: Map<String, String>) : Problem

/** The figures after one snip at corner [i]. */
internal fun snipped(ps: List<P>, i: Int, a: Double = 0.3, b: Double = 0.34): List<P> { val n = ps.size; val v = ps[i]; return ps.take(i) + along2(v, ps[(i + n - 1) % n], a) + along2(v, ps[(i + 1) % n], b) + ps.drop(i + 1) }
private fun along2(a: P, b: P, t: Double) = a + (b - a) * t

@Composable internal fun Proof(stage: Stage) { val way = remember { stage.rng.nextInt(3) }; when (way) { 0 -> Snips(stage); 1 -> TwoPapers(stage); else -> Later(stage) } }

@Composable private fun Snips(stage: Stage) { val asks = remember { listOf(Snip(3, false), Snip(5, false), Snip(8, true)) }; var i by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; val said = remember { mutableStateListOf<String>() }; val sound = LocalSounds.current; LaunchedEffect(i) { stage.asked() }
    if (i < 3) { Table(when (i) { 0 -> "One straight snip takes the 'tip' off a paper triangle. How many sides now?"; 1 -> "The same snip, on a paper with 'five' sides. How many now?"; else -> "After one such snip, 'eight' sides are left. How many were there?" }, pad = { MathKeys(typed, { typed = it }, keys = listOf("1 2 3 4 5", "6 7 8 9 0 del"), max = 2); MainButton("That many", { val p = asks[i]; val g = "${typed.toInt()}"; said += g; if (g == p.answer) sound.good(); stage.answered(p, g, stage = 2); typed = ""; i++ }, enabled = (typed.toIntOrNull() ?: 0) > 0) }) {
        Folded(i, Modifier.fillMaxWidth().tall(170, 1.7f)); Written(typed) } }
    else { val ok = asks.indices.count { said[it] == asks[it].answer }; val grew = asks.joinToString { if (it.back) "${it.answer} to ${it.n}" else "${it.n} to ${it.answer}" }; Table(if (ok == 3) "$grew. One corner goes and 'two' come, every time." else "The snip takes 'one' corner and leaves 'two': $grew.", pad = { MainButton("Done", { stage.done(Keepsake("Snip the tip off one corner, and the shape has 'one more' side.", "n sides → n + 1 sides", "8 sides left means there were 7.")) }) }) {
        for (n in listOf(3, 5, 7)) { val base = remember(n) { ring(n, 0, true, stage.rng).ps }; val cutAt = remember(n) { corners(base).let { c -> c.indices.minBy { c[it] } } }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Swatch(Edge(base), "$n sides", Modifier.weight(1f), tall = 104.dp * LocalRoomy.current, fill = Shop.teal, note = "$n sides", noteOn = true) {}; Swatch(Edge(snipped(base, cutAt)), "${n + 1} sides", Modifier.weight(1f), tall = 104.dp * LocalRoomy.current, fill = Shop.madder, note = "${n + 1} sides", noteOn = true) {} } } } } }
/** Shears at the start of a cut, and no paper: the learner pictures that. */
@Composable private fun Folded(i: Int, modifier: Modifier) { val c = listOf(Shop.teal, Shop.madder, Shop.marigold)[i]; Canvas(modifier.semantics { contentDescription = "Scissors on an empty table. Picture the paper in your mind" }) { wood(Rect(Offset.Zero, size)); val dp = density; val y = size.height / 2; val x = size.width * 0.44f
        drawLine(Shop.chalk, Offset(x + 34 * dp, y), Offset(size.width - 22 * dp, y), 3 * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(11 * dp, 8 * dp)))
        for (s in listOf(-1f, 1f)) { drawLine(Color.Black.copy(alpha = 0.18f), Offset(x - 26 * dp, y - s * 9 * dp + 4 * dp), Offset(x + 40 * dp, y + s * 13 * dp + 4 * dp), 8 * dp, StrokeCap.Round); drawLine(Color(0xFFE4E9EF), Offset(x - 26 * dp, y - s * 9 * dp), Offset(x + 40 * dp, y + s * 13 * dp), 8 * dp, StrokeCap.Round); drawCircle(c, 15 * dp, Offset(x - 42 * dp, y - s * 17 * dp), style = Stroke(7 * dp)) }
        drawCircle(Shop.brassDark, 4.5f * dp, Offset(x - 2 * dp, y)) } }

/** Two windows of coloured paper. How many sides can the part they share have? */
@Composable private fun TwoPapers(stage: Stage) { val rng = stage.rng; val a = remember { tri(60.0, 60.0, 178.0).let { e -> val c = centroid(e.ps); e.ps.map { it - c } } }; val b = remember { tri(rng.nextDouble(54.0, 62.0), rng.nextDouble(58.0, 66.0), 172.0).let { e -> val c = centroid(e.ps); e.ps.map { it - c } } }
    val start = remember { laidOn(a, b, rng) }; var at by remember { mutableStateOf(start.first) }; var turn by remember { mutableStateOf(start.second) }; var most by remember { mutableIntStateOf(0) }; var beat by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; var size by remember { mutableStateOf(IntSize(1, 1)) }; var moved by remember { mutableStateOf(false) }
    fun kept(c: P, deg: Double) = onSheet(b, c, deg)
    val top = remember(at, turn) { val d = kept(at, turn); b.map { spin(it, P.O, turn) + d } }; val both = remember(top) { overlap(a, top) }; val n = both.size; var could by remember { mutableStateOf<String?>(null) }; val buzz = rememberBuzz(); val p = remember { MostSides(false) }; val q = remember { MostSides(true) }
    LaunchedEffect(n) { if (n > most) { most = n; if (n > 3) buzz() } }; LaunchedEffect(beat) { stage.asked() }
    fun move(d: P) { moved = true; at = kept(kept(at, turn) + d, turn) }
    Table(when { beat == 0 -> "Move the blue paper. How many sides can the 'shared' part have?"; could == null -> "You found '$most' sides. Could two triangles ever share 'seven'?"; could == "no" -> "Right. Each of the six sides gives the shared part 'one' side at most."; else -> "There are only 'six' sides in all, and each gives the shared part one at most." },
        pad = { if (beat == 0) { Slide(((turn + 180) / 360).toFloat(), "turn", "Turn the blue paper") { moved = true; turn = it * 360.0 - 180 }; MainButton("$most is the most", { stage.answered(p, "$most", look = Look.of(top), stage = 2); if ("$most" == p.answer) sound.good(); beat = 1 }, enabled = most > 0 && moved) }
            else if (could == null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Choice("Yes, seven", Modifier.weight(1f)) { could = "yes"; stage.answered(q, "yes", guess = 0.5, stage = 3) }; Choice("No, never", Modifier.weight(1f)) { could = "no"; sound.good(); stage.answered(q, "no", guess = 0.5, stage = 3) } } else MainButton("Done", { stage.done(Keepsake("Two triangles can share a part with '6' sides, and never more.", "3 sides + 3 sides", "A six-pointed star shows it.")) }) }) {
        val end = could != null; val show = if (end) b.map { spin(it, P.O, 180.0) } else top; val share = if (end) overlap(a, show) else both
        // Lower on a short phone while the arrows stand below it, so that all four can be seen.
        Box(Modifier.fillMaxWidth().tall(if (beat == 0 && LocalRoomy.current < 0.95f) 250 else 330).onSizeChanged { size = it }) { val view = { z: Size -> View(Offset(z.width / 2, z.height / 2 + 14 * z.height / 330f), min(z.width, z.height) / 300f) }; var hold by remember { mutableStateOf(false) }
            Canvas(Modifier.fillMaxSize().testTag("papers").semantics { contentDescription = "Two paper triangles. " + countOf(share) }.finger({ o -> hold = beat == 0 && holds(top, view(Size(size.width.toFloat(), size.height.toFloat())).back(o)); true }, onMove = { _, by -> if (hold) { val k = view(Size(size.width.toFloat(), size.height.toFloat())).k; move(P((by.x / k).toDouble(), (-by.y / k).toDouble())) } })) { val v = view(this.size); drawRect(Color(0xFFFBF7EF)); drawRect(Shop.muted.copy(alpha = 0.25f), style = Stroke(2.dp.toPx()))
                val f = pathOf(a.map { v.at(it) }, true); val g = pathOf(show.map { v.at(it) }, true); drawPath(f, Color(0xFFF3A6A0), blendMode = BlendMode.Multiply); drawPath(g, Color(0xFF92C9DD), blendMode = BlendMode.Multiply); drawPath(f, Shop.madder.copy(alpha = 0.6f), style = Stroke(1.6.dp.toPx())); drawPath(g, Shop.indigo.copy(alpha = 0.6f), style = Stroke(1.6.dp.toPx()))
                if (share.size > 2) drawPath(pathOf(share.map { v.at(it) }, true), Shop.ink, style = Stroke(3.5.dp.toPx(), join = StrokeJoin.Miter)).also { for (c in share) drawCircle(Shop.ink, 4.dp.toPx(), v.at(c)) } } }
        if (beat == 0) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, androidx.compose.ui.Alignment.CenterVertically) { org.navgurukul.geometry.kit.T(countOf(both), org.navgurukul.geometry.kit.sans(androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp), Shop.ink, androidx.compose.ui.text.font.FontWeight.Bold), Modifier.weight(1f).padding(end = 14.dp)); Arrows("the blue paper") { x, y -> move(P(9 * x, 9 * y)) } } } }

/** Told in words, a while later: the thin one, the soft one, and a pentagon no book would print. */
@Composable private fun Later(stage: Stage) { var beat by remember { mutableIntStateOf(0) }; var said by remember { mutableStateOf<String?>(null) }; val sound = LocalSounds.current; LaunchedEffect(beat) { stage.asked() }
    val thin = remember { Told(IS_IT, "yes", 0.5, mapOf(NEEDS_FAT to "no", NEEDS_LEVEL to "no", NEEDS_MATCH to "no")) }; val soft = remember { Told(WHAT_BROKE, STRAIGHT, 0.5, mapOf(POINTS_DO to NONE)) }
    val long = remember { val y = (90.0 * 90 + 2.0 * 2 - 91.0 * 91) / (2 * 2); val x = kotlin.math.sqrt(90.0 * 90 - y * y); Edge(listOf(P(0, 0), P(0, 2), P(x, y))) }
    when (beat) {
        0 -> Table(if (said == null) "Straight sides of 2, 90 and 91 cm, point 'down'. A triangle?" else "Three straight sides that close: 'yes'. Its corners are about ${degrees(long.ps)}.", pad = { if (said == null) YesNo { said = it; if (it == "yes") sound.good(); stage.answered(thin, it, guess = 0.5, stage = 2) } else MainButton("Next", { said = null; beat = 1 }) }) { Sticks(said != null, long) }
        1 -> Table(if (said == null) "Closed, level, three sides, but 'one' corner is soft. Which word fails?" else if (said == STRAIGHT) "Yes. Where the corner is soft, the edge 'bends'." else "It is 'straight' that fails: at a soft corner the edge bends.", pad = { if (said == null) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (w in listOf(CLOSED, STRAIGHT, THREE)) Word(w, Lit.OFF, Modifier.weight(1f)) { said = w; if (w == STRAIGHT) sound.good(); stage.answered(soft, w, guess = 0.25, stage = 2) } }; QuietButton("None: it is a triangle", { said = NONE; stage.answered(soft, NONE, guess = 0.25, stage = 2) }) } else MainButton("Next", { said = null; beat = 2 }) }) {
            if (said != null) Laid(Edge(tri(60.0, 60.0).ps, soft = mapOf(2 to 16.0)).let { e -> val c = e.middle; e.map { it - c } }, Modifier.fillMaxWidth().tall(300)) else Covered(Modifier.fillMaxWidth().tall(260)) }
        else -> Strange(stage) { ps -> stage.done(Keepsake("A name asks only about the 'edge'.", "5 straight sides, closed: pentagon", "Yours had corners of " + whole(corners(ps)).joinToString(", ") { "$it°" } + ".")) } } }
/** Something under a cloth: it is told in words, not shown. */
@Composable private fun Covered(modifier: Modifier) { val cloth = rememberWeave(Shop.indigo, Shop.motif); Canvas(modifier.semantics { contentDescription = "Something lies under a cloth" }) { wood(Rect(Offset.Zero, size)); val dp = density; val h = size.height - 44 * dp; val w = min(size.width - 60 * dp, h * 1.35f); val r = Rect(center - Offset(w / 2, h / 2), Size(w, h))
    rotate(-4f) { drawRect(Color.Black.copy(alpha = 0.22f), r.topLeft + Offset(3 * dp, 6 * dp), r.size); drawRect(cloth, r.topLeft, r.size); drawRect(Shop.motif.copy(alpha = 0.8f), r.topLeft + Offset(6 * dp, 6 * dp), Size(w - 12 * dp, h - 12 * dp), style = Stroke(1.5f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * dp, 5 * dp))))
        // A soft lump in the middle, with no edge to read.
        drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = 0.26f), 0.6f to Color.White.copy(alpha = 0.10f), 1f to Color.Transparent, center = center - Offset(8 * dp, 10 * dp), radius = h * 0.42f), h * 0.42f, center - Offset(8 * dp, 10 * dp)) } } }
@Composable private fun YesNo(onSay: (String) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Choice("Yes", Modifier.weight(1f)) { onSay("yes") }; Choice("No", Modifier.weight(1f)) { onSay("no") } }
/** The same triangle with its last corner straight below the middle of the side across from it. */
internal fun hung(e: Edge): Edge { val m = (e.ps[0] + e.ps[1]) / 2.0; val d = e.ps[2] - m; val l = d.len; return e.map { val q = it - m; P((-d.y * q.x + d.x * q.y) / l, -(d.x * q.x + d.y * q.y) / l) } }
/** Three sticks: loose, or closed up point down, all to one scale. The short one is as thin as it would be. */
@Composable private fun Sticks(closed: Boolean, long: Edge) { val set = rememberGeo(); Canvas(Modifier.fillMaxWidth().tall(330).semantics { contentDescription = if (closed) "The three sticks, closed up: very long and very thin" else "Three sticks, of 2, 90 and 91 centimetres" }) { wood(Rect(Offset.Zero, size)); val dp = density; val k = (size.height - 40 * dp) / 91
    if (!closed) { listOf(91.0, 90.0, 2.0).forEachIndexed { i, l -> val x = size.width * (0.22f + 0.27f * i); drawLine(listOf(Shop.madder, Shop.teal, Shop.indigo)[i], Offset(x, 20 * dp), Offset(x, 20 * dp + (l * k).toFloat()), 5 * dp); set.set("${l.toInt()} cm", display(17.sp, Shop.ink)).draw(this, Offset(x + 7 * dp, 16 * dp + (if (i == 2) 0f else 130 * dp))) } }
    else { val up = hung(long); val v = View(Offset(size.width / 2, 20 * dp + (up.ps.maxOf { it.y } * k).toFloat()), k); val c = listOf(Shop.indigo, Shop.madder, Shop.teal); for (i in 0..2) drawLine(c[i], v.at(up.ps[i]), v.at(up.ps[(i + 1) % 3]), 2.5f * dp); drawCircle(Shop.ink, 16 * dp, v.at(up.ps[2]), style = Stroke(1.5f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * dp, 3 * dp)))) } } }

/** Draw a five-sided shape that no book would print. */
@Composable private fun Strange(stage: Stage, onEnd: (List<P>) -> Unit) { var ink by remember { mutableStateOf<Drawn?>(null) }; var taps by remember { mutableStateOf(false) }; var done by remember { mutableStateOf(false) }; var wipe by remember { mutableIntStateOf(0) }; val sound = LocalSounds.current; val p = remember { Told(DRAW_TO_ORDER, "5 corners", 0.5, mapOf(SKIPS_INNER to "6 corners", REGULAR_ONLY to "5 corners, neat")) }
    val q = (ink as? Drawn.Poly)?.takeIf { it.closed && it.ps.size > 2 && simple(it.ps) }?.ps; val neat = q != null && q.size == 5 && alike(q, 0.22) && corners(q).let { it.max() - it.min() < 22 }
    Table(when { done && q!!.size == 5 && !neat -> "Five straight sides, closed: a 'pentagon', and a wild one."; done && neat -> "A 'pentagon', but a neat one. Books print that one often."; done -> "Yours has ${q!!.size} corners, so it is ${article(q.size.coerceIn(3, 12))}. A 'pentagon' has 5."; ink == null -> "Draw a 'pentagon' that no book would print."; q == null -> "I cannot follow that edge home. Draw it again, a little bigger."; else -> "I see its corners. Is this the one?" },
        pad = { if (done) MainButton("Done", { onEnd(q!!) }) else { MainButton("This is mine", { done = true; val g = "${q!!.size} corners" + if (neat) ", neat" else ""; if (g == p.answer) sound.good(); stage.answered(p, g, look = Look.of(q), stage = 2) }, enabled = q != null); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton(if (taps) "Draw with a finger" else "Tap corners instead", { taps = !taps; ink = null }); if (taps && ink != null) QuietButton("Rub out", { ink = null; wipe++ }) } } }) {
        if (done) Laid(Edge(q!!).let { e -> val c = e.middle; e.map { it - c } }, Modifier.fillMaxWidth().tall(380), Shop.indigo) else Slate(Modifier.fillMaxWidth().tall(380), wipe, taps) { ink = it } } }
