package org.navgurukul.geometry.g08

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.meet
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Names
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

// One question at a time, each family in its own scene. After an answer the glass itself shows what that answer would mean.

/** A kit plot that agrees with [v], so that numbers can find free places on a pane. */
internal fun plotOf(v: View): Plot { val r = 2000f; val s = r / v.u.toDouble(); return Plot(box(v.o, r), Span(v.c - P(s, s), v.c + P(s, s))) }
internal fun Plot.sides(ps: List<P>, half: Float = 3f) { for (i in ps.indices) ink.line(at(ps[i]), at(ps[(i + 1) % ps.size]), half) }
/** A size in the corner at [i] of a triangle. */
private fun inside(text: String, ps: List<P>, i: Int, color: Color = Hue.ink, size: Float = 18f, key: String = "in") = inCorner(text, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], color = color, size = size, key = "$key$i")
/** A pane with numbers in its corners; "?" stands out. A new [key] seats the numbers afresh, not where they were. */
internal fun DrawScope.numbered(ps: List<P>, v: View, u: Float, names: Names, texts: List<String?>, tints: List<Tint?> = Tint.ABC, arcs: List<Int> = emptyList(), more: List<Tag> = emptyList(), body: Tint = Tint.CLEAR, key: String = "in") { pane(ps, v, u, body, tints); val plot = plotOf(v)
    for (i in arcs) corner(plot, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], Hue.ink, 2, fill = false, size = 19.dp); plot.sides(ps)
    names(plot, names, texts.mapIndexedNotNull { i, t -> t?.let { inside(it, ps, i, if (it == "?") Hue.ruby else Hue.ink, if (it == "?") 25f else 18f, key) } } + more, paper = Hue.benchFlat) }

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: () -> Unit) { var typed by remember { mutableStateOf("") }; var given by remember { mutableStateOf<String?>(null) }; var hints by remember { mutableIntStateOf(0) }; val nudges = remember { Make.hints(q) }; val sounds = LocalSounds.current; var number by remember { mutableStateOf<Int?>(null) }
    val fig = remember { sitFor(stage, q) }; LaunchedEffect(Unit) { stage.asked() }; val dark = q is Chase
    fun answer(text: String, right: Boolean = text == q.answer) { if (given != null) return; given = text; if (right) sounds.good() else sounds.thud(); stage.answered(q, text, right, hints = hints, guess = if (q.choices.isEmpty()) 0.0 else 1.0 / q.choices.size, look = fig?.let { looks(it.look, others = it.others) }, stage = q.stage, turned = 0.0) }
    fun typedIn(n: Int) { if (q is Chase && q.why && "$n" == q.answer) number = n else answer("$n") }
    val slip = q is Third && q.story != null || q is Share && q.words || q is Lands && q.story != null; val said = given; val text = q.say(stage.depth)
    val say = if (said != null) told(q, said) else if (number != null) "'$number°'. And what makes you sure?" else if (slip) "This one comes in 'words' only" else text
    Floor(say, if (dark) Lead.night else Hue.bench, more = if (said == null && hints > 0) nudges[hints - 1] else "", light = dark, aside = nudges.isNotEmpty() && said == null, high = TWO, pad = {
        val nudge = @androidx.compose.runtime.Composable { if (hints < nudges.size) Tab(if (hints == 0) "Nudge" else "More", says = "Give me a nudge") { hints++ } }
        when { said != null -> { if (q is Chase) Steps(q.lines) else Sum(q.sum, dark); Go("Go on", onClick = onDone) }; number != null && q is Chase -> Bar { for (w in Why.entries) Tab(w.chip) { val ok = w in q.win.reasons; answer(if (ok) "$number" else "$number ${w.id}", ok) } }
            q.choices.isNotEmpty() -> { Bar { for ((id, t) in q.choices) Tab(t, wide = 84.dp) { answer(id) } }; if (hints < nudges.size) nudge() }; else -> Degrees(typed, { typed = it }, extra = nudge, onDone = ::typedIn) } }) {
        val k by rememberRun(said, stage.still, if (q is Chase) 900 + 1100 * q.win.steps else 1700); val set = rememberGeo(); val names = rememberNames()
        if (slip && said == null) Say(text, Modifier.align(Alignment.Center).padding(horizontal = 28.dp).widthIn(max = 420.dp).background(Color(0xFFFFFCF2), RoundedCornerShape(10.dp)).padding(20.dp), sans(20.sp, Hue.ink, FontWeight.Medium, TextAlign.Start), Hue.ruby)
        else Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (said == null) picture(q) else "" }) { val u = density; val whole = Rect(Offset.Zero, size); val g = if (said == null) 0f else k; if (!dark) daylight(u); show(q, fig, said, g, whole, u, set, names) } } }

