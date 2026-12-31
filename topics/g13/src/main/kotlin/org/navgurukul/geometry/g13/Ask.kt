package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

// One question at a time, each family in its own scene. After an answer the scene itself shows what that answer would mean.

/** [ps] turned to stretch this learner's eye, and as big as the place allows. */
internal fun Stage.sit(ps: List<P>, wide: Double, high: Double = wide, tilt: Double = 0.0): List<P> { val look = pose().let { if (it.tilt < tilt) it.copy(tilt = tilt) else it }; return fitted(look.pose(ps, rng), wide, high) }

internal fun groundOf(q: Q) = when (q) { is InsideTotal -> if (q.ps == null) Ground.MARBLE else groundOf(q.skin); is Missing -> groundOf(q.skin); is TurnTotal -> groundOf(q.skin); is NeatCorner -> Ground.YARD; is Post -> Ground.SHOP; is EqualSides -> Ground.TURF; is Pave -> Ground.SHOP }
/** The figure of a question as it is drawn; null when it is only told in words. */
private fun figureOf(stage: Stage, q: Q): List<P>? = when (q) { is InsideTotal -> q.ps?.let { stage.sit(it, 262.0, 262.0, q.tilt) }; is Missing -> if (q.words != null) null else stage.sit(q.ps, 262.0, 262.0, q.tilt); is TurnTotal -> stage.sit(q.ps, 200.0, 200.0, q.tilt)
    is NeatCorner -> if (q.words) null else stage.sit(regular(q.n), 230.0, 230.0, q.tilt); is Post -> { val a = stage.rng.nextDouble() * 360; ring(q.laid, 1.0, a).first() }; is EqualSides -> stage.sit(q.ps, 210.0, 250.0, q.tilt); is Pave -> stage.sit(q.ps, 190.0, 190.0, q.tilt) }
/** Tiles of these numbers of sides round a post at O, one after the other, starting in direction [from]. */
internal fun ring(ns: List<Int>, side: Double, from: Double): List<List<P>> { var a = from; return ns.map { n -> tile(n, side).turnedBy(a).also { a += cornerOf(n) } } }

@Composable
internal fun AskView(stage: Stage, q: Q, helps: Boolean = true, onDone: () -> Unit) {
    var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; var hints by remember { mutableIntStateOf(0) }; var verdict by remember { mutableStateOf(false) }; val sounds = LocalSounds.current
    val fig = remember { figureOf(stage, q) }; val reasons = remember { (q as? Pave)?.reasons?.shuffled(stage.rng) ?: emptyList() }; LaunchedEffect(Unit) { stage.asked() }
    fun answer(text: String, right: Boolean = text == q.answer) { if (given != null) return; given = text; if (right) sounds.good() else sounds.thud()
        stage.answered(q, text, right, hints = hints, guess = if (q.choices.isEmpty()) 0.0 else if (q is Pave && q.why) 1.0 / 6 else 0.5, look = fig?.let { Look.of(it, marked = if (q is EqualSides && !q.ticks) 0.0 else 1.0, others = if (q is Post) q.laid.size - 1 else 0) }, stage = q.stage, turned = 0.0) }
    val said = given; val slip = fig == null; val text = q.say(stage.depth)
    // Told only in words: what is known lies on a card, and the question stays on top.
    val (facts, wanted) = remember { cardOf(text) }; val growth = remember { fig?.let { Growth(it, 3) } }
    val top = if (said != null) told(q, said) else if (verdict) "Yes. And what makes you 'sure'?".let { if (q.answer == "no") "Right, it can't. What makes you 'sure'?" else it } else if (slip) wanted else text
    Deck(top, groundOf(q), under = if (said == null && hints > 0) q.hints[hints - 1] else "", lines = if (said == null && hints > 0) 3 else 2, pad = {
        val nudge = @Composable { if (helps && hints < q.hints.size) Tab(if (hints == 0) "Nudge" else "More", says = "Give me a nudge") { hints++ } }
        when { said != null -> { Sum(q.sum); Go("Go on", onClick = onDone) }
            q is Pave && verdict -> for ((id, t) in reasons) Tab(t, wide = 300.dp) { answer(if (id == "fits") q.answer else "${q.answer} $id", id == "fits") }
            q.choices.isNotEmpty() -> Bar { for ((id, t) in q.choices) Tab(t, wide = 96.dp) { if (q is Pave && q.why && id == q.answer) verdict = true else answer(id) }; nudge() }
            else -> Typing(typed, q.unit, { typed = it }, extra = nudge) { answer("$it") } } }) {
        val k by rememberRun(said, stage.still, 1900, on = said != null); val set = rememberGeo()
        if (slip && said == null) Say(facts, Modifier.align(Alignment.Center).padding(horizontal = 30.dp).widthIn(max = 420.dp).background(Color(0xFFFFFCF2), RoundedCornerShape(12.dp)).padding(20.dp), sans(20.sp, Hue.ink, FontWeight.Medium, TextAlign.Start), Hue.coral)
        else Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (said == null) picture(q) else if (said == q.answer) "The picture shows it: ${q.sum}" else "The picture shows what this answer would mean" }) { show(q, fig, said, if (said == null) 0f else k, set, growth) } } }

