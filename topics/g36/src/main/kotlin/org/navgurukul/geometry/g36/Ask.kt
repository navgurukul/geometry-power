package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.sans
import kotlin.random.Random

// One question, on plain paper, with no sheet, lamps or tape. Each family is answered by the hand that it is about: stamp, hatch, draw, stamp twice, turn, look on, pull about.

/** What a case looks like once it is told: gold when the claim is right, hatched dark when it breaks it, dots when the claim never spoke about it. */
internal fun saysCase(c: Case, hasIf: Boolean = true) = when (c) { Case.FITS -> "fits"; Case.BREAKS -> "breaks it"; Case.OUT -> if (hasIf) "no 'if'" else "" }
private val inkPath = Path()
@Composable internal fun Told36(ps: List<P>, case: Case?, modifier: Modifier, letter: String = "", says: String = told(ps), ink: Color = WAX, pad: Dp = 12.dp) = Canvas(modifier.semantics { contentDescription = listOf(letter, says, case?.let { saysCase(it).replace("'", "") } ?: "").filter { it.isNotEmpty() }.joinToString(". ") }) { val p = Plot.fit(ps, size, pad.toPx()); cased(p, ps, case, ink) }
internal fun DrawScope.cased(p: Plot, ps: List<P>, case: Case?, ink: Color = WAX) { inkPath.rewind(); ps.forEachIndexed { i, q -> val o = p.at(q); if (i == 0) inkPath.moveTo(o.x, o.y) else inkPath.lineTo(o.x, o.y) }; inkPath.close()
    if (case == Case.BREAKS) { val o = ps.map(p::at); clipPath(inkPath) { hatched(Rect(o.minOf { it.x }, o.minOf { it.y }, o.maxOf { it.x }, o.maxOf { it.y }), ink.copy(alpha = 0.55f)) } }
    if (case == Case.OUT) { val o = ps.map(p::at); clipPath(inkPath) { var y = o.minOf { it.y }; while (y < o.maxOf { it.y }) { var x = o.minOf { it.x }; while (x < o.maxOf { it.x }) { drawCircle(ink.copy(alpha = 0.35f), 1.2.dp.toPx(), Offset(x, y)); x += 7.dp.toPx() }; y += 7.dp.toPx() } } }
    val fill = if (case == Case.FITS) Color(0x88F2B632) else if (case == null) Color(0x22E0A21A) else null
    if (ps.size == 3) sorted(p, ps, ink, fill, 2.6.dp) else shape(p, ps, ink, fill, 2.6.dp) }

/** A triangle of this sort, drawn so that nothing is in doubt. */
internal fun oneOf(s: Sort, rng: Random): List<P> = if (s in Pool.clear) Pool.make(s, rng) else ON_DOTS.getValue(s).random(rng)

/** Letters for figures, on small discs. */
@Composable internal fun Tab36(text: String, on: Boolean) = Box(Modifier.size(24.dp).background(if (on) Color(0xFF8E1B30) else Color(0xFFF1E2C8), RoundedCornerShape(12.dp)), Alignment.Center) { T(text, sans(14.sp, if (on) Color.White else WAX, FontWeight.Bold)) }
@Composable internal fun Under36(text: String, color: Color = WAX) = T(text, sans(16.sp, color, FontWeight.Bold, TextAlign.Center), Modifier.fillMaxWidth())
@Composable internal fun ClaimBlock(claim: Claim, stamp: Verdict? = null, plain: Boolean = stamp != null) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { ClaimPaper(claim, stamp = stamp, plain = plain); if (claim.lanky) org.navgurukul.geometry.kit.Say(LANKY_IS, style = sans(15.sp, LocalGround.current.ink.copy(alpha = 0.88f)), glow = LocalGround.current.glow) }

/** The triangles that settle it, each on a card of its own and as big as the place allows. */
@Composable internal fun Exhibits(figs: List<Triple<List<P>, Case, String>>, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(8.dp)) { for ((ps, case, say) in figs) Column(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFFFFDF7), RoundedCornerShape(10.dp)).border(if (case == Case.BREAKS) 2.dp else 1.dp, if (case == Case.BREAKS) Color(0xFFA01B34) else Color(0xFFC7A987), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
    T(say, sans(16.sp, if (case == Case.BREAKS) Color(0xFFA01B34) else WAX, FontWeight.Bold)); Told36(ps, case, Modifier.weight(1f).fillMaxWidth(), pad = 7.dp) } }

