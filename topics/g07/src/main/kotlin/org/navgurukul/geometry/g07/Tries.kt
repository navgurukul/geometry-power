package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.foot
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/** One place where A could land, and what must be equal for it: two sides or two angles, the first of which has to cover the other. */
internal class Case(val ps: List<P>, val k: Int) { val l = Landing(ps, k); val n = ps.size; private val a = l.pull.first
    val name = if (l.partner(0) == 0) "A stays" else "A on ${letter(l.partner(0))}"
    /** Two sides that must be equal, by their corners; null when it is two angles. */
    val sides: Pair<Pair<Int, Int>, Pair<Int, Int>>? = (0 until n).firstOrNull { l.partner(it) == it }?.let { still -> val i = (still + 1) % n; val j = l.partner(i); if (i == j) null else (if (still == 0 && (ps[j] far ps[0]) < (ps[i] far ps[0])) j else if (still == 0) i else minOf(i, j)).let { x -> val y = l.partner(x); (still to x) to (still to y) } }
    /** The corner that lies still while the paper goes over. When 'A' has to stay, the shorter side swings, so that all of it is on the flap. */
    val keep = if (sides != null && sides.first.first == 0) sides.second.second else l.pull.second
    private val flap = Landing(ps, k, l.partner(keep) to keep)
    fun swings(i: Int) = flap.moves(i)
    val angles: Pair<Int, Int>? = if (sides != null) null else 0 to l.partner(0)
    fun long(s: Pair<Int, Int>) = ps[s.first] far ps[s.second]
    fun wide(i: Int): Double { val d = abs((ps[(i + 1) % n] - ps[i]).dir - (ps[(i + n - 1) % n] - ps[i]).dir) % 360; return if (d > 180) 360 - d else d }
    /** "60° and 120°" or "8 and 5". */
    val holds: Boolean = l.matches
    fun need() = sides?.let { (p, q) -> "${side(p)} = ${side(q)}" } ?: angles!!.let { (p, q) -> "∠${letter(p)} = ∠${letter(q)}" }
    fun fact() = sides?.let { (p, q) -> val a = tidy(long(p)); val b = tidy(long(q)); if (a == b) "$a = $b" else "$a ≠ $b" } ?: angles!!.let { (p, q) -> val a = "${wide(p).roundToInt()}°"; val b = "${wide(q).roundToInt()}°"; if (a == b) "$a = $b" else "$a ≠ $b" }
    companion object { fun side(s: Pair<Int, Int>) = listOf(letter(s.first), letter(s.second)).sorted().joinToString(""); fun tidy(v: Double) = ((v * 10).roundToInt() / 10.0).let { if (it == it.toInt().toDouble()) "${it.toInt()}" else "$it" } } }

/** Which landings live for these corners? [answer]: their names. */
class Search(val ps: List<P>) : Problem { internal val cases = cases(ps); override val family = COUNT_FOLDS; override val difficulty = 0.5; override val answer = write(cases.filter { it.holds }.map { it.k })
    /** A fold line for every side: then all four landings work. */
    override val bugAnswers = mapOf(SIDES to write(cases.map { it.k }))
    fun write(ks: Collection<Int>) = cases.filter { it.k in ks }.joinToString(", ") { it.name }.ifEmpty { "none" } }
internal fun cases(ps: List<P>) = (if (ps.size == 4) listOf(1, 3, 2, 0) else (1 until ps.size) + 0).map { Case(ps, it) }

private val SCALENE = listOf(P(0, 0), P(7, 0), P(2.0, 5.4772)); private val KITE = listOf(P(0, 4), P(-3, 0), P(0, -6.3246), P(3, 0))
/** 6.6 by 6 with corners of 86° and 94°: to the eye it is a square. And a true rhombus. */
internal val ALMOST = P.polar(6.0, 86.0).let { listOf(P.O, P(6.6, 0), P(6.6, 0) + it, it) }; internal val DIAMOND = P.polar(6.0, 72.0).let { listOf(P.O, P(6, 0), P(6, 0) + it, it) }