/** What the picture shows, for someone who cannot see it. */
private fun picture(q: Q): String = when (q) { is Third -> "A pane with corners of ${q.a} and ${q.b} degrees, and one unknown."; is Outside -> if (q.back) "A pane on a rule. The gap beside it is ${q.e} degrees. One far corner is ${q.a} degrees, the other unknown." else "A pane on a rule, far corners ${q.a} and ${q.b} degrees." + (if (q.spare) " The corner beside the gap is ${q.c} degrees." else "") + " The gap is unknown."
    is Trade -> "A pane with corners A ${q.a}, B ${q.b} and C ${q.c} degrees."; is Share -> "A pane with one corner of ${q.a} degrees."; is Can -> "Loose corners of " + q.corners.joinToString(" and ") { "$it" } + " degrees."; is CutTotal -> "A pane cut in two, from one corner to the side across. The amber piece is one part in ${q.share}."; is Lands -> "A pane with a corner of ${q.a} degrees and a pencil line that takes ${q.x} degrees beside it."
    is Chase -> "A window. " + q.win.given.joinToString(". ") { "Corner ${it.toList().joinToString(" ")} is ${q.win.size(it)} degrees" } + ". Find corner ${q.win.goal.toList().joinToString(" ")}." }

/** What someone's answer would mean in the scene. Two sentences at most. */
internal fun told(q: Q, given: String): String { val n = given.toIntOrNull(); val right = given == q.answer; return when (q) {
    is Third -> if (right) "Yes. Laid side by side, the three fill one straight edge." else if (n == q.a + q.b) "$n° is those two 'together'. The third is what is left of 180°." else over(n!! + q.a + q.b, "With $n°")
    is Outside -> if (q.back) (if (right) "Yes. ${q.a}° of the gap is taken, and this corner fills the rest." else "With $n° the two far corners make ${n!! + q.a}°, but the gap is ${q.e}°.") else if (right) "Yes. The two far corners fill the gap." else if (n == 180 + q.a + q.b) "$n° goes right round the glass. The gap 'stops' at the rule: ${q.e}°."
        else if (n!! < q.e) "The two far corners fill the gap. $n° would leave ${q.e - n}° bare." else "The two far corners fill the gap. $n° is ${n - q.e}° too much."
    is Trade -> if (right) (if (q.times > 1) "Yes. The sides grew, and every corner stayed as it was." else if (q.now == q.c) "Yes. What A took, B gave, so C keeps its size." else "Yes. The three share 180°, so C ${if (q.now < q.c) "gives" else "gets"} the difference.") else if (q.times > 1) "Look: the pane grew and its corners did 'not'. C is still ${q.c}°." else if (q.number) over(q.a + q.b + q.p + q.q + n!!, "With $n°") else if (q.now == q.c) "What one of them took, the other gave. So C 'stays' at ${q.c}°." else "A and B together ${if (q.now < q.c) "took" else "gave back"} ${kotlin.math.abs(q.now - q.c)}°, so C went from ${q.c}° to '${q.now}°'."
    is Share -> if (right) "Yes. What ${q.a}° leaves is shared out, and all three fill the edge." else if (q.equal) over(q.a + 2 * n!!, "With two of $n°") else { val o = if (q.times > 1) n!! * q.times else n!! + q.apart; over(q.a + n + o, "With $n° and $o°") }
    is Can -> { val s = q.corners.sum(); val fact = if (q.two) (if (s < 180) "${180 - s}° is left for a third corner." else if (s == 180) "Those two use up all 180°." else "Those two already use more than 180°.") else if (s == 180) "They fill the edge exactly." else if (kotlin.math.abs(s - 180) <= 5) "It is ${kotlin.math.abs(s - 180)}° ${if (s < 180) "short" else "too much"}, so the frame will not shut." else "${kotlin.math.abs(s - 180)}° ${if (s < 180) "stays bare" else "is too much"}."; (if (right) (if (given == "yes") "Yes. " else "Right, they can't. ") else if (given == "yes") "They can't. " else "They can. ") + fact }
    is CutTotal -> when (q.ask) { CutTotal.Ask.BOTH -> if (right) "Yes. Two triangles, and each fills its own straight edge." else "Each piece is a triangle with three corners, and each makes 180°."; CutTotal.Ask.NEW -> if (right) "Yes. Those two sit side by side on one straight side." else "They sit side by side on one 'straight' side, so they make 180°."
        else -> if (right) "Yes. Smaller, but still a triangle: its corners fill the edge." else "Less glass, but still 'three' corners, and they fill the edge: 180°." }
    is Lands -> if (right) (if (q.wide) "Yes. It lies outside the cut-off triangle: the two far ones together." else "Yes. The cut makes a triangle, and its three corners fill the edge.") else if (q.wide && n == 180 - q.a - q.x) "$n° is on the 'other' side of the line. This side has ${q.a + q.x}°." else if (q.wide) "It lies 'outside' the cut-off triangle: the two far ones, ${q.a + q.x}°." else if (n == q.a + q.x) "$n° is on the 'other' side of the line. Here the three make 180°." else over(q.a + q.x + n!!, "With $n°")
    is Chase -> if (right) "Yes. One triangle at a time, and the window gives it up." else if (n == null) { val y = Why.entries.first { given.endsWith(it.id) }; "${q.answer}° is right, but " + if (y == Why.LOOKS) "looks can fool you. Here is what 'makes' it so." else "not by '${y.chip}'. Here is what makes it so." }
        else if (n == q.win.halved) "Not 'equal' shares: the other corner is ${q.win.halves!!.second}°, so this one is ${q.answer}°." else "Follow the lines: ${q.win.steps} short steps lead to ${q.answer}°." } }