/** What a question keeps while it is asked. */
internal class Asked(val stage: Stage, val q: Q) { var hints by mutableIntStateOf(0); var given by mutableStateOf<String?>(null); val tips = hints(q); val right get() = given == q.answer
    fun say(text: String, look: Look?) { if (given != null) return; given = text; stage.answered(q, text, text == q.answer, hints = hints, guess = q.luck, look = look, stage = q.stage) } }
@Composable internal fun HintPick(a: Asked) { if (a.given == null && a.hints < a.tips.size) Pick(if (a.hints == 0) "A hint" else "Another hint") { a.hints++ } }
@Composable internal fun Foot(a: Asked, go: String, ready: Boolean, leave: () -> Unit, commit: () -> Unit) = Reach { if (a.given != null) Go("Finish") { leave() } else { HintPick(a); Go(go, ready) { commit() } } }
private fun DrawScope.fibres() { for (i in 0 until 60) { val x = (i * 83 % 97) / 97f * size.width; val y = (i * 59 % 101) / 101f * size.height; drawLine(Color(0x11A06A2A), Offset(x, y), Offset(x + 9.dp.toPx(), y + ((i % 5) - 2).dp.toPx()), 1.dp.toPx()) } }

/** One question from any of the seven families. Reports once, shows why, then [leave]s. */
@Composable internal fun Question(stage: Stage, q: Q, leave: () -> Unit) { val a = remember { stage.asked(); Asked(stage, q) }; val sound = LocalSounds.current; LaunchedEffect(a.given) { if (a.given != null) if (a.right) sound.good() else sound.thud() }
    when (val t = q.task) { is Task.Judge -> JudgeAsk(a, t, leave); is Task.Tap -> TapAsk(a, t, leave); is Task.Draw -> DrawAsk(a, t, leave); is Task.Both -> BothAsk(a, t, leave); is Task.Turn -> TurnAsk(a, t, leave); is Task.Now -> NowAsk(a, t, leave); is Task.Split -> SplitAsk(a, t, leave) } }
private fun Asked.tip() = if (given == null && hints > 0) tips[hints - 1] else ""

/** What the two or three words of a verdict come to, for this claim. */
internal fun judged(c: Claim, said: Verdict): Pair<String, String> { val v = c.verdict(); val because = why(c) ?: ""; return when { v == Verdict.SOMETIMES -> (if (said == v) "Yes, 'sometimes': one fits, and one breaks it." else if (said == Verdict.ALWAYS) "One of these 'breaks' it, so it is not 'always'." else "One of these 'fits', so it is not 'never'.") to ""
    v == Verdict.ALWAYS -> (if (said == v) "Yes, 'always': no triangle breaks it." else if (said == Verdict.SOMETIMES) "'Sometimes' needs a breaker, and there is none: it is 'always'." else "This one fits, and all others do too: it is 'always'.") to because
    else -> (if (said == v) "Yes, 'never': no triangle fits it." else "No triangle fits it, so it is 'never'.") to because } }

@Composable private fun JudgeAsk(a: Asked, t: Task.Judge, leave: () -> Unit) { val c = t.claim; var scrap by remember { mutableStateOf(listOf<P>()) }; val said = Verdict.entries.firstOrNull { it.say == a.given }; val v = c.verdict()
    val shown = remember { val fits = c.fits().sortedBy { it !in Pool.clear }; val bad = c.breakers().sortedBy { it !in Pool.clear }; (when (v) { Verdict.SOMETIMES -> listOf(fits[0], bad[0]); Verdict.ALWAYS -> fits.take(2); else -> bad.take(2) }).map { oneOf(it, a.stage.rng) } }
    val posed = remember(a.given) { if (a.given == null) emptyList() else shown.map { posed(a.stage, it).ps } }; val (one, two) = if (said != null) judged(c, said) else "Is this true 'always', 'sometimes' or 'never'?" to a.tip().ifEmpty { "Try triangles on the cloth, then stamp." }
    Place(Rooms.paper, one, two, high = if (said == null) 134 else 72, back = { fibres() }, pad = { if (said == null) { HintPick(a); Stamps { a.say(it.say, null) } } else Go("Finish") { leave() } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp)) { ClaimBlock(c, if (said != null) v else null, true)
            if (said == null) DotCloth(scrap, 3, Modifier.weight(1f).fillMaxWidth(), ink = WAX, thread = Color(0xFFA01B34), paper = Color(0xFFFBF3E3), ground = { scrapCloth() }) { scrap = it }
            else Exhibits(posed.map { Triple(it, c.of(it), saysCase(c.of(it))) }, Modifier.weight(1f).fillMaxWidth().padding(top = if (c.p == null) 8.dp else 0.dp)) } } }
