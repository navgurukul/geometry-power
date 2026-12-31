package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.glow
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

// No set, no sack, no brackets. A thing somebody might really ask, and a reason that has to hold.

@Composable internal fun Prove37(stage: Stage) { val which = remember { if (stage.depth >= 4) stage.rng.nextInt(3) else stage.rng.nextInt(2) }; when (which) { 0 -> OddStool(stage); 1 -> DevSays(stage); else -> Impossible(stage) } }

/** A folding stool: two straight legs of [long] and [short] cm, bolted together. All of it in cm, from the bolt. */
internal class Stool(val long: Int, val short: Int, /** How far the bolt is from the seat end of the short leg. */ val at: Double, high: Double) { /** Ends: A, B on the seat, C, D on the floor, and the bolt M. */
    val ps: List<P> = run { val d = P(sqrt(sq(long / 2.0) - sq(high)), -high); val low = short - at; val c = P(-sqrt(sq(low) - sq(high)), -high); listOf(-d, -c * (at / low), c, d, P.O) }
    val tilt get() = ps[0].y - ps[1].y; private fun sq(x: Double) = x * x
    companion object { fun make(rng: Random): Pair<Stool, Stool> { val short = 2 * (20 + rng.nextInt(5)); val long = short + 2 * (3 + rng.nextInt(3)); val off = listOf(-6, -5, 5, 6).random(rng); val high = short * 0.5 * 0.62; return Stool(long, short, short / 2.0, high) to Stool(long, short, short / 2.0 + off, high) }
        /** The one proof there is, in plain steps, among two that only sound like one. */
        fun reason(rng: Random): Build { val m = Model.BOW; val c = Cast(m, "ABCDM") { it }; val given = listOf(m.id("AM = DM"), m.id("BM = CM")); val top = m.id("AB ∥ CD"); val proof = m.prove(maskOf(given), top, setOf(Br.SAS, Br.PARTS, Br.ALT_BACK))!!; val steps = proof.map { Line(it.out, How.STEP, it.br, it.legs) }; val last = steps.first { it.fact == top }; val twin = Line(m.twins, How.STEP, Br.ASA, m.rules.first { it.out == m.twins && it.br == Br.ASA && it.legs.any { l -> l !in given && l != m.seen } }.legs)
            return Build(c, given, top, proof, (listOf(Line(m.seen, How.SEEN)) + steps + last.copy(br = Br.ALT) + (if (rng.nextBoolean()) Line(m.id("∠ABM = ∠DCM"), How.LOOKS) else twin)).shuffled(rng), false) } } }