/** "Have we tried everything?": list every landing, and close each one with a reason. Whoever comes back starts alone, with a shape that fools the eye. */
@Composable internal fun EveryTry(stage: Stage) { var at by remember { mutableIntStateOf(0) }; val deep = stage.depth > 3; key(at) { when (if (deep && at < 2) at + 10 else at) {
    0 -> EllaTries(remember { stage.pose().pose(Shapes.famous, stage.rng) }) { at = 1 }
    1 -> GapTries(stage, remember { stage.pose().pose(SCALENE, stage.rng) }) { at = 2 }
    2 -> AloneTries(stage, remember { Search(stage.pose().pose(KITE, stage.rng)) }, "Now a kite, on your own: which landings 'work'?", "a kite", "One last shape") { at = 3 }
    10 -> AloneTries(stage, remember { Search(stage.pose().pose(ALMOST, stage.rng)) }, "It looks like a square, but which landings really 'work'?", "this shape", "Another shape") { at = 1 }
    11 -> AloneTries(stage, remember { Search(stage.pose().pose(DIAMOND, stage.rng)) }, "And this one: which landings 'work'?", "a rhombus", "One to think about") { at = 3 }
    else -> { val p = remember { if (deep) WhatFollows(listOf(WhatFollows.Clue.TURNS, WhatFollows.Clue.FOLDS).random(stage.rng), stage.rng.nextInt(3, 7)) else CountFolds(Shapes.tidy(listOf(Shapes.step, listOf(P(-5, -2.5), P(5, -2.5), P(5, 2.5), P(-5, 2.5)), Shapes.leaning(6.0, 65.0)).random(stage.rng))) }
        Question(stage, p, "Keep this") { stage.done(Keepsake("A matching 'fold' carries corners to corners. Close every landing, and you have proved there is none.", "A → A, B, C or D: 4 cases", if (deep) "It looked like a square: 86° ≠ 94° closes two cases, 6.6 ≠ 6 closes the other two." else "A leaning parallelogram: 60° ≠ 120° closes two cases, 8 ≠ 5 closes the other two.")) } } } } }