private fun DrawScope.scrapCloth() { drawRoundRect(Color(0x66FFFFFF), Offset.Zero, size, CornerRadius(8.dp.toPx())); drawRoundRect(Color(0x55A06A2A), Offset.Zero, size, CornerRadius(8.dp.toPx()), Stroke(1.2.dp.toPx())) }

@Composable private fun TapAsk(a: Asked, t: Task.Tap, leave: () -> Unit) { val figs = remember { t.tris.map { posed(a.stage, it) } }; var on by remember { mutableStateOf(setOf<Int>()) }; val c = t.claim; val done = a.given != null; val bad = figs.indices.filter { c.of(t.tris[it]) == Case.BREAKS }
    fun name(xs: Collection<Int>) = xs.sorted().joinToString(", ") { LETTERS[it] }
    val miss = bad.firstOrNull { it !in on }; val extra = on.firstOrNull { it !in bad }
    Place(Rooms.paper, if (!done) "Tap 'every' triangle that 'breaks' this claim." else if (a.right) (if (bad.size == 1) "Yes: ${LETTERS[bad[0]]} is the breaker, and one is enough." else "Yes: ${listed(bad.map { LETTERS[it] })} each break it.") else if (extra != null) (if (c.of(t.tris[extra]) == Case.OUT) "${LETTERS[extra]} does not have the 'if', so the claim says 'nothing' about it." else "${LETTERS[extra]} 'fits' the claim, so it breaks nothing.") else "${LETTERS[miss!!]} breaks it too.",
        if (done && !a.right) (if (bad.size == 1) "The breaker is ${LETTERS[bad[0]]}." else "The breakers are ${listed(bad.map { LETTERS[it] })}.") else a.tip(), high = 72, back = { fibres() }, pad = { Foot(a, "These break it", on.isNotEmpty(), leave) { a.say(name(on), figs[0].look) } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp)) { ClaimBlock(c); val across = if (figs.size == 4) 2 else 3
            for (row in figs.indices.chunked(across)) Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { for (i in row) Press({ on = if (i in on) on - i else on + i }, Modifier.weight(1f).fillMaxSize().semantics { contentDescription = "${LETTERS[i]}. ${told(t.tris[i])}" + if (i in on) ", chosen" else "" }, color = if (i in on) Color(0xFFFFDC8C) else Color(0xFFFFFDF7), shape = RoundedCornerShape(10.dp), border = if (done && i in bad) Color(0xFFA01B34) else if (i in on) Color(0xFF8E1B30) else Color(0xFFC7A987), borderWidth = if (i in on || done && i in bad) 2.5.dp else 1.dp, enabled = !done) {
                Column(Modifier.fillMaxSize().padding(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { Tab36(LETTERS[i], i in on); if (done) T(saysCase(c.of(t.tris[i])).replace("'", ""), sans(14.sp, if (i in bad) Color(0xFFA01B34) else WAX, FontWeight.Bold)) }
                    Canvas(Modifier.weight(1f).fillMaxWidth()) { cased(Plot.fit(figs[i].ps, size, 8.dp.toPx()), figs[i].ps, if (done) c.of(t.tris[i]) else null) } } }
                } } } }