/** What is known, and what is asked: the last sentence. */
internal fun cardOf(text: String): Pair<String, String> = text.lastIndexOf(". ").let { i -> if (i < 0) "" to text else text.take(i + 1) to text.drop(i + 2) }
/** Told without a picture. */
internal fun toldOnly(q: Q) = when (q) { is InsideTotal -> q.ps == null; is Missing -> q.words != null; is NeatCorner -> q.words; else -> false }

/** What the picture shows, for someone who cannot see it. */
private fun picture(q: Q): String = when (q) { is InsideTotal -> "${q.skin.what.replaceFirstChar { it.uppercase() }} with ${q.n} corners" + if (q.dent) ", one of them pointing in." else "."; is Missing -> "${q.skin.what.replaceFirstChar { it.uppercase() }} with corners " + q.cs.mapIndexed { i, c -> if (i == q.ask) "unknown" else "$c degrees" }.joinToString(", ") + "."
    is TurnTotal -> if (q.last) "A way round with turns of " + q.ts.drop(1).joinToString(", ") { if (it < 0) "${-it} degrees the other way" else "$it degrees" } + ", and one unknown turn." else "${q.skin.what.replaceFirstChar { it.uppercase() }} with ${q.n} corners, and someone about to go round it."; is NeatCorner -> if (q.find) "One corner of ${q.inside} degrees. A cloth hides the rest." else "A shape with ${q.n} equal sides."
    is Post -> "Round a post lie tiles with " + q.laid.joinToString(", ") { "$it sides" } + ". One place is empty."; is EqualSides -> "${q.n} equal sticks in a closed shape."; is Pave -> "One tile with ${q.ps.size} corners: " + (if (q.kind == Kind13.REGULAR) "all equal." else wholeCorners(q.ps).joinToString(", ") { "$it degrees" } + ".") }