@Composable private fun OddStool(stage: Stage) { val sounds = LocalSounds.current; val (even, off) = remember { Stool.make(stage.rng) }; val q = remember { Stool.reason(stage.rng) }; var built by remember { mutableStateOf<Triple<String, Boolean, String>?>(null) }; var still by remember { mutableStateOf<Boolean?>(null) }; var told by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { stage.asked() }
    Asked(q) { if (built == null) AskBuild(q, AskState(stage, null, null, { g, ok, why -> built = Triple(g, ok, why); sounds.pop() }, {}, {}), task = "The bolt M is in the 'middle' of both legs. Tap lines, in order, that show the seat is 'level'.") { mod -> StoolCard(even, mod, true) }
    else { val (g, ok, why) = built!!; val right = ok && still == false; Place(if (!told) "Now the bolt is 'not' in the middle of the short leg. Is the seat still 'certain' to be level?" else if (right) "Yes: equal halves hold the seat level. With the bolt off the middle, 'BM = CM' is gone, and the seat leans." else if (!ok) why.substringBefore(". ").trimEnd('.') + ". These lines do hold, while M is in both middles:" else "Now BM is ${mark(off.at)} cm and CM is ${mark(off.short - off.at)} cm. The halves are not equal, so the seat leans.", Air.SHEET, high = 126, pad = { if (told) Go("Go on") { stage.done() } else { Reach { Soft("Still certain", Air.SHEET, still == true) { still = true }; Soft("Not any more", Air.SHEET, still == false) { still = false } }
            Go("That is my answer", still != null) { told = true; if (right) sounds.good() else sounds.note(260.0); stage.answered(q, if (right) q.answer else if (ok) "$g; still level with the bolt off the middle" else g, right, guess = 0.01, stage = 4) } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { StoolCard(if (told && !ok) even else off, Modifier.fillMaxWidth().weight(1f).heightIn(max = 280.dp), told); if (told && !ok) { val good = listOf(q.cast.model.seen to "from the picture") + q.proof.map { it.out to (if (it.br.twins) "${it.br.code}: ${it.legs.joinToString(", ") { l -> kept(q.cast.said[l]) }}" else it.br.plain) }; for ((i, l) in good.withIndex()) Written37(i + 1, q.cast.said[l.first], l.second, false, false, null) {} } } } } } }
private fun mark(x: Double) = if (x % 1.0 == 0.0) "${x.toInt()}" else "$x"
/** The stool on its floor, to scale. [seat]: its seat is drawn; otherwise a cloth hangs where it would be. */
@Composable private fun StoolCard(s: Stool, modifier: Modifier, seat: Boolean) { val names = rememberNames(); val (a, b, c, e, m) = s.ps; Canvas(modifier.background(Color(0xFFFFFDF6), RoundedCornerShape(10.dp)).border(1.2.dp, Color(0x40503A20), RoundedCornerShape(10.dp)).semantics { contentDescription = "A folding stool. Leg AD is ${s.long} centimetres, leg BC is ${s.short}. The bolt M is ${mark(s.at)} from B and ${mark(s.short - s.at)} from C." }) {
    if (size.height < 40.dp.toPx()) return@Canvas; val plot = Plot.fit(Span.of(s.ps + listOf(P(c.x - 5, c.y - 3), P(e.x + 5, e.y - 3), P(a.x - 5, a.y + 5), P(b.x + 5, b.y + 5))), size, 20.dp.toPx()); val f = plot.at(c).y; drawRect(Color(0xFFE6D3B1), Offset(1.dp.toPx(), f + 3.dp.toPx()), Size(size.width - 2.dp.toPx(), size.height - f - 6.dp.toPx())); drawLine(Color(0xFF8A6A42), Offset(0f, f + 3.dp.toPx()), Offset(size.width, f + 3.dp.toPx()), 2.dp.toPx())
    for ((p, q) in listOf(a to e, b to c)) { val u = plot.at(p); val v = plot.at(q); drawLine(Color(0xFF6F4A25), u, v, 13.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFC98F55), u, v, 9.dp.toPx(), StrokeCap.Round) }
    val u = (plot.at(b) - plot.at(a)).let { it / it.getDistance() }; val p = plot.at(a) - u * 20.dp.toPx(); val q = plot.at(b) + u * 20.dp.toPx(); if (seat) { drawLine(Color(0xFF7E2F2F), p - Offset(0f, 9.dp.toPx()), q - Offset(0f, 9.dp.toPx()), 15.dp.toPx(), StrokeCap.Round); drawLine(Color(0xFFD8655A), p - Offset(0f, 10.dp.toPx()), q - Offset(0f, 10.dp.toPx()), 10.dp.toPx(), StrokeCap.Round) }
    else { val t = minOf(p.y, q.y) - 22.dp.toPx(); drawRoundRect(Color(0xFFD0533A), Offset(p.x, t), Size(q.x - p.x, maxOf(p.y, q.y) - t + 5.dp.toPx()), CornerRadius(8.dp.toPx())); for (k in 1..5) drawLine(Color(0x55FFFFFF), Offset(p.x + (q.x - p.x) * k / 6f, t + 6.dp.toPx()), Offset(p.x + (q.x - p.x) * k / 6f, maxOf(p.y, q.y) - 2.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round) }
    for (z in listOf(c, e)) dot(plot, z, Color(0xFF33264A)); drawCircle(Color(0xFF39424F), 7.dp.toPx(), plot.at(m)); drawCircle(Color(0xFFFFC94D), 3.dp.toPx(), plot.at(m)); if (size.height > 150.dp.toPx()) names(plot, names, listOf(onSide(mark(s.at), b, m, a, size = 16f, key = "bm"), onSide(mark(s.short - s.at), m, c, a, size = 16f, key = "mc"), onSide(mark(s.long / 2.0), a, m, b, size = 16f, key = "am"), onSide(mark(s.long / 2.0), m, e, b, size = 16f, key = "md")) , Color(0xFFFFFDF6)); for ((x, z, by) in listOf(Triple("C", c, Offset(-19f, -5f)), Triple("D", e, Offset(19f, -5f)), Triple("M", m, Offset(0f, -21f)))) write(names.set, x, plot.at(z) + Offset(by.x.dp.toPx(), by.y.dp.toPx()), 30.dp.toPx(), 19f, Color(0xFF33264A)); if (seat) write(names.set, "A", plot.at(a) - Offset(24.dp.toPx(), -8.dp.toPx()), 30.dp.toPx(), 19f, Color(0xFF33264A)); if (seat) write(names.set, "B", plot.at(b) + Offset(24.dp.toPx(), 8.dp.toPx()), 30.dp.toPx(), 19f, Color(0xFF33264A)) } }

/** Dev's three sentences: the last holds the first. Is it true, has he shown it, and what would? Only words. */
internal class Loop(val q: Painted, rng: Random) { val cast = q.cast; val m = cast.model; val top = q.top; val open = q.given + m.seen; val used = q.lines[q.bad!! - 1]; /** To choose from: all he had, his ending, and one that nobody gave. */ val facts = (open + top + (m.stones - q.given.toSet() - top).filter { f -> !m.stands(maskOf(q.given), f) || m.prove(maskOf(q.given), f)!!.isNotEmpty() }.shuffled(rng).take(5 - open.size)).shuffled(rng)
    fun mended(xs: Collection<Int>) = xs.all { it in open } && m.rules.any { it.out == m.twins && it.br.holds && it.legs.toSet() == xs.toSet() }; val mend: Rule? = m.rules.firstOrNull { it.out == m.twins && it.br.holds && it.legs.all { l -> l in open } }
    companion object { fun make(rng: Random): Loop { while (true) { val q = Make.painted(rng, Look(tilt = rng.nextDouble()), Spoil.LOOP) ?: continue; if (q.given.size == 2 && q.cast.model.stands(maskOf(q.given), q.top)) Loop(q, rng).let { if (it.mend != null) return it } } } } }
@Composable private fun DevSays(stage: Stage) { val l = remember { Loop.make(stage.rng) }; val q = l.q; val c = l.cast; val m = l.m; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val top = c.said[l.top]; var ending by remember { mutableStateOf<Boolean?>(null) }; var shown by remember { mutableStateOf<Boolean?>(null) }; var step by remember { mutableStateOf(0) }; var legs by remember { mutableStateOf(emptySet<Int>()) }; var ok by remember { mutableStateOf(false) }
    fun finish(right: Boolean, given: String) { ok = right; step = 2; if (right) sounds.good() else sounds.note(260.0); stage.answered(q, given, right, guess = 0.03, stage = 3) }
    Asked(l) { Place(when (step) { 0 -> "Is Dev's ending 'certain', and does his reason show it?"; 1 -> "Mend it for him. What should 'the triangles match' stand on?"; else -> { val why = "The ticks hold the triangles without it."; if (ok) "Yes: he let his ending hold 'itself' up. $why" else if (ending == false) "His ending is certain: the ticks show it. Only his reason holds nothing." else if (shown == true) "He used '$top' to show '$top'. $why" else "These do not fix the triangles, or were never given. The ticks do." } }, Air.CLAY, high = 74, pad = { when (step) { 0 -> Go("That is what I say", ending != null && shown != null) { if (ending == true && shown == false) { step = 1; sounds.pop() } else finish(false, if (shown == true) "none" else "ending not certain") }; 1 -> Go("Now it holds", legs.size >= 2) { val r = l.mended(legs); finish(r, if (r) q.answer else "mended with " + c.list(legs.sorted())) }; else -> Go("Go on") { stage.done() } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { val note = "\"'$top', so the triangles match, so '$top'.\""
            // What he was told stays in sight: nobody can mend a reason without it. Once it is answered, the words become a figure.
            if (step == 2) FigureCard(c, l.mend!!.legs.let { x -> if (ok) legs else x }.filter { it != m.seen }, Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 210.dp).fillMaxHeight(), still = stage.still)
            else Column(Modifier.fillMaxWidth().background(Color(0x8CFFFFFF), RoundedCornerShape(8.dp)).padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(3.dp)) { Geo("Dev was told", style = sans(14.sp, Color(0xFF7A3A20), FontWeight.SemiBold)); Geo(kept(Make.told(c)), style = sans(17.sp, Color(0xFF33264A), FontWeight.SemiBold)); for (g in q.given) Geo(kept(c.said[g]), style = display(17.sp, Color(0xFF33264A))) }
            Column(Modifier.fillMaxWidth().background(Color(0xFFFFFDF6), RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)).border(1.2.dp, Color(0x5543160A), RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)).drawBehind { val o = Offset(size.width / 2, 2.dp.toPx()); drawCircle(Color(0x40000000), 8.dp.toPx(), o + Offset(1.dp.toPx(), 3.dp.toPx())); drawCircle(Color(0xFF7A1050), 7.dp.toPx(), o); drawCircle(Color(0x99FFFFFF), 2.dp.toPx(), o - Offset(2.dp.toPx(), 2.dp.toPx())) }.padding(horizontal = 18.dp, vertical = if (step == 0) 16.dp else 12.dp), Arrangement.spacedBy(4.dp)) { Geo("Dev wrote", style = sans(14.sp, Color(0xFF7A5A4A), FontWeight.SemiBold)); Geo(kept(note), style = sans(if (step == 0) 21.sp else 18.sp, Color(0xFF33264A), FontWeight.SemiBold), glow = Air.CLAY.hot) }
            if (step == 0) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Soft("The ending is certain", Air.CLAY, ending == true, modifier = Modifier.weight(1f)) { ending = true }; Soft("The ending is not certain", Air.CLAY, ending == false, modifier = Modifier.weight(1f)) { ending = false } }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Soft("His reason shows it", Air.CLAY, shown == true, modifier = Modifier.weight(1f)) { shown = true }; Soft("His reason does not", Air.CLAY, shown == false, modifier = Modifier.weight(1f)) { shown = false } } }
            else Pairs(l.facts) { f, mod -> Claim(c.said[f], f in legs, step == 1, Look2.STONE, if (step == 2 && f in (if (ok) legs else l.mend!!.legs.toSet())) true else null, mod) { legs = if (f in legs) legs - f else if (legs.size < 3) legs + f else legs } } } } } }