@Composable private fun DrawAsk(a: Asked, t: Task.Draw, leave: () -> Unit) { val c = t.claim; var ps by remember { mutableStateOf(listOf<P>()) }; val done = a.given != null; val case = if (done) c.of(ps) else null
    val answer = remember { c.breakers(ON_DOTS.keys.toList()).sortedBy { it !in Pool.clear }.first().let { s -> ON_DOTS.getValue(s).sortedBy { kotlin.math.abs(org.navgurukul.geometry.core.geo.area(it) - 6) }[0] } }
    Place(Rooms.paper, when (case) { null -> "Draw a triangle that 'breaks' this claim."; Case.BREAKS -> if (c.p == null) "Yes: this 'one' triangle ends the claim." else "Yes: it has the 'if' and not the 'then', so it 'breaks' the claim."; Case.FITS -> "Yours 'fits' the claim, so it breaks nothing. This one breaks it."; Case.OUT -> "Yours does not have the 'if', so it breaks nothing. This one breaks it." }, if (done) "" else amiss(ps, 3) ?: a.tip().ifEmpty { "Tap three dots, or drag a corner to move it." }, high = 72, back = { fibres() }, pad = { Foot(a, "This breaks it", proper(ps, 3), leave) { val k = c.of(ps); a.say(if (k == Case.BREAKS) "breaks" else if (k == Case.FITS) "fits" else "no 'if'", Look.of(ps)) } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp)) { ClaimBlock(c); DotCloth(if (done && case != Case.BREAKS) answer else ps, 3, Modifier.weight(1f).fillMaxWidth(), done, !done, ink = WAX, thread = Color(0xFFA01B34), paper = Color(0xFFFBF3E3), ground = { scrapCloth() }) { ps = it } } } }

@Composable private fun BothAsk(a: Asked, t: Task.Both, leave: () -> Unit) { val c = t.claim; val r = remember { c.reverse }; val figs = remember { t.pics.map { posed(a.stage, it) } }; var one by remember { mutableStateOf<Verdict?>(null) }; var two by remember { mutableStateOf<Verdict?>(null) }; val done = a.given != null; val v = c.verdict(); val w = r.verdict()
    val say = when { !done -> "One claim, and the same words 'turned round': stamp 'both'."; a.right -> if (v == w) "Yes: this time both are '${v.say}'." else "Yes: turned round, it is a 'new' claim with its own answer."; v == w -> "Both are '${v.say}'."; else -> "The first is '${v.say}', and turned round it is '${w.say}'." }
    // A breaker for each claim that has one, or else one triangle that both of them fit.
    val proof = remember(done) { if (!done) emptyList() else { fun one(k: Claim, s: Sort, name: String) = posed(a.stage, oneOf(s, a.stage.rng)).ps.let { Triple(it, k.of(it), name) }
        val bad = listOf(c to "breaks the first", r to "breaks the turned one").mapNotNull { (k, name) -> k.breakers().sortedBy { it !in Pool.clear }.firstOrNull()?.let { one(k, it, name) } }; bad.ifEmpty { listOf(one(c, c.fits().sortedBy { it !in Pool.clear }[0], "fits both")) } } }; var scrap by remember { mutableStateOf(listOf<P>()) }
    Place(Rooms.paper, say, if (done) (why(c) ?: why(r) ?: "Each has a breaker of its own.") else a.tip(), high = 72, back = { fibres() }, pad = { Foot(a, "Those two stamps", one != null && two != null, leave) { a.say("${one!!.say}, ${two!!.say}", figs.firstOrNull()?.look) } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) { val room: @Composable (Claim, Verdict?, Verdict, String, (Verdict) -> Unit) -> Unit = { k, on, truth, whose, set -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { ClaimPaper(k, stamp = if (done) truth else null); if (!done) Stamps(on, true, whose, onStamp = set) } }
            room(c, one, v, "First:") { one = it }
            if (done) Exhibits(proof, Modifier.weight(1f).fillMaxWidth())
            else if (figs.isNotEmpty()) Row(Modifier.fillMaxWidth().weight(1f, false).heightIn(max = 170.dp), Arrangement.spacedBy(8.dp)) { for (f in figs) Figure36(f.ps, Modifier.weight(1f).fillMaxSize()) }
            else BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) { if (maxHeight >= 140.dp) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { T("Scrap cloth: tap three dots.", sans(15.sp, WAX, FontWeight.Medium)); DotCloth(scrap, 3, Modifier.weight(1f).fillMaxWidth(), ink = WAX, thread = Color(0xFFA01B34), paper = Color(0xFFFBF3E3), ground = { scrapCloth() }) { scrap = it } } }
            room(r, two, w, "Turned:") { two = it }; if (c.lanky) org.navgurukul.geometry.kit.Say(LANKY_IS, style = sans(15.sp, WAX), glow = Rooms.paper.glow) } } }