/** What someone's answer would mean. Two short sentences at most. */
internal fun told(q: Q, given: String): String { val n = given.toIntOrNull() ?: 0; val right = given == q.answer; return when (q) {
    is InsideTotal -> if (right) (if (q.find) "Yes. ${q.n - 2} pieces, and always 'two' more sides than pieces." else "Yes. ${q.n - 2} pieces, and each makes a half turn.") else if (q.find) (if (n >= 3) "$n sides would make ${insideTotal(n)}°. Sides are 'two' more than pieces." else "Nothing closes with fewer than 3 sides. Count the 'pieces' first.")
        else if (n == 180 * q.n) "$n° counts the tips in the 'middle' too: 360° too much." else if (n == 180 * (q.n - 3)) (if (q.n == 4) "One cut leaves 'two' pieces, not one." else "${q.n - 3} cuts leave '${q.n - 2}' pieces, not ${q.n - 3}.") else if (n == 360) "360° is the turn 'outside'. Inside are ${q.n - 2} pieces of '180°'." else "Cut from corner to corner: '${q.n - 2}' pieces, and each makes 180°."
    is Missing -> { val all = insideTotal(q.n); if (right) "Yes. Now all ${q.n} make $all° together." else if (q.dent && n == 360 - q.truth) "$n° is on the 'other' side. Inside is the rest of a full turn." else "With $n° the ${q.n} corners would make ${q.rest + n}°. They must make '$all°'." }
    is TurnTotal -> if (right) (if (q.last) "Yes. Home again, facing the same way: '360°' in all." else if (q.times > 1) "Yes. Longer sides, but the same turns." else "Yes. One full turn, whatever the shape.") else if (q.last) "With $n° the turns would make ${q.rest + n}°. Once round is always '360°'." else if (n == insideTotal(q.n)) "$n° is 'inside'. The turns outside close into one disc: 360°." else "Look: all the turns close into 'one' full disc, 360°."
    is NeatCorner -> if (right) (if (q.find) "Yes. ${q.n} turns of ${q.outside}° bring it home." else "Yes. It turns ${q.outside}° outside, so ${q.inside}° is left inside.") else if (q.find && n < 3) "Nothing closes with fewer than 3 sides." else if (q.find) { val all = n * q.outside; if (all < 360) "$n sides turn only $all° round, so it stays 'open'." else "$n sides turn $all°: more than 'once' round." }
        else if (n == q.outside) "$n° is the turn 'outside'. Inside, the rest of a half turn is left." else "Each turn outside is ${q.outside}°. Inside and outside make '180°' together."
    is Post -> if (right) (if (q.sides) "Yes. Its corner is ${q.gap}°, and the post is full." else "Yes. All the corners at the post make 360°.") else if (q.sides) { if (n < 3) "No tile has fewer than 3 sides. The gap is '${q.gap}°' wide." else { val d = q.gap - cornerOf(n); "A tile with $n sides ${if (d > 0) "leaves '${nice(d)}°' bare" else "is '${nice(-d)}°' too wide"}." } } else if (n == 360 - q.laid.sumOf { 360 / it }) "Those are the turns 'outside'. The corners are ${q.cs.distinct().map { "$it°" }.let { c -> (c.dropLast(1).joinToString(", ") + " and " + c.last()).removePrefix(" and ") }}." else "With $n° the corners would make ${q.cs.sum() + n}°. A full turn is '360°'."
    is EqualSides -> if (right) "Yes. The sides are equal, the corners are not." else if (n == EqualSides.wrong(q.frame)) "$n° needs equal 'corners' too. Here only the sides are equal." else if (q.frame == Frame.LEAN) "The two corners on one stick make '180°' together." else if (q.top) "This corner belongs to the triangle alone: '60°'." else "A square corner and a triangle corner meet here: '90° + 60°'."
    is Pave -> if (right) "Yes. " + (if (q.yes) (if (q.kind == Kind13.HOUSE) "Foot to foot, pairs of them fill the floor." else if (q.kind == Kind13.REGULAR) "Its corners fill every post exactly." else "Swung half round, 'all' its corners meet at each post.") else "At a post, its corners never make 360°.")
        else if (given.contains(' ')) (if (q.yes) "It covers, but why? Its corners make '360°' at every post." else "It can't, but why? Its corners never make '360°' at a post.") else if (q.yes) "Look: it does. The corners at each post make '360°'." else "Neat is not enough. ${(360 / cornerOf(q.n)).toInt()} fit round a post, and a gap stays 'bare'." } }
internal fun nice(d: Double) = if (abs(d - Math.round(d)) < 1e-6) "${Math.round(d)}" else "about ${Math.round(d)}"

// ---------------------------------------------------------------------------------------------------- the pictures

/** The inside corner at [i]: a tinted fan and its size. "?" stands out. */
internal fun DrawScope.cornerMark(ps: List<P>, i: Int, v: View, u: Float, set: GeoSetter, text: String, tint: Color = Color.White, r: Float = 24 * u, seats: Seats? = null) { val n = ps.size; val c = org.navgurukul.geometry.core.geo.corners(ps)[i]; val from = (ps[(i + 1) % n] - ps[i]).dir; val o = v.at(ps[i]); val asked = text == "?"
    drawPath(wedge(o, from, c, r), (if (asked) Hue.gold else tint).copy(alpha = if (asked) 0.95f else 0.75f)); drawPath(wedge(o, from, c, r), Hue.ink.copy(alpha = 0.7f), style = Stroke(1.3f * u, join = StrokeJoin.Round))
    val far = seat(c, 19 * u, r + 11 * u, 62 * u); stamp(set, text, seats?.take(o, from + c / 2, far) ?: (o + ray(from + c / 2) * far), u, if (asked) Hue.coral else Hue.ink, size = if (asked) 21f else 15f, ring = if (asked) Hue.coral else null) }