private fun over(total: Int, start: String) = "$start the three make $total°. That ${if (total < 180) "leaves ${180 - total}° bare" else "is ${total - 180}° too much"}."

/** The figure for a question, sat to stretch this learner's eye. [look]: what is reported about it. */
internal class Fig(val ps: List<P>, val look: List<P> = ps, val pts: Map<Char, P> = emptyMap(), val others: Int = 0)
private fun sitFor(stage: Stage, q: Q): Fig? = when (q) { is Third -> if (q.story != null) null else Fig(stage.sit(triangle(q.a, q.b, 235.0), tilt = q.tilt)); is Outside -> Fig(stage.sit(triangle(q.a, q.c, 180.0), room = 0.0, tilt = q.tilt)); is Trade -> Fig(stage.sit(triangle(q.a, q.c, 225.0), room = 0.0))
    is Share -> if (q.words) null else Fig(stage.sit(triangle(q.a, q.small, 235.0), tilt = q.tilt)); is Can -> null; is CutTotal -> Fig(stage.sit(triangle(q.a, q.b, 240.0), room = 0.0)); is Lands -> if (q.story != null) null else Fig(stage.sit(triangle(q.a, q.b, 245.0), room = 0.0, tilt = q.tilt)); is Chase -> sitWindow(stage, q.win) }