/** A shape with its lengths and angles; what one case compares stands out, and the paper can fold there. */
@Composable private fun Figure(ps: List<P>, case: Case?, fold: Boolean, modifier: Modifier = Modifier, measures: Boolean = true, roomy: Boolean = false, ask: Boolean = false, picked: Pair<Int, Int>? = null, onSide: ((Pair<Int, Int>) -> Unit)? = null) { val pens = rememberPens(); val set = rememberGeo(); val t = remember { Animatable(0f) }; val still = LocalStill.current; var box by remember { mutableStateOf(IntSize.Zero) }; val dp = LocalDensity.current.density; val n = ps.size; val m = ps.reduce(P::plus) / n.toDouble()
    LaunchedEffect(case, fold) { if (fold && case != null) { if (still) t.snapTo(1f) else { t.snapTo(0f); t.animateTo(1f, tween(760)) } } else t.snapTo(0f) }
    // Where it will be folded, there is room on the sheet for every flap.
    val all = remember(ps, roomy) { if (!roomy) ps else ps + cases(ps).flatMap { x -> val (a, b) = x.l.crease; ps.indices.filter { x.swings(it) }.map { flip(ps[it], a, b) } } }
    fun plot(s: Size) = Plot.fit(all, s, (if (roomy) 34 else 40) * dp)
     fun plot() = plot(Size(box.width.toFloat(), box.height.toFloat()))
    Box(modifier) { Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("figure").semantics { contentDescription = "A shape with corners ${ps.indices.joinToString(", ") { letter(it) }}" }.finger(onDown = { at -> val go = onSide; if (go != null) { val q = plot().back(at); val i = ps.indices.minBy { gapToPiece(q, ps[it], ps[(it + 1) % n]) }; if (gapToPiece(q, ps[i], ps[(i + 1) % n]) < plot().steps(32 * dp)) go(i to (i + 1) % n) }; onSide != null })) {
            bench(8.dp); val p = plot(size); val c = p.at(m); with(pens) { if (t.value > 0f && case != null) { val (a, b) = case.l.crease; folded(p, ps, a, b, ps[case.keep], t.value) } else { paper(p, ps, lift = 1f); case?.l?.crease?.let { (a, b) -> crease(p, ps, a, b, case.holds && fold) } } }
            fun piece(s: Pair<Int, Int>, tone: Color, w: Float, dash: Boolean = false) { drawLine(Color.White, p.at(ps[s.first]), p.at(ps[s.second]), (w + 3) * density, StrokeCap.Round); drawLine(tone, p.at(ps[s.first]), p.at(ps[s.second]), w * density, StrokeCap.Round, if (dash) PathEffect.dashPathEffect(floatArrayOf(9 * density, 7 * density)) else null) }
            if (case != null && t.value == 0f) { case.sides?.let { (a, b) -> piece(a, Cut.orangeDeep, 5f); if (!ask) piece(b, Cut.line, 5f, dash = true) }
                case.angles?.let { (a, b) -> for (i in listOf(a, b)) { val o = p.at(ps[i]); val u = (p.at(ps[(i + 1) % n]) - o).unit(); val v = (p.at(ps[(i + n - 1) % n]) - o).unit(); val s = kotlin.math.atan2(u.y, u.x) * 180 / PI.toFloat(); val e = kotlin.math.atan2(v.y, v.x) * 180 / PI.toFloat(); var d = (e - s) % 360; if (d > 180) d -= 360; if (d < -180) d += 360; val r = 26 * density; drawArc(Color.White, s, d, true, o - Offset(r, r), Size(2 * r, 2 * r), alpha = 0.3f); drawArc(if (i == a) Cut.orangeDeep else Cut.line, s, d, false, o - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(4 * density, cap = StrokeCap.Round, pathEffect = if (i == b) PathEffect.dashPathEffect(floatArrayOf(7 * density, 6 * density)) else null)) } } }
            picked?.let { piece(it, Cut.line, 5f, dash = true) }
            // While one side swings over: where it goes. A side that crosses the fold bends there, like the paper.
            if (t.value > 0f && case?.sides != null) { val (a, b) = case.l.crease; val s = case.sides.first; fun over(q: P): P { val f = foot(q, a, b); return f + (q - f) * cos(PI * t.value) }; val x = if (case.swings(s.second)) s else case.sides.second; val still = ps[x.first]; val moved = ps[x.second]; val bend = if (case.swings(x.first)) null else { val d = (b - a).unit; val u = d cross (still - a); val v = d cross (moved - a); if (abs(u - v) < 1e-9) still else still + (moved - still) * (u / (u - v)) }
                val from = p.at(bend ?: over(still)); for ((c, w) in listOf(Color.White to 8f, Cut.orangeDeep to 5f)) { if (bend != null) drawLine(c, p.at(still), from, w * density, StrokeCap.Round); drawLine(c, from, p.at(over(moved)), w * density, StrokeCap.Round) } }
            for (i in ps.indices) { val o = p.at(ps[i]); badge(set, letter(i), o + (o - c).unit() * (17 * density), r = 11.dp); if (measures) { val e = p.at(ps[(i + 1) % n]); val h = (o + e) / 2f; val u = (e - o).unit(); var v = Offset(-u.y, u.x); if ((h - c).let { it.x * v.x + it.y * v.y } < 0) v = -v; if (t.value == 0f && case?.angles == null) pill(set, Case.tidy(ps[i] far ps[(i + 1) % n]), h - v * (15 * density), big = 14f)
                if (t.value == 0f && case?.angles?.let { i == it.first || i == it.second } == true) pill(set, "${case.wide(i).roundToInt()}°", o + (c - o).unit() * (50 * density), big = 15f) } } }
        if (box != IntSize.Zero && onSide != null) { val p = plot(); for (i in ps.indices) QuietSpot("side ${Case.side(i to (i + 1) % n)}", p.at(mid(ps[i], ps[(i + 1) % n]))) { onSide(i to (i + 1) % n) } } } }

