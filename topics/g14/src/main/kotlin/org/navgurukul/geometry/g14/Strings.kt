package org.navgurukul.geometry.g14

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.line
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.random.Random

// "Where could the pin hide?": strings from a loose pin to a point and its twin. Where they match, plant a flag. The flags stand in a row; two rows cross at the only place left.

private val FELT = Span(P(-6.9, -6.9), P(6.9, 6.9)); private val CORAL = Color(0xFFFF9C86); private val SKY = Color(0xFF9BE0F2); private val CREAM = Color(0xFFFFF7DC); private val LILAC = Color(0xFFE6C2FA)
/** The nearest place that is as far from one end as from the other. */
internal fun onRow(p: P, a: P, a2: P): P { val m = mid(a, a2); val d = (a2 - a).left.unit; return m + d * ((p - m) dot d) }

@Composable
internal fun TwoStrings(stage: Stage) { var n by remember { mutableIntStateOf(0) }; val puzzles = remember { List(3) { spun(stage.rng, tall = 6.2) } + spun(stage.rng, slid = true, tall = 6.2) }
    // Two rows are old news at depth 4: there they stand already, and the question is about a third.
    val order = remember { if (stage.depth >= 4) listOf(-1, 2, 3) else listOf(0, 1, 2, 3) }
    key(n) { when (val k = order[n]) { -1 -> ThirdRow(stage, remember { spunThree(stage.rng, tall = 6.2) }) { n++ }; 3 -> NeverMeet(stage, puzzles[3]) { stage.done(Keepsake("The centre is as far from a point as from its twin. All such places stand in one straight row, and two rows cross at the centre.", "OA = OA′ and OB = OB′", if (stage.depth >= 4) "Three rows on a felt board, for three corners, and all three cross at one place." else "Two rows of flags on a felt board, crossing once.")) }; else -> OnePin(stage, puzzles[k], k) { n++ } } } }