@Composable private fun TurnAsk(a: Asked, t: Task.Turn, leave: () -> Unit) { val rule = t.rule; var on by remember { mutableStateOf(setOf<String>()) }; val done = a.given != null; val must = remember { rule.must }; val run by rememberRun(if (done) "x" else null, a.stage.still, 900); val missed = must.firstOrNull { it !in on }; val extra = on.firstOrNull { it !in must }
    Place(Rooms.paper, if (!done) (if (rule.claim == null) "Which cards 'must' you turn to check this rule?" else "Which cards 'must' you turn to test this claim?") else if (a.right) "Yes: only these two could 'hide' a breaker." else cardWhy(rule, missed ?: extra!!), if (done) "" else a.tip().ifEmpty { if (rule.claim == null) "Each has its other half on the back." else "Each is a triangle, with its other half on the back." }, high = 72, back = { fibres() }, pad = { Foot(a, "Turn these", on.isNotEmpty(), leave) { a.say(rule.faces.filter { it in on }.joinToString(", "), null) } }) {
        Column(Modifier.fillMaxSize().padding(vertical = 6.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) { Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().background(CREAM, RoundedCornerShape(7.dp)).border(1.5.dp, Color(0x553A1A1C), RoundedCornerShape(7.dp)).padding(12.dp), Alignment.Center) { T(rule.say, sans(18.sp, WAX, FontWeight.SemiBold, TextAlign.Center)) }
            FourCards(t.order, Modifier.weight(1f, false)) { f, m -> val need = f in must; val back = rule.backs(f).firstOrNull { rule.broken(f, it) } ?: rule.backs(f)[0]; FlipCard(f, back, if (done && need) part(run, 0.1f, 0.9f) else 0f, f in on, !done, if (!done) (if (f in on) Foot36("turn this one") else null) else if (need) (if (run > 0.6f) Foot36("could break it", false) else null) else Foot36("cannot break it", true), m) { on = if (f in on) on - f else on + f } } } } }

@Composable private fun NowAsk(a: Asked, t: Task.Now, leave: () -> Unit) { val done = a.given != null; val left = t.all?.minus(t.tried)
    val paper = if (t.all == null) "${t.who}'s claim: “Every triangle …”" else "“${t.says}”"; val seen = if (t.all == null) "${t.tried} triangles were tried" else "${t.who} looked at ${if (t.tried == t.all) "all ${t.all}" else "${t.tried} of the ${t.all}"}"
    val count = if (t.all == null) (if (t.failed == 0) "all ${t.tried} fit it" else if (t.failed == 1) "'one' did not fit" else "'two' did not fit") else if (t.failed == 0) "every one was so" else if (t.failed == 1) "'one' was not so" else "'two' were not so"
    val end = when (a.q.answer) { BROKEN -> "'Broken': ${if (t.failed == 1) "one" else "two"} against it, and 'every' no longer holds."; CERTAIN -> "'Certain': all ${t.all} were looked at, and none is left."; else -> if (t.all == null) "'Not settled': there is always a next triangle, and it may break it." else "'Not settled': ${if (left == 1) "one is" else "$left are"} still unseen, and ${if (left == 1) "it" else "any of them"} could break it." }
    Place(Rooms.paper, if (done) end else "$seen, and $count.", if (done) (if (a.right) "" else when (a.given) { CERTAIN -> if (t.failed > 0) "One breaker is enough to end it." else "To be certain, look at 'all' of them, or give a reason."; OPEN -> if (t.failed > 0) "More fits cannot mend it." else "Nothing is left to look at."; else -> "Nothing has broken it so far." }) else a.tip().ifEmpty { "What can be said 'now'?" }, high = if (done) 72 else 184, back = { fibres() },
        pad = { if (done) Go("Finish") { leave() } else { HintPick(a); Reach { Pick("It is broken") { a.say(BROKEN, null) }; Pick("It is certain") { a.say(CERTAIN, null) }; Pick("Not settled yet") { a.say(OPEN, null) } } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) { Paper36(paper); Canvas(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp).semantics { contentDescription = "${t.tried - t.failed} ticks, ${t.failed} crosses" + if (t.all == null) ", and no end of triangles still to try" else ", ${left} still unseen" }) { looked(t) } } } }