/** One line of the proof: where A goes, what must be equal, what is so, struck out or alive. */
@Composable private fun Row7(case: Case, state: Int, on: Boolean, enabled: Boolean = true, onTap: () -> Unit) { val set = rememberGeo()
    Press(onTap, Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = case.name + ": " + (if (state == 0) "open" else if (state == 1) "closed, ${case.need()} fails, ${case.fact()}" else "lives, ${case.fact()}") }, color = if (on) Color(0xFFF3E3EF) else Color.White, shape = RoundedCornerShape(12.dp), border = if (on) Cut.line else Ella.edge, borderWidth = if (on) 2.dp else 1.dp, enabled = enabled) {
        Canvas(Modifier.matchParentSize()) { val y = center.y; val b = FontWeight.SemiBold; geo(set, case.name, Offset(46 * density, y), sans(16.sp, Ella.ink, FontWeight.Bold))
            if (state != 0) { geo(set, case.need(), Offset(size.width * 0.44f, y), sans(16.sp, Ella.ink, b)); geo(set, case.fact(), Offset(size.width * 0.73f, y), sans(16.sp, if (state == 1) Cut.orangeDeep else Cut.line, FontWeight.Bold)); val o = Offset(size.width - 22 * density, y); if (state == 1) crossMark(o, 9 * density, Cut.orangeDeep) else tickMark(o, 9 * density, Cut.line) }
            else drawLine(Ella.muted, Offset(size.width * 0.36f, y), Offset(size.width - 20 * density, y), 1.8f * density, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3 * density, 6 * density)))
            if (state == 1) drawLine(Cut.orangeDeep.copy(alpha = 0.8f), Offset(14 * density, y + 1), Offset(78 * density, y - 2 * density), 2 * density, StrokeCap.Round) } } }

/** The same line before it is settled: the learner says whether this landing works. */
@Composable private fun Choose7(case: Case, said: Boolean?, on: Boolean, onSay: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().height(48.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    T(case.name, sans(16.sp, if (on) Cut.line else Ella.ink, FontWeight.Bold), Modifier.width(76.dp))
    for (yes in listOf(false, true)) { val mine = said == yes; val tone = if (yes) Cut.line else Cut.orangeDeep
        Press({ onSay(yes) }, Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "${case.name} ${if (yes) "works" else "fails"}" + (if (mine) ", chosen" else "") }, color = if (mine) (if (yes) Color(0xFFF3E3EF) else Color(0xFFFFEBDC)) else Color.White, shape = RoundedCornerShape(12.dp), border = if (mine) tone else Ella.edge, borderWidth = if (mine) 2.dp else 1.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size(16.dp)) { if (yes) tickMark(center, 8 * density, if (mine) tone else Ella.muted) else crossMark(center, 8 * density, if (mine) tone else Ella.muted) }; T(if (yes) "works" else "fails", sans(16.sp, Ella.ink, FontWeight.SemiBold)) } } } }

/** Ella settles the parallelogram; the learner opens each case in any order. */
@Composable private fun EllaTries(ps: List<P>, after: () -> Unit) { val cs = remember { cases(ps) }; val seen = remember { mutableStateListOf<Int>() }; var now by remember { mutableStateOf<Case?>(null) }; val sound = LocalSounds.current; val all = seen.size == cs.size
    val c = now; val say = if (c == null) "Here is every place where 'A' can land: does one of them match?" else if (c.sides != null) "${c.name}: '${Case.side(c.sides.first)}' must cover '${Case.side(c.sides.second)}', but they are not equal." else "${c.name}: angle 'A' must cover angle '${letter(c.angles!!.second)}', but they are not equal."
    BenchRoom(say, if (c == null) "Tap a line, and Ella gives a reason." else if (all) "Four places, four reasons: there is none." else "", pad = { if (all) MainButton("Now a triangle", after) else QuietButton("Next line", { cs.first { it.k !in seen }.let { now = it; seen += it.k; sound.pop() } }) }) {
        Figure(ps, c, false, Modifier.fillMaxWidth().tall(226)); Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { for (x in cs) Row7(x, if (x.k in seen) 1 else 0, x === c) { now = x; if (x.k !in seen) { seen += x.k; sound.pop() } } } } }