private fun DrawScope.felt() { drawRect(Brush.radialGradient(listOf(Color(0xFF7B8C45), Color(0xFF5E6E32)), center, size.maxDimension * 0.7f)); val r = Random(5); repeat(260) { val c = Offset(r.nextFloat() * size.width, r.nextFloat() * size.height); val d = r.nextFloat() * 6.28f; drawLine(Color.White.copy(alpha = 0.06f), c, c + Offset(kotlin.math.cos(d), kotlin.math.sin(d)) * 7.dp.toPx(), 1.dp.toPx()) } }
/** A string, a little slack until it matches, with its length on a paper tag. */
private fun DrawScope.string(plot: Plot, a: P, b: P, color: Color, on: Boolean) { val p = plot.at(a); val q = plot.at(b); drawLine(Color.Black.copy(alpha = 0.22f), p + Offset(2.dp.toPx(), 3.dp.toPx()), q + Offset(2.dp.toPx(), 3.dp.toPx()), 3.dp.toPx(), StrokeCap.Round); drawLine(color, p, q, (if (on) 4 else 2.5f).toFloat().dp.toPx(), StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.5f), p, q, 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))) }
/** All the places as far from [a] as from its twin. */
private fun DrawScope.rowOf(plot: Plot, a: P, a2: P, color: Color) { val m = mid(a, a2); val d = (a2 - a).left.unit; line(plot, m - d, m + d, color.copy(alpha = 0.85f), 3.dp) }
/** Paper tags with the lengths of both strings. */
private fun DrawScope.lengths(p: Plot, ink: GeoSetter, pin: P, a: P, a2: P, on: Boolean) { for ((e, o) in listOf(a to a2, a2 to a)) if ((e far pin) > 3.2) { val c = beside(p.at(pin), p.at(e), p.at(o)); tag(ink, c, num1(pin far e), on); for (x in -1..1) p.ink.dot(c + Offset(14 * x.dp.toPx(), 0f), 13.dp.toPx()) } }
/** Beside the middle of the string from [a] to [b], on the side away from [other], so that the two lengths never cover each other. */
private fun DrawScope.beside(a: Offset, b: Offset, other: Offset): Offset { val d = b - a; val o = other - a; val n = Offset(-d.y, d.x) / d.getDistance().coerceAtLeast(1f) * (if (d.x * o.y - d.y * o.x > 0) -1f else 1f); return (a + b) / 2f + n * (abs(n.x) * 27 + abs(n.y) * 13 + 5).dp.toPx() }
private fun DrawScope.tag(set: GeoSetter, c: Offset, text: String, on: Boolean) { val w = (text.length * 6 + 9).dp.toPx(); val h = 13.dp.toPx(); drawRoundRect(if (on) Color(0xFFFFE38F) else Color(0xFFFFFDF4), c - Offset(w, h), androidx.compose.ui.geometry.Size(2 * w, 2 * h), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())); geo(set, text, c, display(17.sp, Color(0xFF2E3512), FontWeight.Bold)) }
private fun DrawScope.smallFlag(c: Offset, color: Color) { drawLine(Color(0xFFFFFBEA), c, c - Offset(0f, 22.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round); drawPath(Path().apply { moveTo(c.x, c.y - 22.dp.toPx()); lineTo(c.x + 13.dp.toPx(), c.y - 17.dp.toPx()); lineTo(c.x, c.y - 12.dp.toPx()); close() }, color); drawCircle(Color(0xFFFFFBEA), 3.dp.toPx(), c) }
private fun DrawScope.pair(plot: Plot, s: Spun, film: Move?) { val ps = listOf(s.a, s.b, s.c); area(plot, ps, Color(0x33FFFFFF)); shape(plot, ps, CREAM, null, 2.5.dp); val im = film?.apply(ps) ?: ps.map(s.move::apply); if (film != null) shape(plot, ps.map(s.move::apply), Color(0xFFFFE38F).copy(alpha = 0.8f), null, 2.dp, dash = true); area(plot, im, Color(0x40FFE38F)); shape(plot, im, Color(0xFFFFE38F), null, 2.5.dp) }

/**
 * One puzzle. The first is done step by step; in the second A's row stands already; the third is the learner's own.
 */
@Composable
private fun OnePin(stage: Stage, s: Spun, round: Int, onNext: () -> Unit) { val t = Hue.felt; val set = rememberNames(); val ink = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val signs = stage.depth >= 4; val o = s.pin!!
    var pin by remember { mutableStateOf(if (round < 2) P(0.0, -5.6) else P(-5.4, -5.4)) }; var flags by remember { mutableStateOf(listOf<List<P>>(emptyList(), emptyList())) }; var rows by remember { mutableStateOf(listOf(round == 1, false)) }; var hints by remember { mutableIntStateOf(0) }; var tries by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var state by remember { mutableStateOf("PIN") }; val back = rememberEase(0.0, stage.still)
    /** Which pair the strings are tied to: 0 is A, 1 is B. */
    val i = if (round == 2) -1 else if (!rows[0]) 0 else 1; val ends = listOf(s.a to s.a2, s.b to s.b2); val both = rows.all { it }
    fun gapOf(j: Int, p: P = pin) = abs((p far ends[j].first) - (p far ends[j].second))
        fun match(j: Int) = gapOf(j) < 0.05
    fun settle(p: P): P { if (both || round == 2) { if ((p far o) < 0.55) return o; for (j in 0..1) { val q = onRow(p, ends[j].first, ends[j].second); if ((q far p) < 0.22) return q }; return p }; val q = onRow(p, ends[i].first, ends[i].second); return if ((q far p) < 0.42) q else p }
    fun put(p: P) { if (state != "PIN") return; moved = true; val was = i >= 0 && match(i); pin = settle(FELT.wider(-0.4).keep(p)); if (i >= 0 && match(i) && !was) { buzz(); sounds.note(660.0, 120) } }
    fun plant() { if (i < 0 || both || !match(i) || flags[i].any { (it far pin) < 1.1 }) return; flags = flags.toMutableList().also { it[i] = it[i] + pin }; sounds.pop(); if (flags[i].size >= (if (i == 0) 3 else 2)) { rows = rows.toMutableList().also { it[i] = true }; sounds.good() } }
    fun turn() { val ok = pin.near(o, 1e-6); tries++; if (tries == 1) { val h = mid(s.a, s.a2); stage.answered(Told("find-pin", 0.5 + 0.15 * round, say(o), buildMap { if (h != o) put(Bug.HALF, say(whole(h))); put(Bug.MIDDLE, say(whole(centroid(listOf(s.a, s.b, s.c))))) }.filterValues { it != say(o) }), if (ok) say(o) else if ((h far pin) < 0.8) say(whole(h)) else say(P(pin.x + 0.0, pin.y)).let { if (it == say(o)) "$it?" else it }, hints = hints, look = Look.of(listOf(s.a, s.b, s.c)), stage = stage.depth, turned = abs(s.move.turn)) }
        state = "TURN"; back.set(0.0); back.go(1.0, 1300) { state = if (ok) "HOME" else "MISS"; if (ok) sounds.good() else sounds.thud() } }
    val near = moved && i >= 0 && !both && match(i); val n = if (i >= 0) flags[i].size else 0; val nm = if (i == 1) "B" else "A"
    fun lens(j: Int) = lens(pin far ends[j].first, pin far ends[j].second)
    Place(t, when { state == "HOME" -> if (round == 0) "Two rows, 'one' crossing: the 'centre' of the spin." else if (round == 1) "One point gives a row of pins, but 'two' points give the 'one' pin." else if (hints == 0) "Found, with no rows drawn at all!" else "Found: both pairs of strings match."; state == "MISS" -> "All three corners 'miss' by the same step. The pin is not there."; state == "TURN" -> "Turning it round your pin..."
            round == 2 -> "This one is 'yours'. Put the pin where 'both' pairs of strings match."; both -> "The rows 'cross once'. Put the pin there."; i == 0 && n == 0 -> if (signs) "Move O until OA '=' OA′." else "Move the pin until its two strings 'match'."; i == 0 -> if (n == 1) "Could the pin be 'somewhere else' too? Find two more places." else "One more. What do the flags make?"
            round == 1 && n == 0 -> "A's row stands already. Find two flags for 'B'."; n == 0 -> "A allows a whole 'row' of pins. Now the strings go to 'B'." else -> "One more flag for B." },
        when { state == "HOME" -> if (signs) "OA = OA′ and OB = OB′." else "Only there do both pairs match."; state != "PIN" -> ""; i == 0 && n == 0 && round == 0 -> "This triangle spun, and A went to A′."; else -> "" }, pad = {
        if (state == "PIN") { if (round < 2 && !both) Plate(t, (if (signs) "O$nm, O${nm}′:  " else "") + lens(i)) else Plate(t, "A: ${lens(0)}    B: ${lens(1)}", most = "A: 10.0 ≠ 10.0    B: 10.0 ≠ 10.0"); Nudges(t, "Pin") { d -> put(pin + d * 0.5) } }
        Line { if (state == "PIN" && round == 2 && !both && hints < 2) Card(if (hints == 0) "Show A's row" else "Show B's row") { hints++; rows = listOf(true, hints > 1) }
            when { state == "HOME" -> Go(t, "Next", onTap = onNext); state == "MISS" -> Go(t, "Move the pin") { state = "TURN"; back.go(0.0, 500) { state = "PIN" } }; round == 2 || both -> Go(t, "Turn it", state == "PIN" && moved) { turn() }; else -> Go(t, "Plant a flag", near && flags[i].none { (it far pin) < 1.1 }) { plant() } } } }, low = 170) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), FELT) }
        Backdrop { felt() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle and its twin on a felt board, with a loose pin"; shows(Seen(state, plot::at, s, pin to if (both) -1 else i)) }.placing(plot, 1.5, { state == "PIN" }, { put(it) }, onEnd = { if (!it && i >= 0) plant() })) { val p = Plot(plot.rect, plot.bounds)
            for (j in 0..1) if (rows[j]) rowOf(p, ends[j].first, ends[j].second, if (j == 0) CORAL else SKY)
            pair(p, s, if (state == "PIN") null else Move.spin(pin, short(s.move.turn) * back.v)); for (j in 0..1) if (state == "PIN" && (j == i || round == 2 || both)) { val on = match(j); val c = if (on) Color(0xFFFFE38F) else if (j == 0) CORAL else SKY; string(p, pin, ends[j].first, c, on); string(p, pin, ends[j].second, c, on) }
            for (j in 0..1) for (f in flags[j]) smallFlag(p.at(f), if (j == 0) CORAL else SKY)
            if (state == "MISS") { val v = o.let { s.move.apply(s.a) - Move.spin(pin, s.move.turn).apply(s.a) }; for (a in listOf(s.a, s.b, s.c)) { val q = Move.spin(pin, s.move.turn).apply(a); arrow(p, q, q + v, Color.White, 3.dp) } }
            for ((q, c) in listOf(s.a to CORAL, s.a2 to CORAL, s.b to SKY, s.b2 to SKY)) { drawCircle(Color(0x40000000), 8.dp.toPx(), p.at(q) + Offset(1.dp.toPx(), 2.dp.toPx())); dot(p, q, c, 7.dp) }
            pushPin(p.at(pin), if (state == "HOME") Color(0xFFFFC93C) else Hue.pin, size = 13f); p.ink.dot(p.at(pin), 14.dp.toPx())
            if (state == "PIN" && !both && i >= 0) lengths(p, ink, pin, ends[i].first, ends[i].second, match(i))
            names(p, set, listOf(name("A", s.a, CORAL), name("A′", s.a2, CORAL), name("B", s.b, SKY), name("B′", s.b2, SKY)) + if (signs || state == "HOME") listOf(name("O", pin, Color.White)) else emptyList(), Color(0xFF66763A)) }
    } }