/** Where the next side would run if the corner at [i] were [said] degrees. */
private fun DrawScope.wouldBe(ps: List<P>, i: Int, v: View, u: Float, set: GeoSetter, said: Int, k: Float) { if (said !in 1..359 || k <= 0f) return; val o = v.at(ps[i]); val from = (ps[(i + 1) % ps.size] - ps[i]).dir; val real = org.navgurukul.geometry.core.geo.corners(ps)[i]; val a = from + real + (said - real) * ease(k); 
    // The line stops short of the edge, so that its number stays in the picture.
    val way = ray(a); var l = 92 * u; while (l > 34 * u && !Rect(Offset.Zero, size).deflate(24 * u).contains(o + way * (l + 14 * u))) l -= 4 * u; val e = o + way * l
    drawLine(Color.White.copy(alpha = 0.8f), o, e, 6 * u, StrokeCap.Round); drawLine(Hue.coral, o, e, 3 * u, StrokeCap.Round, dashes(u)); if (k > 0.9f) stamp(set, "$said°", e + ray(a) * 14f * u, u, Hue.coral, size = 14f) }

private fun DrawScope.show(q: Q, fig: List<P>?, said: String?, k: Float, set: GeoSetter, growth: Growth?) { val u = density; val whole = Rect(Offset.Zero, size); val done = said != null; val right = said == q.answer; val n = said?.toIntOrNull(); val mid = whole.center
    when (q) {
        is InsideTotal -> { val ps = fig ?: fitted(regular(if (q.find && n != null && n in 3..40) n else q.n, from = 77.0), 230.0); val v = View.fit(ps, whole, 34 * u, u * 1.15f); val o = ps.map(v::at); val m = ps.size
            if (!done) skinned(ps, q.skin, v, u, growth) else if (n == 180 * m && !q.find) { val h = heartOf(ps); val g = part(k, 0f, 0.4f); val c = v.at(h); for (i in 0 until m) chikkiOr(q.skin, listOf(o[i], o[(i + 1) % m], c), i, u); if (m <= 10) for (i in 0 until m) { val b = (o[i] + o[(i + 1) % m]) / 2f; stamp(set, "180°", mix((b * 2f + c) / 3f, b, 0.25f), u, size = 13f, alpha = g) }; val e = part(k, 0.45f, 0.8f); empty(c, 0.0, 359.9 * e, 24 * u, u); stamp(set, "360°", c, u, Hue.coral, size = 14f, alpha = e) }
            else { val g = part(k, 0f, 0.6f); val mm = mid; val cut = pieces(ps); for (pass in 0..1) for ((i, t) in cut.withIndex()) { val a = t.map { o[it] }; val c = (a[0] + a[1] + a[2]) / 3f; val d = (c - mm).let { if (it.getDistance() < 1f) Offset.Zero else it / it.getDistance() } * (12 * u * g); if (pass == 0) { chikkiOr(q.skin, a.map { it + d }, i, u); continue }; val big = min(min((a[0] - a[1]).getDistance(), (a[1] - a[2]).getDistance()), (a[0] - a[2]).getDistance()); if (m <= 12 && (big > 30 * u || m <= 8)) stamp(set, "180°", c + d, u, size = if (m > 8) 12f else 14f, alpha = part(k, 0.3f, 0.7f)) } } }
        is Missing -> { val ps = fig ?: fitted(q.ps, 240.0); val v = View.fit(ps, whole, 30 * u, u * 1.2f); skinned(ps, q.skin, v, u, null); if (done && !right && n != null) wouldBe(ps, q.ask, v, u, set, n, k); val seats = seats(u); for (i in ps.indices.sortedBy { it != q.ask }) cornerMark(ps, i, v, u, set, if (i == q.ask && !done) "?" else "${q.cs[i]}°", tint = if (done && i == q.ask) Color(0xFFCFF2C0) else Color.White, seats = seats) }
        is TurnTotal -> { val ps = fig!!; val v = View.fit(ps, whole, 66 * u, u * 1.25f); val c = centroid(ps); val g = part(k, 0.5f, 0.95f); val small = 1 - g; val r = (42 + 46 * g) * u
            fun at(p: P) = mix(v.at(p), mid, g)
            val sail = ease(k / 0.45f)
            if (q.skin == Skin.ISLAND) island(ps, growth, u, small, 1f, ::at) else if (small > 0.02f) skinned(ps, q.skin, View(mix(v.o, mid, g), mix(v.c, c, g.toDouble()), v.u * small.coerceAtLeast(0.02f)), u, null)
            if (q.times > 1 && !done) { val z = ps.map { c + (it - c) / q.times.toDouble() }; drawPath(pathOf(z.map(v::at)), Color.White.copy(alpha = 0.85f)); drawPath(pathOf(z.map(v::at)), Hue.ink, style = Stroke(2 * u, pathEffect = dashes(u, 5f, 4f))); stamp(set, "× ${q.times}", mid, u, Hue.coral, size = 17f) }
            val a = ps[0]; val b = ps[1]; val head = (b - a).dir; if (small > 0.4f) { val l = (v.at(b) - v.at(a)).getDistance(); val on = if (q.last && q.ts[0] < 60) ((42 + 54) * u / l).coerceIn(0.5f, 0.74f) else 0.5f; val w = v.at(mix(a, b, on.toDouble())) + ray(head - 90) * ((if (q.skin == Skin.ISLAND) 12 else 9) * u); if (!done) arrowTo(w + ray(head) * (20 * u), w + ray(head) * (38 * u), u, Hue.coral, 2.4f); walker(q.skin, w, head, u) }
            if (q.last && !done) { val d = (ps[0] - ps.last()).dir; val o = v.at(ps[0]); val mark = o + ray(d + q.ts[0] / 2.0) * (if (q.ts[0] >= 44) r * 0.66f else r + 14 * u); fans(ps, q.ts, r, u, set, only = { it != 0 }, dots = listOf(mark), at = ::at); drawLine(Hue.ink, o, o + ray(d) * (46 * u), 2 * u, StrokeCap.Round, dashes(u)); empty(o, d, q.ts[0].toDouble(), r, u, Hue.coral); stamp(set, "?", mark, u, Hue.coral, size = 21f, ring = Hue.coral) }
            if (done) fans(ps, q.ts, r, u, if (ps.size <= 9) set else null, inward = g, only = { i -> sail * ps.size >= (i + ps.size - 1) % ps.size + 0.5f || sail >= 1f }, at = ::at)
            if (done && g > 0.9f) drawCircle(Hue.foamEdge, r, mid, style = Stroke(2 * u)); if (done && g > 0.9f && ps.size > 9) stamp(set, "360°", mid, u, size = 17f) }
        is NeatCorner -> neat(q, fig, done, right, n, k, set, whole, u)
        is Post -> { val side = min(size.width, size.height) * 0.27f; val r = min(size.width, size.height) * 0.44f; val from = (fig!![1] - fig[0]).dir; medallion(mid, r, u); val v = View(mid, P.O, side); clipPath(Path().apply { addOval(square(mid, r)) }) { ring(q.laid, 1.0, from).forEachIndexed { i, t -> glazed(t.map(v::at), q.laid[i], u) }
                val start = from + q.laid.sumOf(::cornerOf); if (done && q.sides && n != null && n in 3..90) { val drop = ease(k); glazed(tile(n, 1.0).turnedBy(start).map { v.at(it) + ray(start + q.gap / 2.0) * (60 * u * (1 - drop)) }, n, u, lift = 14 * (1 - drop) + if (cornerOf(n) > q.gap + 0.01) 5f else 0f, alpha = if (cornerOf(n) > q.gap + 0.01) 0.86f else 1f); if (cornerOf(n) < q.gap - 0.01 && k > 0.8f) empty(mid, start + cornerOf(n), q.gap - cornerOf(n), r * 0.8f, u) } else if (!done || !right) empty(mid, start, q.gap.toDouble(), r * 0.72f, u, if (done) Hue.good else Hue.coral) else foam(mid, start, q.gap * ease(k).toDouble(), r * 0.72f, u)
                if (done && !q.sides && !right && n != null && n in 1..359) { val e = mid + ray(start + n) * (r * 0.9f); drawLine(Hue.coral, mid, e, 3 * u, StrokeCap.Round, dashes(u)) } }
            var a = from; for ((i, t) in q.laid.withIndex()) { val c = cornerOf(t); stamp(set, if (done) "${q.cs[i]}°" else "$t", mid + ray(a + c / 2) * min(r * 0.60f, middle(t) * side), u, size = 15f); a += c }; stamp(set, if (!done) "?" else "${q.gap}°", mid + ray(a + q.gap / 2.0) * (r * 0.60f), u, if (done) Hue.good else Hue.coral, size = if (done) 17f else 23f, ring = if (done) null else Hue.coral); post(mid, u) }
        is EqualSides -> { val ps = fig!!; val v = View.fit(ps, whole, 40 * u, u * 1.55f); if (done) { val g = ease(k); val ls = when (q.frame) { Frame.HOUSE -> listOf(ps[2] to ps[4]); Frame.BOWTIE -> listOf(ps[0] to ps[2], ps[3] to ps[5]); else -> emptyList() }; for ((a, b) in ls) drawLine(Hue.ink.copy(alpha = 0.7f * g), v.at(a), v.at(b), 2.4f * u, StrokeCap.Round, dashes(u)) }
            for (i in ps.indices) if (i == q.ask || q.frame == Frame.LEAN && i == 0) cornerMark(ps, i, v, u, set, if (i != q.ask) "${q.a}°" else if (done) "${q.truth}°" else "?"); sticks(ps, v, u, q.ticks); if (done && !right && n != null) wouldBe(ps, q.ask, v, u, set, n, k) }
        is Pave -> { val ps = fig!!; if (!done) { val v = View.fit(ps, whole, 40 * u, u * 1.3f); glazed(ps.map(v::at), 1, u, 4f); if (q.kind == Kind13.REGULAR) return; val seats = seats(u); val cs = wholeCorners(ps); for (i in ps.indices) cornerMark(ps, i, v, u, set, "${cs[i]}°", seats = seats) } else floor(q, ps, k, set, whole, u) } } }