/** A triangle with three unequal sides: for each case the learner finds the side that has to be covered. */
@Composable private fun GapTries(stage: Stage, ps: List<P>, after: () -> Unit) { val cs = remember { cases(ps) }; var i by remember { mutableIntStateOf(0) }; var picked by remember { mutableStateOf<Pair<Int, Int>?>(null) }; val sound = LocalSounds.current; val c = cs[minOf(i, cs.size - 1)]; val (from, onto) = c.sides!!; val same = picked?.let { Case.side(it) == Case.side(onto) } == true; val all = i >= cs.size
    val still = letter(from.first)
    val say = when { all -> "Three places, three reasons. This triangle has no 'fold line'."; picked == null -> if (c.name == "A stays") "Now A stays and ${letter(from.second)} lands on ${letter(onto.second)}: which side must '${Case.side(from)}' cover?" else "${c.name}, and $still stays: which side must '${Case.side(from)}' cover?"; same -> "Yes, '${Case.side(onto)}'. But ${c.fact()}, so that is closed."; else -> "$still stays and ${letter(from.second)} goes to ${letter(onto.second)}, so it swings onto '${Case.side(onto)}'." }
    BenchRoom(say, if (all) "" else if (picked == null) "Tap that side." else "", pad = { if (all) MainButton("One on your own", after) else if (picked != null) MainButton("Next place", { i++; picked = null }) }) {
        Figure(ps, if (all) null else c, picked != null, Modifier.fillMaxWidth().tall(250), roomy = true, ask = true, onSide = if (picked == null && !all) { s -> if (Case.side(s) != Case.side(from)) { picked = s; if (Case.side(s) == Case.side(onto)) sound.good() else sound.pop() } } else null)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { cs.forEachIndexed { j, x -> Row7(x, if (j < i || j == i && picked != null) 1 else 0, j == i, enabled = false) {} } } } }

/** Nobody helps here: close the landings that fail, keep the ones that live. Afterwards the paper folds at the one that was judged wrong, or at one that lives. */
@Composable private fun AloneTries(stage: Stage, p: Search, first: String, what: String, button: String, after: () -> Unit) { val cs = p.cases; val said = remember { mutableStateMapOf<Int, Boolean>() }; var done by remember { mutableStateOf(false) }; var now by remember { mutableStateOf<Case?>(null) }; val sound = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }
    val given = p.write(said.filterValues { it }.keys); val ok = given == p.answer; val lives = cs.filter { it.holds }; val bad = cs.firstOrNull { said[it.k] != it.holds }
    val say = when { !done -> first; bad != null && bad.holds -> "Look again at '${bad.name}': there ${bad.fact()}, so it works."; bad != null -> "'${bad.name}' fails, because ${bad.fact()}."; lives.isEmpty() -> "Not one works, so $what has no 'fold line'."; lives.size == 1 -> "Only '${lives[0].name}' works, so $what has one 'fold line'."; else -> "'${lives[0].name}' and '${lives[1].name}' work, so $what has two 'fold lines'." }
    BenchRoom(say, if (!done) "Tap 'fails' or 'works' for each one." else "Tap a line to fold it there.", pad = { if (done) MainButton(button, after) else MainButton("That is settled", { done = true; if (ok) sound.good(); stage.answered(p, given, guess = 1.0 / 16, look = Look.of(p.ps), stage = 4); now = bad ?: lives.firstOrNull() ?: cs[0] }, enabled = said.size == cs.size) }) {
        Figure(p.ps, now, done, Modifier.fillMaxWidth().tall(240), roomy = true); Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { for (x in cs) if (done) Row7(x, if (x.holds) 2 else 1, x === now) { now = x } else Choose7(x, said[x.k], x === now) { now = x; said[x.k] = it; sound.pop() } } } }