/** "Every triangle has two equal sides." Five lines, and a sketch that is honest about not being to scale. */
internal class Trick(val ab: Int, val ac: Int, val bc: Int) : Q("find-paint", 0.75, 4, 1 / 6.0) { override val cast get() = Cast(Model.KITE, "ABCD") { it }; override val words get() = true; var turn: (P) -> P = { it }; override val look: Look? get() = Look.of(true0().take(3))
    val ae = (ab + ac) / 2.0; val eb = ab - ae; /** Negative when F lies past C. */ val fc = ac - ae; val lines = listOf("∠OAE = ∠OAF" to "O is on the line that halves A", "AE = AF, OE = OF" to "△AOE ≅ △AOF", "OB = OC" to "O is on the square-on middle line", "EB = FC" to "△OEB ≅ △OFC", "AB = AC" to "AE + EB = AF + FC")
    private val lay: List<P> = run { val x = (ab * ab + bc * bc - ac * ac) / (2.0 * bc); val b = P.O; val c = P(bc, 0); val a = P(x, sqrt(ab * ab - x * x)); val u = (b - a).unit; val v = (c - a).unit; val e = a + u * ae; val f = a + v * ae; val h = (u + v).unit; val o = a + h * (ae / (h dot u)); listOf(a, b, c, o, e, f, P(bc / 2.0, 0.0)) }
    /** A, B, C, O, E, F and the middle of BC, as they truly lie. */ fun true0() = lay.map(turn)
    /** The sketch: O pulled inside, with E and F between the ends. */
    fun sketch(): List<P> { val (a, b, c) = lay; val o = P(bc * 0.5, a.y * 0.3); fun foot(q: P): P { val u = (q - a).unit; return a + u * ((o - a) dot u) }
        return listOf(a, b, c, o, foot(b), foot(c), lay[6]).map(turn) }
    /** Every line but the last is so. */ val bad = lines.indices.first { !holds(it) } + 1
    fun holds(i: Int): Boolean { val (a, b, c, o, e) = lay; val f = lay[5]; fun near(x: Double, y: Double) = abs(x - y) < 1e-6
        return when (i) { 0 -> near((e - a).unit dot (o - a).unit, (f - a).unit dot (o - a).unit); 1 -> near(a far e, a far f) && near(o far e, o far f) && near((e - a) dot (e - o), 0.0) && near((f - a) dot (f - o), 0.0); 2 -> near(o far b, o far c); 3 -> near(e far b, f far c); else -> near(ab.toDouble(), ac.toDouble()) } }
    override val answer = "line $bad"; override val bugAnswers = mapOf(Bug.LOOKS to "none")
    companion object { fun make(rng: Random): Trick { while (true) { val ac = 5 + rng.nextInt(3); val ab = ac + 2 + rng.nextInt(2); val bc = 5 + rng.nextInt(5); if (bc < ab + ac - 2 && bc > ab - ac + 1 && bc != ab && bc != ac) return Trick(ab, ac, bc) } } } }