/** Every case looked at, one mark each: a tick, a cross, an empty box. With no end of cases the boxes run off the paper. */
private fun DrawScope.looked(t: Task.Now) { val shown = t.all ?: (t.tried + maxOf(24, t.tried / 2)); var n = 6; while (true) { val s = size.width / n; if (kotlin.math.ceil(shown / n.toFloat()) * s <= size.height) break; n++ }; val s = minOf(size.width / n, 44.dp.toPx()); val across = (size.width / s).toInt(); val rows = kotlin.math.ceil(shown / across.toFloat()).toInt(); val x0 = (size.width - across * s) / 2; val y0 = (size.height - rows * s) / 2; val ink = Color(0xFF3F7A33); val w = (s * 0.09f).coerceAtLeast(1.2.dp.toPx())
    val crosses = when (t.failed) { 0 -> emptySet(); 1 -> setOf(t.tried * 5 / 8); else -> setOf(t.tried * 3 / 8, t.tried * 7 / 8) }
    for (i in 0 until shown) { val o = Offset(x0 + (i % across + 0.5f) * s, y0 + (i / across + 0.5f) * s); val seen = i < t.tried; val fade = if (t.all == null && !seen) (1f - (i - t.tried) / (shown - t.tried).toFloat()) else 1f; val r = s * 0.4f
        drawRoundRect(if (i in crosses) Color(0xFFFFD9D4) else if (seen) Color(0xFFE4F0D6) else Color(0x33FFFFFF), o - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * 0.3f)); if (!seen) drawRoundRect(Color(0xFFA98A66).copy(alpha = 0.9f * fade), o - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * 0.3f), Stroke(1.2.dp.toPx()))
        if (i in crosses) { drawLine(Color(0xFFB3202C), o - Offset(r, r) * 0.6f, o + Offset(r, r) * 0.6f, w * 1.3f, StrokeCap.Round); drawLine(Color(0xFFB3202C), o + Offset(-r, r) * 0.6f, o + Offset(r, -r) * 0.6f, w * 1.3f, StrokeCap.Round) } else if (seen) { drawLine(ink, o + Offset(-r * 0.55f, 0f), o + Offset(-r * 0.1f, r * 0.5f), w, StrokeCap.Round); drawLine(ink, o + Offset(-r * 0.1f, r * 0.5f), o + Offset(r * 0.6f, -r * 0.5f), w, StrokeCap.Round) } } }

@Composable private fun SplitAsk(a: Asked, t: Task.Split, leave: () -> Unit) { var at by remember { mutableStateOf(t.start) }; val done = a.given != null; val w = t.word; var moved by remember { mutableIntStateOf(0) }; val sample = remember { splitter(w) }; val shown = if (done && !w.same && a.given != "split") sample!! else at
    Place(Rooms.paper, if (!done) "The 'same' meaning, or can you make a shape that only 'one' book takes?" else if (a.right) (if (w.same) "Yes, they say the 'same'." else "Split: one takes it, and the other 'refuses'.") else if (w.same) "No shape can split them: they say the 'same'." else if (a.given == "same") "They are not the same: this shape 'splits' them." else "Your shape did not split them, but this one 'does'.", if (done) w.because else amiss(at, 4) ?: a.tip().ifEmpty { "Drag a corner, or tap a dot for it." }, high = 72, back = { fibres() },
        pad = { if (done) Go("Finish") { leave() } else Reach { HintPick(a); Pick("They say the same") { a.say("same", null) }; Go("This splits them", moved > 0 && proper(at, 4)) { a.say(if (Words.splits(w, at)) "split" else "not split", Look.of(at)) } } }) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) { Pair36(a = { Book(w.name, w.old.says, true, if (done) Words.takes(w.old, shown) else null, it) }, b = { Book(w.name, w.new.says, false, if (done) Words.takes(w.new, shown) else null, it) })
            DotCloth(shown, 4, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), done, !done, ink = WAX, thread = Color(0xFFA01B34), paper = Color(0xFFFBF3E3), ground = { scrapCloth() }) { at = it; moved++ } } } }
/** A shape on the dots that one reading takes and the other refuses; null when there is none. */
internal fun splitter(w: Word): List<P>? = if (w.same) null else SPLITTERS.firstOrNull { Words.splits(w, it) }
private val SPLITTERS = listOf(listOf(P(1, 1), P(4, 2), P(5, 5), P(2, 4)), listOf(P(1, 1), P(5, 1), P(5, 3), P(1, 5)), listOf(P(1, 1), P(5, 1), P(5, 4), P(1, 4)), listOf(P(0, 1), P(6, 1), P(4, 4), P(1, 4)), listOf(P(3, 0), P(5, 2), P(3, 5), P(1, 2)), listOf(P(1, 1), P(5, 1), P(6, 3), P(2, 3)))