private fun DrawScope.chikkiOr(s: Skin, t: List<Offset>, i: Int, u: Float) = if (s == Skin.SLAB) chikki(pathOf(t), i + 3, u, 2f) else glazed(t, i, u, 2f)
internal fun DrawScope.walker(s: Skin, at: Offset, head: Double, u: Float) = if (s == Skin.ISLAND) boat(at, head, u) else ant(at, head, u)

/** How far the middle of a regular tile lies from its corner, when its sides are 1 long: a number written there is on the tile. */
internal fun middle(n: Int) = (0.5 / kotlin.math.sin(PI / n)).toFloat()
/** The round place about a post where tiles are laid. */
internal fun DrawScope.medallion(c: Offset, r: Float, u: Float, dark: Boolean = false) { drawCircle(Color.Black.copy(alpha = 0.10f), r + 3 * u, c + Offset(0f, 4 * u)); drawCircle(if (dark) Color(0xFF3A3E77) else Color(0xFFEFE6D6), r, c); drawCircle(if (dark) Color(0xFF6D72B5) else Color(0xFFC7B797), r + 1 * u, c, style = Stroke(4 * u)) }
internal fun DrawScope.post(c: Offset, u: Float) { drawCircle(Color(0x44000000), 7.5f * u, c + Offset(1f * u, 2f * u)); drawCircle(Color(0xFF5A3A12), 7 * u, c); drawCircle(Color(0xFFF6CE68), 5.2f * u, c); drawCircle(Color.White.copy(alpha = 0.8f), 1.8f * u, c - Offset(1.5f * u, 1.5f * u)) }
/** Equal sticks pinned at their ends. */
internal fun DrawScope.sticks(ps: List<P>, v: View, u: Float, ticks: Boolean, color: Color = Color(0xFFE0A24C)) { val n = ps.size; for (i in ps.indices) { val a = v.at(ps[i]); val b = v.at(ps[(i + 1) % n]); drawLine(Color(0x33000000), a + Offset(1.5f * u, 3f * u), b + Offset(1.5f * u, 3f * u), 11 * u, StrokeCap.Round); drawLine(Color(0xFF7A4A12), a, b, 11 * u, StrokeCap.Round); drawLine(color, a, b, 8 * u, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.35f), a + Offset(0f, -1.5f * u), b + Offset(0f, -1.5f * u), 1.8f * u, StrokeCap.Round)
        if (ticks) { val m = (a + b) / 2f; val d = (b - a) / (b - a).getDistance(); val w = Offset(-d.y, d.x) * (9 * u); drawLine(Color.White, m - w, m + w, 5 * u, StrokeCap.Round); drawLine(Color(0xFFC01C5C), m - w, m + w, 2.8f * u, StrokeCap.Round) } }
    ps.forEach { val c = v.at(it); drawCircle(Color(0xFF4A3010), 6 * u, c); drawCircle(Color(0xFFF7E3B5), 3.6f * u, c) } }