@Composable private fun Impossible(stage: Stage) { val q = remember { Trick.make(stage.rng).also { t -> val look = stage.pose(); t.turn = look.posing(t.true0().take(3), stage.rng) } }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; var on by remember { mutableStateOf<Int?>(null) }; var told by remember { mutableStateOf<Boolean?>(null) }; val run = rememberRun(stage.still); val names = rememberNames(); val real = remember { q.true0() }; val sketch = remember { q.sketch() }; val v = run.v; val ps = if (v == 0f) sketch else if (v == 1f) real else sketch.zip(real) { a, b -> a + (b - a) * v.toDouble() }; val (a, b, c, o, e) = ps; val f = ps[5]; val done = told != null
    fun n(x: Double) = mark(abs(x))
    val sums = "${n(q.ae)} + ${n(q.eb)} = ${q.ab}, but ${n(q.ae)} − ${n(q.fc)} = ${q.ac}".replace(Regex(" ([+−=]) "), "\u00A0$1\u00A0"); val truth = "In a true drawing F lies 'past' C: $sums."
    Asked(q) { Place(if (done) (if (told == true) "Yes, line 5. $truth" else if (on == 0) "Then all triangles would have two equal sides! $truth" else "Line $on holds, even in a true drawing. Line 5 is the paint, for F lies 'past' C: $sums.") else "\"In 'every' triangle, AB = AC.\" That cannot be! Which line is only 'paint'?", Air.SHEET, high = 74, pad = { if (done) Go("Go on", enabled = !run.busy) { stage.done() } else Reach { Soft("All stand", Air.SHEET, on == 0) { on = if (on == 0) null else 0 }; Go("That is it", on != null) { val r = on == q.bad; told = r; stage.answered(q, if (on == 0) "none" else "line $on", r, guess = q.guess, look = q.look, stage = 4); if (r) sounds.good() else sounds.note(260.0); run.go(1600) } } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), Arrangement.spacedBy(5.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Canvas(Modifier.fillMaxWidth().weight(1f).heightIn(max = 320.dp).background(Color(0xFFFFFDF6), RoundedCornerShape(10.dp)).border(1.2.dp, Color(0x40503A20), RoundedCornerShape(10.dp)).semantics { contentDescription = if (done) "The same triangle drawn true: F is past C, outside the triangle." else "A sketch, not to scale. In triangle ABC the line that halves corner A meets the square-on line through the middle of BC at O. From O, square-on lines go to E on AB and to F on AC." }) { val plot = Plot.fit(Span.of(ps + sketch + (if (done) real else emptyList())), size, 24.dp.toPx()); val ink = Color(0xFF33264A); val low = Color(0xFF9A7FB8)
                area(plot, listOf(a, b, c), Color(0x40B79CE8)); val g = when (if (done) q.bad else on) { 1 -> listOf(e to a, a to f); 2 -> listOf(a to e, a to f, o to e, o to f); 3 -> listOf(o to b, o to c); 4 -> listOf(e to b, f to c); 5 -> listOf(a to b, a to c); else -> emptyList() }; for ((x, y) in g) glow(plot, x, y, if (done) Color(0xFFFF4D8D) else Color(0xFFFFC94D)); if (v > 0f) side(plot, c, f, low, 2.dp)
                for ((x, y) in listOf(a to o, o to ps[6], o to e, o to f, o to b, o to c)) side(plot, x, y, low, 2.dp); if (v == 0f || v == 1f) { corner(plot, a, e, o, color = low); corner(plot, a, f, o, color = low); corner(plot, b, ps[6], o, color = low) }; for ((x, y) in listOf(a to b, b to c, c to a)) side(plot, x, y, ink); for (p in ps.take(6)) dot(plot, p, ink); if (!run.busy) names(plot, names, "ABCOEF".mapIndexed { i, x -> name("$x", ps[i], ink, 17f) }, Color(0xFFFFFDF6)); if (!done) write(names.set, "not to scale", listOf(56.dp.toPx(), size.width - 56.dp.toPx()).flatMap { x -> listOf(13.dp.toPx(), size.height - 13.dp.toPx()).map { y -> Offset(x, y) } }.maxBy { z -> ps.take(6).minOf { (plot.at(it) - z).getDistance() } }, 100.dp.toPx(), 13f, Color(0xFF6B5B52)) }
            for ((i, l) in q.lines.withIndex()) Written37(i + 1, l.first, l.second, on == i + 1, !done, if (done && i + 1 == q.bad) false else null) { on = if (on == i + 1) null else i + 1 } } } } }