/** Two lengths side by side. When they are not equal but look so to one decimal, it says they are only about equal. */
internal fun lens(a: Double, b: Double): String { val x = num1(a); val y = num1(b); return "$x ${if (abs(a - b) < 0.05) "=" else if (x == y) "≈" else "≠"} ${if (abs(a - b) < 0.05) x else y}" }
/** One decimal always, so that lengths can be compared by looking. */
private fun num1(v: Double) = String.format(java.util.Locale.ROOT, "%.1f", v)

// ------------------------------------------------------------------------------------------------ a third row

/** A's row and B's row stand already. Where will C's go? Say it, plant it, and say why. */
@Composable
private fun ThirdRow(stage: Stage, s: Spun, onNext: () -> Unit) { val t = Hue.felt; val set = rememberNames(); val ink = rememberGeo(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val o = s.pin!!; remember { stage.asked() }
    var bet by remember { mutableStateOf<Boolean?>(null) }; var pin by remember { mutableStateOf(P(0.0, -5.6)) }; var moved by remember { mutableStateOf(false) }; var flags by remember { mutableStateOf(listOf<P>()) }; var why by remember { mutableStateOf<Boolean?>(null) }; val whys = remember { listOf(true, false).shuffled(stage.rng) }; val stands = flags.size >= 2; val on = moved && abs((pin far s.c) - (pin far s.c2)) < 0.05; val fresh = flags.none { (it far pin) < 1.1 }
    fun say(x: Boolean) { bet = x; stage.answered(Told("find-pin", 0.65, "the same crossing"), if (x) "the same crossing" else "somewhere else", guess = 0.5, look = Look.of(listOf(s.a, s.b, s.c)), stage = 4, turned = abs(s.move.turn)) }
    fun put(p: P) { if (bet == null || stands) return; val was = on; moved = true; val k = FELT.wider(-0.4).keep(p); val q = onRow(k, s.c, s.c2); pin = if ((q far k) < 0.42) q else k; if (!was && abs((pin far s.c) - (pin far s.c2)) < 0.05) { buzz(); sounds.note(660.0, 120) } }
    fun plant() { if (!on || stands || !fresh) return; flags = flags + pin; if (flags.size >= 2) sounds.good() else sounds.pop() }
    fun because(x: Boolean) { why = x; stage.answered(Told("find-pin", 0.7, "OC = OC′", mapOf(Bug.HALF to "halfway")), if (x) "OC = OC′" else "halfway", guess = 0.5, stage = 4); if (x) sounds.good() else sounds.pop() }
    Place(t, when { bet == null -> "A's row and B's row cross here. Will C's row go through the 'same' place?"; !stands -> if (flags.isEmpty()) "Find two flags for 'C' and see. Its strings must match." else "One more flag for C."; why == null -> if (bet == true) "It does, just as you said. 'Why' must it?" else "It does go through the 'same' place. 'Why' must it?"; why == true -> "Yes: O is as far from C as from C′, so it is on C's 'row'."; else -> "O need not be halfway, but it stays 'as far' from C as from C′." },
        when { why != null -> "One centre, so all rows cross at O."; else -> "" }, pad = {
        when { bet == null -> Line { Card("Yes, always") { say(true) }; Card("No, not always") { say(false) } }
            !stands -> { Plate(t, "C, C′:  " + lens(pin far s.c, pin far s.c2)); Nudges(t, "Pin") { d -> put(pin + d * 0.5) }; Go(t, "Plant a flag", on && fresh) { plant() } }
            why == null -> for (w in whys) Card(if (w) "A spin keeps OC the same length" else "O is halfway from C to C′") { because(w) }
            else -> Go(t, "Next", onTap = onNext) } }, low = 170) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), FELT) }
        Backdrop { felt() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle and its twin on a felt board, with two rows that cross"; shows(Seen(if (bet == null) "THIRD0" else if (!stands) "THIRD1" else if (why == null) "THIRD2" else "THIRD3", plot::at, s, pin to 2)) }.placing(plot, 1.5, { bet != null && !stands }, { put(it) }, onEnd = { if (!it) plant() })) { val p = Plot(plot.rect, plot.bounds)
            rowOf(p, s.a, s.a2, CORAL); rowOf(p, s.b, s.b2, SKY); if (stands) rowOf(p, s.c, s.c2, LILAC); pair(p, s, null)
            if (bet != null && !stands) { val c = if (on) Color(0xFFFFE38F) else LILAC; string(p, pin, s.c, c, on); string(p, pin, s.c2, c, on) }; for (f in flags) smallFlag(p.at(f), LILAC)
            if (stands) { for (e in listOf(s.c, s.c2)) { string(p, o, e, Color(0xFFFFE38F), true); val from = p.at(o); val to = p.at(e); for (k in 1..7) p.ink.dot(from + (to - from) * (k / 8f), 5.dp.toPx()) }; for (f in flags) p.ink.dot(p.at(f) + Offset(4.dp.toPx(), -9.dp.toPx()), 8.dp.toPx()) }
            for ((q, c) in listOf(s.a to CORAL, s.a2 to CORAL, s.b to SKY, s.b2 to SKY, s.c to LILAC, s.c2 to LILAC)) { drawCircle(Color(0x40000000), 8.dp.toPx(), p.at(q) + Offset(1.dp.toPx(), 2.dp.toPx())); dot(p, q, c, 7.dp) }
            drawCircle(Color.White, 6.dp.toPx(), p.at(o)); drawCircle(Color(0xFF2E3512), 6.dp.toPx(), p.at(o), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())); p.ink.dot(p.at(o), 9.dp.toPx())
            if (bet != null && !stands) { pushPin(p.at(pin), size = 13f); p.ink.dot(p.at(pin), 14.dp.toPx()); lengths(p, ink, pin, s.c, s.c2, on) }
            names(p, set, listOf(name("A", s.a, CORAL), name("A′", s.a2, CORAL), name("B", s.b, SKY), name("B′", s.b2, SKY), name("C", s.c, LILAC), name("C′", s.c2, LILAC), name("O", o, Color.White)), Color(0xFF66763A)) } } }