/** A neat real thing, or one corner of it under a cloth. */
private fun DrawScope.neat(q: NeatCorner, fig: List<P>?, done: Boolean, right: Boolean, n: Int?, k: Float, set: GeoSetter, whole: Rect, u: Float) { val ps = fig ?: fitted(regular(q.n, from = 77.0), 230.0); val v = View.fit(ps, whole, (if (q.find) 44 else 66) * u, u * 1.2f); val o = ps.map(v::at); val c = v.at(centroid(ps)); val at = 0
    if (!q.find) { val (light, deep) = when (q.thing.life) { Life.TRAVEL -> Color(0xFFE0402E) to Color(0xFF9E1E12); Life.MONEY -> Color(0xFFF1D27A) to Color(0xFF9A7420); Life.SCIENCE -> Color(0xFFF7C93E) to Color(0xFF8A6206); Life.NATURE -> Color(0xFFFFC246) to Color(0xFFA36200); Life.BUILD -> Color(0xFFC3CAD6) to Color(0xFF5B6675); Life.COOKING -> Color(0xFFD08A3C) to Color(0xFF7A3E10); else -> Color(0xFF86B6E8) to Color(0xFF2C5C93) }; val p = pathOf(o)
        if (q.thing.life == Life.COOKING) chikki(p, 5, u, 2f) else { drawPath(pathOf(o.map { it + Offset(2 * u, 4 * u) }), Color(0x33000000)); drawPath(p, Brush.linearGradient(listOf(lerpWhite(light, 0.3f), light), p.getBounds().topLeft, p.getBounds().bottomRight)); val inner = pathOf(o.map { mix(it, c, 0.07f) }); drawPath(inner, if (q.thing.life == Life.TRAVEL) Color.White else deep.copy(alpha = 0.6f), style = Stroke((if (q.thing.life == Life.TRAVEL) 4 else 2) * u, join = StrokeJoin.Round)); drawPath(p, deep, style = Stroke(2.4f * u, join = StrokeJoin.Round))
            if (q.thing.life == Life.BUILD) { drawCircle(deep, v.u * 62 * 0.9f, c, style = Stroke(3 * u)); drawCircle(Ground.YARD.top, v.u * 54, c) }; if (q.thing.life == Life.TRAVEL) write(set, "STOP", c, Color.White, 30f); if (q.thing.life == Life.MONEY) write(set, "₹20", c, deep, 32f) }
        if (done) { val from = (ps[at] - ps[q.n - 1]).dir; val g = ease(k * 1.6f); drawLine(Hue.ink, o[at], o[at] + ray(from) * (62 * u * g), 2 * u, StrokeCap.Round, dashes(u)); foam(o[at], from, q.outside * g.toDouble(), 46 * u, u); if (k > 0.5f) fanLabel(set, o[at], from, q.outside.toDouble(), q.outside, 46 * u, u) }
        cornerMark(ps, at, v, u, set, if (done) "${q.inside}°" else "?", r = 30 * u); if (done && !right && n != null && n < 180) wouldBe(ps, at, v, u, set, n, part(k, 0.4f, 1f)); return }
    // One corner shows; the rest lies under a cloth until the answer is in. Then the sides are laid one by one, each turning by the same amount.
    if (!done) { drawPath(pathOf(o), Color(0xFF86B6E8)); drawPath(pathOf(o), Color(0xFF2C5C93), style = Stroke(2.4f * u, join = StrokeJoin.Round)); val out = (o[at] - c) / (o[at] - c).getDistance(); val side = Offset(-out.y, out.x); val far = whole.maxDimension; val arm = (o[1] - o[0]).getDistance(); val back = (arm * kotlin.math.cos(q.inside / 2.0 * PI / 180) * 0.8).toFloat().coerceIn(7 * u, 58 * u); val e = o[at] - out * back
        val cloth = pathOf(List(13) { i -> e + side * (far * (i - 6) / 6f) + out * (if (i % 2 == 0) 0f else -3f * u) } + listOf(e + side * far - out * far * 2f, e - side * far - out * far * 2f)); clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(whole.deflate(8 * u), CornerRadius(20 * u))) }) { drawPath(cloth, Color(0xFFB3425A)); clipPath(cloth) { for (i in 0..24) { val d = i * 26 * u; drawLine(Color(0xFF7E2338).copy(alpha = 0.55f), e - out * d + side * far, e - out * d - side * far, 8 * u) } }; drawPath(cloth, Color(0xFF5E1526), style = Stroke(2 * u)) }; val from = (ps[1] - ps[0]).dir; stamp(set, "${q.inside}°", o[at] + ray(from + q.inside / 2.0 + 180) * (22 * u), u, size = 17f) }
    else { val m = (n ?: 0).coerceIn(1, 60); val side = ps[0] far ps[1]; val d0 = (ps[1] - ps[0]).dir; val way = ArrayList<P>(); var p = ps[0]; way += p; for (i in 0 until m) { p += P.polar(side, d0 + i * q.outside.toDouble()); way += p }; val w = if (right) v else View.fit(ps + way, whole, 30 * u, u * 1.2f); val lit = (ease(k) * m); drawPath(pathOf(ps.map(w::at)), Color(0xFF86B6E8).copy(alpha = if (right) ease(k) else 0.35f)); if (!right) drawPath(pathOf(ps.map(w::at)), Color(0xFF2C5C93), style = Stroke(2 * u, pathEffect = dashes(u)))
        for (i in 0 until m) { val g = (lit - i).coerceIn(0f, 1f); if (g > 0) drawLine(if (i >= q.n) Hue.coral else Color(0xFF17427A), w.at(way[i]), mix(w.at(way[i]), w.at(way[i + 1]), g), 5 * u, StrokeCap.Round) }; way.take(lit.toInt() + 1).forEach { drawCircle(Color.White, 2.6f * u, w.at(it)) }; if (k > 0.95f) stamp(set, "$m × ${q.outside}° = ${m * q.outside}°", w.at(centroid(ps)), u, if (right) Hue.good else Hue.coral, size = 16f) } }