internal fun sitWindow(stage: Stage, w: Win): Fig { val keys = w.pts.keys.toList(); val raw = keys.map { w.pts.getValue(it) }; val hull = raw.take(3); val move = stage.pose().posing(raw, stage.rng, closed = false); val sat = raw.map(move)
    // There is more room up and down than across: a wide window is turned on its end.
    fun big(ps: List<P>) = min(284 / (ps.maxOf { it.x } - ps.minOf { it.x }), 380 / (ps.maxOf { it.y } - ps.minOf { it.y }))
    val up = sat.map { spin(it, P.O, 90.0) }; val end = big(up) > 1.25 * big(sat); val ps = if (end) up else sat
    return Fig(ps, if (end) ps.take(3) else hull.map(move), keys.zip(ps).toMap(), w.tris.size - 1) }

private fun DrawScope.show(q: Q, fig: Fig?, said: String?, k: Float, whole: Rect, u: Float, set: GeoSetter, names: Names) { val done = said != null; val split = if (done) ease(k * 3) else 0f; val n = said?.toIntOrNull(); val right = said == q.answer
    val below = Rect(0f, whole.height * 0.55f, whole.width, whole.height); fun top(needs: Boolean = true) = if (needs) Rect(0f, 0f, whole.width, whole.height * (1 - 0.45f * split)) else whole
    val r = min(82 * u, below.height * 0.62f); val o = Offset(whole.width / 2, below.top + below.height * 0.72f); val fk = part(k, 0.25f, 1f)
    fun fanned(vararg s: Slice) { if (done) { val big = s.sumOf { it.deg } > 235; fan(set, if (big) o - Offset(0f, r * 0.24f) else o, 0.0, s.asList(), if (big) r * 0.78f else r, u, fk) } }; fun tint(i: Int) = Tint.ABC[i]
    when (q) {
        is Third -> { val ps = fig?.ps ?: FLAT(q.a, q.b); val v = View.fit(ps, top(), 34 * u, u * 1.5f); numbered(ps, v, u, names, listOf(deg(q.a), deg(q.b), if (done) deg(q.c) else "?")); fanned(Slice(q.a.toDouble(), tint(0), deg(q.a)), Slice(q.b.toDouble(), tint(1), deg(q.b)), Slice(n?.toDouble() ?: 0.0, tint(2), "$n°", !right)) }
        is Share -> { val ps = fig?.ps ?: FLAT(q.a, q.small); val v = View.fit(ps, top(), 34 * u, u * 1.5f); val o2 = if (q.equal) null else if (q.times > 1) "${q.times} × ?" else "? + ${q.apart}°"; numbered(ps, v, u, names, listOf(deg(q.a), if (done) deg(q.small) else "?", if (done) deg(q.big) else o2), arcs = if (q.equal) listOf(1, 2) else emptyList())
            if (n != null) { val m = if (q.times > 1) n * q.times else n + q.apart; fanned(Slice(q.a.toDouble(), tint(0), deg(q.a)), Slice(n.toDouble(), tint(1), deg(n), !right), Slice(m.toDouble(), tint(2), deg(m), !right)) } }
        is Outside -> { val ps = fig!!.ps; val v = View.fit(roomOf(ps, 1), whole, 22 * u, u * 1.7f); bench(ps, 1, v, u); val c = v.at(ps[1]); val rr = NOTCH.toFloat() * v.u; val two = filled(ps, 1); if (done) for (j in 0..1) { val i = if (j == 0) 0 else 2; val g = part(k, 0.1f + 0.3f * j, 0.5f + 0.3f * j); val from = (ps[(i + 1) % 3] - ps[i]).dir; val (f, a) = two[j]; if (g > 0) glass(RIMS[i].shard(mix(v.at(ps[i]), c, g), from + (org.navgurukul.geometry.core.geo.norm(f - from + 1) - 1) * g, a, rr), Tint.ACB[i], u, lift = (1 - g) * 12) }
            val base = baseOf(ps, 1); if (n != null && !right && !q.back && k > 0.8f) { val far = rr * 1.5f; drawArc(Hue.bad, -base.toFloat(), -n.toFloat(), false, c - Offset(far, far), Size(far * 2, far * 2), style = Stroke(2.4f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * u, 5 * u)))); pencil(c, c + ray(base + n) * (far * 1.12f), u, Hue.bad) }
            val plot = plotOf(v); plot.sides(ps); plot.ink.line(c, c + ray(base) * (100 * v.u), 8 * u); val open = Tag2.gap(if (q.back) deg(q.e) else if (done) deg(q.e) else "?", ps, base)
            names(plot, names, listOfNotNull(inside(deg(q.a), ps, 0), inside(if (q.back && !done) "?" else deg(q.b), ps, 2, if (q.back && !done) Hue.ruby else Hue.ink, if (q.back && !done) 25f else 18f), if (q.spare || done) inside(deg(q.c), ps, 1) else null, open.takeIf { !done }), paper = Hue.benchFlat)
            if (done) { if (k > 0.85f) stamp(set, deg(q.e), c + ray(base + q.e / 2.0) * (rr * 1.02f + 16 * u), u); if (n != null && !right && !q.back && k > 0.85f) stamp(set, "$n°", c + ray(base + (if (n > 180) n / 2.0 else n + 9.0)) * (rr * 1.5f + 14 * u), u, Hue.bad) }; tip(c, u) }
        is Trade -> { val start = fig!!.ps; val scale = 1.0 / q.times; val g = part(k, 0.1f, 0.6f).toDouble()
            if (q.times > 1) { val small = start.map { start[0] + (it - start[0]) * scale }; val v = View.fit(start, top(), 34 * u, u * 1.5f); val live = start.map { start[0] + (it - start[0]) * (scale + (1 - scale) * g) }; drawPath(pathOf(start.map(v::at)), Hue.lead.copy(alpha = 0.5f), style = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * u, 5 * u))))
                numbered(live, v, u, names, listOf(deg(q.a), deg(q.c), deg(q.b)), Tint.ACB, more = listOfNotNull(if (!done) name("?", start[1], Hue.ruby, 25f) else null)); if (done) fanned(Slice(q.a.toDouble(), Tint.AMBER, deg(q.a)), Slice(q.b.toDouble(), Tint.ROSE, deg(q.b)), Slice(q.c.toDouble(), Tint.BLUE, deg(q.c))); if (!done && small.isEmpty()) return }
            else { val turn = (start[1] - start[0]).dir; val base = start[0] far start[1]; fun at(t: Double): List<P> { val s = triangle(q.a + q.p * t, q.c + (q.now - q.c) * t, 200.0); val f = base / (s[0] far s[1]); return s.map { start[0] + spin(it * f, P.O, turn) } }; val live = at(g); val v = View.fit(start + at(1.0), top(), 34 * u, u * 1.5f); if (done) drawPath(pathOf(start.map(v::at)), Hue.lead.copy(alpha = 0.55f), style = Stroke(1.6f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * u, 5 * u))))
                fun step(a: Int, d: Int) = if (d == 0) deg(a) else if (d > 0) "$a° + $d°" else "$a° − ${-d}°"
                val c1 = 180 - q.a - q.b - q.p - q.q
                numbered(live, v, u, names, if (done) (if (g > 0.98) listOf(deg(q.a + q.p), deg(c1), deg(q.b + q.q)) else listOf(null, null, null)) else listOf(step(q.a, q.p), if (q.number) "?" else deg(q.c), step(q.b, q.q)), Tint.ACB, more = if (done) emptyList() else listOf(name("A", start[0], size = 16f), name("C", start[1], size = 16f), name("B", start[2], size = 16f)), key = if (done) "now" else "in")
                if (done) { val c2 = if (q.number) n ?: c1 else c1; fanned(Slice((q.a + q.p).toDouble(), Tint.AMBER, deg(q.a + q.p)), Slice((q.b + q.q).toDouble(), Tint.ROSE, deg(q.b + q.q)), Slice(c2.toDouble(), Tint.BLUE, deg(c2), c2 != c1)) } } }
        is Can -> { val m = q.corners.size; if (!done) { val rr = min((if (m == 2) 100 else 74) * u, whole.width / (m * 1.5f)); val h = whole.height; for (i in 0 until m) { val a = q.corners[i].toDouble(); val c = Offset(whole.width * (i + 0.5f) / m, h * (if (m == 3 && i == 1) 0.26f else 0.60f)); val turn = 40.0 + i * 95; val mid = turn + a / 2; val s = c - ray(mid) * (rr * 0.45f); glass(RIMS[i].shard(s, turn, a, rr), Tint.ABC[i], u, 2f); stamp(set, deg(q.corners[i]), s + ray(mid) * seat(a, 17 * u, rr * 0.6f, rr * 0.9f), u); tip(s, u) } }
            else { val c = Offset(whole.width / 2, whole.height * 0.66f); val rr = min(128 * u, whole.height * 0.52f); fan(set, c, 0.0, q.corners.mapIndexed { i, a -> Slice(a.toDouble(), Tint.ABC[i], deg(a)) }, rr, u, fk, told = !(q.two && q.off < 0)); if (q.two && q.off < 0 && k > 0.9f) stamp(set, "${-q.off}° for the third", c + ray(180.0 + q.off / 2.0) * (rr * 1.12f + 10 * u), u, Hue.leaf, size = 15f) } }
        is CutTotal -> { val ps = fig!!.ps; val far = ps[0] + (ps[1] - ps[0]) / q.share.toDouble(); val g = part(k, 0f, 0.35f); val apart = (ps[1] - ps[0]).unit * (14.0 * g); val one = listOf(ps[0], far, ps[2]).map { it - apart }; val two = listOf(far, ps[1], ps[2]).map { it + apart }; val v = View.fit(ps, top(q.ask != CutTotal.Ask.NEW), 34 * u, u * 1.5f)
            glass(pathOf(one.map(v::at)), Tint.AMBER, u); glass(pathOf(two.map(v::at)), Tint.BLUE, u); if (g < 0.02f) { drawLine(Color.White, v.at(far), v.at(ps[2]), 4 * u); drawLine(Hue.lead, v.at(far), v.at(ps[2]), 1.4f * u) }
            val plot = plotOf(v); plot.sides(one); plot.sides(two); val list = when { q.ask == CutTotal.Ask.NEW && !done -> listOf(inCorner("?", one[0], one[1], one[2], color = Hue.ruby, size = 22f, key = "n1"), inCorner("?", two[2], two[0], two[1], color = Hue.ruby, size = 22f, key = "n2")); q.ask == CutTotal.Ask.NEW -> { val a = one.inside(1).let { Math.round(it).toInt() }; listOf(inCorner(deg(a), one[0], one[1], one[2], color = Hue.ink, key = "n1"), inCorner(deg(180 - a), two[2], two[0], two[1], color = Hue.ink, key = "n2")) }; else -> emptyList() }; names(plot, names, list, paper = Hue.benchFlat)
            if (done && q.ask != CutTotal.Ask.NEW) { val rs = min(58 * u, below.height * 0.5f); fun slices(t: List<P>, c: Tint) = whole(t).mapIndexed { i, a -> Slice(a.toDouble(), listOf(c, Tint.VIOLET, Tint.GREEN)[i], deg(a)) }
            val both = q.ask == CutTotal.Ask.BOTH; if (both || q.ask == CutTotal.Ask.SMALL) fan(set, Offset(whole.width * if (both) 0.26f else 0.5f, o.y), 0.0, slices(one, Tint.AMBER), if (both) rs else r, u, fk, size = if (both) 13f else 15f); if (both || q.ask == CutTotal.Ask.LARGE) fan(set, Offset(whole.width * if (both) 0.74f else 0.5f, o.y), 0.0, slices(two, Tint.BLUE), if (both) rs else r, u, fk, size = if (both) 13f else 15f) } }
        is Lands -> { val ps = fig?.ps ?: FLAT(q.a, q.b); val D = meet(ps[2], spin(ps[0], ps[2], q.x.toDouble()), ps[0], ps[1]) ?: ps[1]; val v = View.fit(ps, top(), 34 * u, u * 1.5f); pane(ps, v, u, corners = listOf(Tint.AMBER, null, null)); val t = listOf(ps[0], D, ps[2]); if (done) drawPath(pathOf(t.map(v::at)), Hue.sun.copy(alpha = 0.34f)); drawPath(wedge(v.at(ps[2]), (ps[0] - ps[2]).dir, q.x.toDouble(), 38 * u * min(1f, v.u / u)), Tint.ROSE.glass.copy(alpha = 0.9f)); pencil(v.at(ps[2]), v.at(D), u, Hue.ink, 2.6f, dash = !done)
            val plot = plotOf(v); plot.sides(ps); plot.ink.line(v.at(ps[2]), v.at(D), 2 * u); val ask = if (done) deg(q.land) else "?"; val col = if (done) Hue.ink else Hue.ruby; val sz = if (done) 18f else 25f
            names(plot, names, listOf(inCorner(deg(q.a), ps[1], ps[0], ps[2], color = Hue.ink, size = 18f, key = "a"), inCorner(deg(q.x), ps[0], ps[2], D, color = Hue.ink, size = 18f, key = "x"), if (q.wide) inCorner(ask, ps[2], D, ps[1], color = col, size = sz, key = "l") else inCorner(ask, ps[2], D, ps[0], color = col, size = sz, key = "l")), paper = Hue.benchFlat)
            if (n != null) { if (q.wide) fanned(Slice(q.a.toDouble(), Tint.AMBER, deg(q.a)), Slice(q.x.toDouble(), Tint.ROSE, deg(q.x)), Slice((180 - q.a - q.x).toDouble(), Tint.BLUE, deg(180 - q.a - q.x))) else fanned(Slice(q.a.toDouble(), Tint.AMBER, deg(q.a)), Slice(q.x.toDouble(), Tint.ROSE, deg(q.x)), Slice(n.toDouble(), Tint.BLUE, deg(n), !right)) } }
        is Chase -> { val v = View.fit(fig!!.ps, whole, 38 * u, u * 40f); val shown = if (!done) emptyList() else q.win.route.take((k * (q.win.steps + 0.4f)).toInt().coerceAtMost(q.win.steps)); leaded(q.win, fig.pts, v, u, set, q.win.given.toSet() + shown.map { it.first }, if (q.win.goal in shown.map { it.first }) null else q.win.goal, lit = shown.lastOrNull()?.let { (c, w) -> if (w == Why.TRIANGLE) q.win.tris.firstOrNull { c in q.win.cornersOf(it) && (q.win.cornersOf(it) - c).all { x -> x in q.win.given || x in shown.map { s -> s.first } } } else null }) } } }
private fun FLAT(a: Int, b: Int): List<P> = triangle(a, b, 235.0).map { spin(it, P.O, 14.0) }
internal object Tag2 { /** The size of the gap beside corner C, between the glass and the rule. */ fun gap(text: String, ps: List<P>, base: Double) = inCorner(text, ps[1] + P.polar(80.0, base), ps[1], ps[2], color = if (text == "?") Hue.ruby else Hue.ink, size = if (text == "?") 25f else 18f, key = "gap") }