// ------------------------------------------------------------------------------------------------ rows that never meet

@Composable
private fun NeverMeet(stage: Stage, s: Spun, onNext: () -> Unit) { val t = Hue.felt; val set = rememberNames(); val sounds = LocalSounds.current; var said by remember { mutableStateOf<String?>(null) }; val k = rememberEase(0.0, stage.still)
    fun say(x: String) { said = x; stage.answered(Told("which-move", 0.6, WhichMove.SLIDE), x, guess = 0.33, look = Look.of(listOf(s.a, s.b, s.c)), stage = stage.depth); val right = x == WhichMove.SLIDE; if (!right) sounds.pop(); k.go(1.0, 1100) { if (right) sounds.good() } }
    Place(t, if (said == null) "Here A's row and B's row 'never meet'. What move was this?" else if (said == WhichMove.SLIDE) "Yes: no still point, so it only 'slid'." else "It 'slid': there is no still point anywhere.", if (said == null) "" else "Every corner made the same trip.", pad = {
        if (said == null) { Card("A spin, with its pin off the board") { say(WhichMove.SPIN) }; Line { Card("A slide") { say(WhichMove.SLIDE) }; Card("Not one move") { say(WhichMove.NEITHER) } } } else Go(t, "Keep this", onTap = onNext) }, low = 113) { area -> val plot = remember(area) { Plot(Rect(Offset.Zero, area), FELT) }
        Backdrop { felt() }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A triangle and its twin, with two rows that never meet"; shows(Seen("NEVER", plot::at, s)) }) { val p = Plot(plot.rect, plot.bounds); rowOf(p, s.a, s.a2, CORAL); rowOf(p, s.b, s.b2, SKY)
            pair(p, s, if (said != null) Move.slide(s.move.step * k.v) else null); if (said != null) for (a in listOf(s.a, s.b, s.c)) if (k.v > 0.1) arrow(p, a, a + s.move.step * k.v, Color.White.copy(alpha = 0.9f), 2.5.dp)
            for ((q, c) in listOf(s.a to CORAL, s.a2 to CORAL, s.b to SKY, s.b2 to SKY)) dot(p, q, c, 7.dp); names(p, set, listOf(name("A", s.a, CORAL), name("A′", s.a2, CORAL), name("B", s.b, SKY), name("B′", s.b2, SKY)), Color(0xFF66763A)) } } }