/** Copies laid out: the whole floor when they cover it, one post when they cannot. */
private fun DrawScope.floor(q: Pave, ps: List<P>, k: Float, set: GeoSetter, whole: Rect, u: Float) { val pave = if (!q.yes) null else when (q.kind) { Kind13.REGULAR -> Paving.regular(q.n, ps[0] far ps[1])?.let { p -> val d = (ps[1] - ps[0]).dir; Paving(p.tiles.map { t -> t.map { x -> ps[0] + spin(x, P.O, d) } }, spin(p.u, P.O, d), spin(p.v, P.O, d)) }; Kind13.HOUSE -> Paving.house(ps); else -> Paving.byHalfTurns(ps) }
    val v = View(whole.center, ps[0], u * (70f / (reach(ps).toFloat() / 1.5f)))
    if (pave != null) { val all = pave.around(ps[0], (whole.maxDimension / v.u).toDouble() * 0.62); val far = all.size; clipPath(Path().apply { addRect(whole) }) { for ((i, t) in all.withIndex()) { val g = part(k * 1.15f, 0.72f * i / far, 0.72f * i / far + 0.25f); if (g > 0) glazed(t.ps.map(v::at), if (pave.tiles.size > 1) t.which + 1 else t.tone, u, alpha = g, floor = true) } }; if (k > 0.85f) { post(whole.center, u); stamp(set, "360°", whole.center + Offset(0f, -22 * u), u, Hue.good) } }
    else { val c = cornerOf(q.n); val fit = (360 / c + 1e-9).toInt(); val from = (ps[1] - ps[0]).dir; val laid = List(fit) { tile(q.n, 1.0).turnedBy(from + it * c) }; val w = View.fit(laid.flatten() + P.polar(1.3, from + fit * c + (360 - fit * c) / 2), whole, 26 * u, min(size.width, size.height) * 0.27f); val side = w.u; val o = w.at(P.O); for (i in 0 until fit) { val g = part(k, 0.22f * i, 0.22f * i + 0.25f); if (g > 0) glazed(laid[i].map(w::at), 1 + i, u, 10 * (1 - g), g) }; val g = part(k, 0.75f, 0.95f); if (g > 0) { empty(o, from + fit * c, 360 - fit * c, side * 0.95f, u, alpha = g); stamp(set, "${nice(360 - fit * c)}° bare", o + ray(from + fit * c + (360 - fit * c) / 2) * (side * 1.12f), u, Hue.coral, alpha = g) }; post(o, u) } }
