package org.navgurukul.geometry.g09

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraintsScope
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
import androidx.compose.ui.graphics.StrokeCap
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
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// One question at a time, each family in its own scene. After an answer the sticks themselves show what that answer would mean.

/** A figure sat the way this learner's eye needs. Very small ones stay big enough to carry numbers. */
internal fun Stage.sit(ps: List<P>, room: Double = 300.0): List<P> { val l = pose(); return l.copy(small = l.small.coerceAtMost(0.25), thin = 0.0).pose(ps, rng, room = if (l.small > 0.15) room else 0.0) }

@Composable
internal fun AskView(stage: Stage, q: Q, button: String = "Go on", quiet: Boolean = false, onDone: () -> Unit) { val two = q is Third && q.ask == Third.Ask.ENDS || q is Doors; var typed by remember { mutableStateOf(if (two) listOf("", "") else listOf("")) }; var at by remember { mutableIntStateOf(0) }; var picked by remember { mutableStateOf(emptyList<Int>()) }; var trial by remember { mutableStateOf<List<Int>?>(null) }
    var given by remember { mutableStateOf<String?>(null) }; var hints by remember { mutableIntStateOf(0) }; val nudges = remember { Make.hints(q, stage.depth) }; val sounds = LocalSounds.current; val fig = remember { figure(stage, q) }; LaunchedEffect(Unit) { stage.asked() }
    fun answer(text: String, right: Boolean = text == q.answer, guess: Double = 0.0) { if (given != null) return; given = text; if (right) sounds.good() else sounds.thud(); stage.answered(q, text, right, hints = hints, guess = guess, look = fig?.let { Look.of(it, room = if (q is Widest) 0.0 else 300.0) }, stage = q.stage, turned = 0.0) }
    val said = given; val card = q is Third && q.words || q is Mend && q.words || q is Rod && q.words || q is Widest && q.words
    val say = if (said != null) told(q, said) else if (trial != null) (if (q is Claim) show(q.kind) else "") else if (card) "Only 'words' this time:" else ask(q)
    Place(say, Hue.kitchen, more = if (said == null && hints > 0) nudges[hints - 1] else "", lines = 3, high = if (q is Widest) pad(rows = 1) else 0, pad = {
        val nudge = @Composable { if (!quiet && hints < nudges.size) Tab(if (hints == 0) "Nudge" else "More", says = "Give me a nudge") { hints++ } }
        val t = trial
        when { said != null -> { Sum(sum(q, said)); Go(button, onClick = onDone) }
            q is Close -> Bar { Tab("They close", wide = 104.dp) { answer("yes", guess = 0.5) }; Tab("They don't", wide = 104.dp) { answer("no", guess = 0.5) }; nudge() }
            q is Third && q.ask == Third.Ask.TAP -> { Bar { for (x in q.list) Tab("$x", on = x in picked, wide = 54.dp, says = "A stick of $x" + if (x in picked) ", chosen" else "") { picked = if (x in picked) picked - x else picked + x; sounds.note(300.0 + 12 * x, 60, 0.1f) } }; Bar { nudge(); if (picked.isEmpty()) Tab("None fit") { answer(Third.text(picked)) } else Go("These fit") { answer(Third.text(picked)) } } }
            q is Widest -> { if (q.words) Bar { for (i in 0..2) Tab(q.called(i), on = i in picked, wide = 74.dp, enabled = i !in picked) { pickOne(q, i, picked, { picked = it }, ::answer) } }; Bar { if (q.order && picked.isNotEmpty()) Tab("Start again") { picked = emptyList() }; nudge() } }
            q is Claim && t != null -> { for (i in 0..2) Bar { Step("−", "Stick ${i + 1} one shorter", t[i] > 1) { trial = t.toMutableList().also { it[i]-- } }; Sum("${t[i]}"); Step("+", "Stick ${i + 1} one longer", t[i] < 20) { trial = t.toMutableList().also { it[i]++ } } }; Go("These fail", t != q.start) { answer("sometimes ${t.joinToString(" ")}", q.breaks(t), 0.1) } }
            q is Claim -> { Bar { for (c in listOf("Always", "Sometimes", "Never")) Tab(c) { if (q.show && c == "Sometimes") trial = q.start else answer(c.lowercase(), guess = 1 / 3.0) } }; nudge() }
            else -> Numbers(typed, at, { at = it }, { v -> typed = typed.toMutableList().also { it[at] = v } }, if (two) listOf("Shortest", "Longest") else emptyList(), extra = nudge) { ns -> /* The shorter first, whichever box it was written in. */ answer(ns.sorted().joinToString(" ")) } } }) {
        val k by rememberRun(said, stage.still, 2600, said != null); val set = rememberGeo(); val d = LocalDensity.current.density
        if (card && said == null) Say(ask(q), Modifier.align(Alignment.Center).padding(horizontal = 26.dp).widthIn(max = 420.dp).background(Color(0xFFFFFDF6), RoundedCornerShape(10.dp)).padding(20.dp), sans(20.sp, Hue.ink, FontWeight.Medium, TextAlign.Start), Hue.tomatoDeep)
        else if (q is Widest) WidestScene(q, fig ?: remember { q.ps.map { spin(it, P.O, q.v[0] * 37 % 50 - 25.0) } }, picked, said, k) { i -> if (said == null) pickOne(q, i, picked, { picked = it }, ::answer) }
        else { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val lies = remember(w, h) { if (q is Close) { val kk = scale(q.t, w, h, d); scattered(Rect(0f, 0f, w, h), q.t.map { it * kk }, d, kotlin.random.Random(q.t.hashCode())) } else emptyList() }
            Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (said == null) picture(q, trial) else "" }) { scene(q, fig, said, k, density, set, lies, trial) } } } }

private fun pickOne(q: Widest, i: Int, picked: List<Int>, set: (List<Int>) -> Unit, answer: (String, Boolean, Double) -> Unit) { if (i in picked) return; val now = picked + i; set(now); if (!q.order) { val t = q.called(i); answer(t, t == q.answer, 1 / 3.0) } else if (now.size >= 2) { val all = now + (0..2).filter { it !in now }; set(all); val t = all.joinToString(" ") { q.called(it) }; answer(t, t == q.answer, 1 / 6.0) } }

/** The figure a question is about, sat for this learner's eye; null when there is none to look at. */
private fun figure(stage: Stage, q: Q): List<P>? = when (q) { is Widest -> if (q.words) null else stage.sit(q.ps); is Third -> if (q.words) null else stage.sit(triangle(q.a.toDouble(), q.b.toDouble(), hinge(q)), 0.0); is Doors -> if (!q.figure) null else stage.sit(doors(q, (q.lo + q.hi) / 2.0), 0.0); else -> null }
/** How far the two known sticks stand open while the third is asked for: never one of the choices, so it gives nothing away. */
private fun hinge(q: Third) = (q.lo + q.hi) / 2.0 + 0.4
/** Corners P, Q, R, S with x = PR: a and b meet at Q, c and d at S. */
internal fun doors(q: Doors, x: Double): List<P> { val t = triangle(q.b.toDouble(), q.a.toDouble(), x); val s = triangle(q.d.toDouble(), q.c.toDouble(), x)[2]; return listOf(t[0], P(s.x, -s.y), t[1], t[2]) }

private fun thing(l: Life?) = when (l) { Life.BUILD -> "strips of wood" to "cm"; Life.FARM -> "canes" to "hand-spans"; Life.SCIENCE -> "glass rods" to "cm"; else -> "sticks" to "" }
private fun Int.of(u: String) = if (u.isEmpty()) "$this" else "$this $u"

/** The question, in at most two short sentences. */
internal fun ask(q: Q): String = when (q) {
    is Close -> { val (n, u) = thing(q.life); if (q.life == null) "Will these three sticks 'close' into a triangle?" else if (q.life == Life.FARM) "Canes of ${q.t[0]}, ${q.t[1]} and ${q.t[2]} $u. Will they 'close' into a pen?" else "The $n are ${q.t[0]}, ${q.t[1]} and ${q.t[2]} $u. Will they 'close' into a frame?" }
    is Third -> { val (n, u) = thing(q.life); val ends = q.ask == Third.Ask.ENDS; if (q.words) (if (q.life == Life.TRAVEL) "Two villages lie ${q.a} km and ${q.b} km from yours, not all in one line. " + (if (ends) "What are the 'shortest' and 'longest' distances between them, in whole km?" else "How many 'whole' numbers of km could lie between them?") else "Two $n are ${q.a}${if (u.isEmpty()) "" else " $u"} and ${q.b.of(u)} long, and a third closes the triangle. " + if (ends) "What are its 'shortest' and 'longest' whole lengths?" else "How many 'whole' lengths can it have?")
        else when (q.ask) { Third.Ask.TAP -> "Tap 'every' third stick that would close a triangle with ${q.a} and ${q.b}."; Third.Ask.ENDS -> "What are the 'shortest' and 'longest' whole lengths of the third side?"; Third.Ask.COUNT -> "How many 'whole' lengths could the third side have?" } }
    is Widest -> if (q.words) { if (q.fromCorners) "Triangle ${q.n} has corners ${q.n[0]}\u00A0${q.v[0]}°, ${q.n[1]}\u00A0${q.v[1]}° and ${q.n[2]}\u00A0${q.v[2]}°. " + (if (q.order) "Tap its sides from 'longest' to shortest." else "Which side is 'longest'?") else "In triangle ${q.n}, ${(0..2).joinToString(", ") { "${Widest.side(q.n, it)}\u00A0=\u00A0${q.v[it]}" }}. " + if (q.order) "Tap its corners from 'widest' to narrowest." else "Which corner is 'widest'?" }
        else if (q.fromCorners) (if (q.order) "Tap the sides from 'longest' to shortest." else "Tap the 'longest' side.") else if (q.order) "Tap the corners from 'widest' to narrowest." else "Tap the 'widest' corner."
    is Mend -> { val (n, u) = thing(q.life); if (q.words) "The $n are ${q.a}, ${q.b} and ${q.c.of(u)}, and they do not close. If only the ${q.a} is changed, what is the 'shortest' whole length that works?" else "What is the 'shortest' whole stick that works in place of the ${q.a}?" }
    is Rod -> if (q.words) "A rod of ${q.l} cm is bent twice and closes into a triangle. How long can its 'longest' piece be, in whole cm?" else "Bent twice, this rod 'closes'. How long can a piece be, in whole cm?"
    is Doors -> "x is in 'both' triangles. Find its shortest and longest 'whole' length."
    is Claim -> when (q.kind) { Claim.Kind.LONGER -> "Three sticks close. Make each one 1 'longer': do they still close?"; Claim.Kind.SHORTER -> "Three sticks close. Make each one 1 'shorter': do they still close?"; Claim.Kind.DOUBLED -> "Three sticks close. Make each 'twice' as long: do they still close?"; Claim.Kind.SQUARED -> "Three sticks close. 'Square' each length: do they still close?"
        Claim.Kind.TWO_EQUAL -> "Three sticks, and 'two' of them are equal. Do they close?"; Claim.Kind.SUM_IS_LONGEST -> "The longest is 'as long as' the other two together. Do they close?" }
    else -> "" }

/** What the picture shows, for someone who cannot see it. */
private fun picture(q: Q, trial: List<Int>?): String = when (q) { is Close -> "Three loose sticks: ${q.t.joinToString(", ")}."; is Third -> "Two sticks, ${q.a} and ${q.b}, joined at one end. The third side is missing."; is Mend -> "Sticks of ${q.a} and ${q.b} pinned to the ends of a ${q.c}. Their tips do not meet."; is Rod -> "A straight rod, ${q.l} cm long."
    is Doors -> "Two triangles share the side x. One has sides ${q.a} and ${q.b}, the other ${q.c} and ${q.d}."; is Claim -> trial?.let { "Sticks of ${it.joinToString(", ")}" + if (q.kind.to(it) != it) ", which become ${q.kind.to(it).joinToString(", ")}." else "." } ?: "Three sticks and what is done to them."; else -> "" }

/** What someone's answer would mean for the sticks. Two sentences at most. */
internal fun told(q: Q, given: String): String { val right = given == q.answer; val yes = if (right) "Yes. " else ""; val ns = given.split(" ").mapNotNull { it.toIntOrNull() }; return when (q) {
    is Close -> { val (s, m, l) = q.t.sorted(); yes + if (q.over > 0) "$s and $m together beat $l by '${q.over}', so the tips rise and meet." else if (q.over == 0) "$s and $m just reach along the $l: 'flat', with no inside." else "$s and $m together are '${-q.over}' short of $l, so the tips never meet." }
    is Third -> when { right && q.ask == Third.Ask.COUNT -> "Yes. Every whole length 'between' ${q.lo} and ${q.hi}, but not ${q.lo} or ${q.hi}."; right -> "Yes. It must be longer than '${q.lo}' and shorter than '${q.hi}'."
        q.ask == Third.Ask.COUNT -> "From ${q.lo + 1} to ${q.hi - 1} there are '${q.answer}' whole lengths: the ends don't count."
        q.ask == Third.Ask.ENDS -> if (ns[0] < q.lo) short(q, ns[0]) else if (ns[1] > q.hi) long(q, ns[1]) else if (ns[0] == q.lo || ns[1] == q.hi) level(q, if (ns[0] == q.lo) q.lo else q.hi) else "It can go further than that: anything 'between' ${q.lo} and ${q.hi}."
        ns.any { it < q.lo } -> short(q, ns.first { it < q.lo }); ns.any { it > q.hi } -> long(q, ns.first { it > q.hi }); ns.any { it == q.lo || it == q.hi } -> level(q, ns.first { it == q.lo || it == q.hi })
        else -> "${q.list.first { closes(q.a, q.b, it) && it !in ns }} fits too. Anything 'between' ${q.lo} and ${q.hi} does." }
    is Widest -> { val i = (0..2).first { q.called(it) == given.split(" ")[0] }; val big = q.called(q.best); if (right) (if (q.order) (if (q.fromCorners) "Yes. A wider corner always faces a longer side." else "Yes. A longer side always has a wider corner 'opposite' it.") else if (q.fromCorners) "Yes. $big is 'opposite' the widest corner, ${q.v[q.best]}°." else "Yes. $big is 'opposite' the longest side, ${q.v[q.best]}.")
        else if (i == q.best) "$big is right. The other two follow the 'same' rule." else if (q.fromCorners) "$big is longest: it is 'opposite' the widest corner. ${q.called(i)} faces only ${q.v[i]}°." else "$big is widest: it is 'opposite' the longest side. ${q.called(i)} faces only the ${q.v[i]}." }
    is Mend -> { val n = ns[0]; if (right) "Yes. $n and ${q.b} beat ${q.c} by just 'one', and that is enough." else if (n + q.b == q.c) "$n and ${q.b} only reach along the ${q.c}: 'flat'. One more would lift them." else if (n + q.b < q.c) "$n and ${q.b} are still '${q.c - n - q.b}' short of ${q.c}." else if (!closes(n, q.b, q.c)) "$n is so long that ${q.b} and ${q.c} cannot close it." else "$n closes, but shorter ones do too. The shortest is '${q.answer}'." }
    is Rod -> { val n = ns[0]; val rest = q.l - n; if (right) "Yes. The other two get $rest together, just '${rest - n}' more than $n." else if (n >= q.l) "The rod is only ${q.l} cm, and the other two pieces need some of it." else if (n == rest) "Then the other two also have $n together. They fall 'flat' on it." else if (n > rest) "The other two have only '$rest' together, so they can't reach across $n." else "$n works, but the longest can be '${q.answer}'. It must stay just under half." }
    is Doors -> if (right) "Yes. It must lie between ${abs(q.a - q.b)} and ${q.a + q.b}, and 'also' between ${abs(q.c - q.d)} and ${q.c + q.d}." else if (ns[0] == q.lo || ns[1] == q.hi) "At ${if (ns[0] == q.lo) q.lo else q.hi} one of the triangles lies 'flat'. x must stay between ${q.lo} and ${q.hi}." else "x must lie between ${abs(q.a - q.b)} and ${q.a + q.b}, and 'also' between ${abs(q.c - q.d)} and ${q.c + q.d}."
    is Claim -> { val fail = ns.takeIf { it.size == 3 }; if (fail != null) (if (q.breaks(fail)) "Yes. ${fail.joinToString(", ")} ${if (q.kind.to(fail) == fail) "" else "close, but ${q.kind.to(fail).joinToString(", ")} "}'fail'. One failure is enough." else if (!q.speaksOf(fail)) (if (q.kind == Claim.Kind.TWO_EQUAL) "No two of those are equal." else if (closes(fail)) "A stick of 1 can't get 1 shorter." else "Those did not close before the change.") + " Here are three that 'do' fail." else "Those still close. The three below 'fail'.") else yes + claimTold(q.kind) }
    else -> "" } }
private fun short(q: Third, x: Int) = "Folded shut, their tips are still '${q.lo}' apart. So $x is too short."
private fun long(q: Third, x: Int) = "Pulled straight, they reach only '${q.hi}'. So $x is too long."
private fun level(q: Third, x: Int) = "At exactly $x the three lie 'flat'. It must stay between ${q.lo} and ${q.hi}."
private fun show(k: Claim.Kind) = when (k) { Claim.Kind.TWO_EQUAL -> "'Show' three sticks that fail, with two of them equal."; Claim.Kind.SQUARED -> "'Show' three that close, but fail when they are squared."; else -> "'Show' three that close, but fail when each is 1 shorter." }
private fun claimTold(k: Claim.Kind) = when (k) { Claim.Kind.LONGER -> "The short two gain 2, the longest only 1. So 'more' is to spare."; Claim.Kind.SHORTER -> "The short two lose 2, the longest 1. So the 'spare' can run out."; Claim.Kind.DOUBLED -> "The same shape, twice as big: what is to spare is 'doubled' too."; Claim.Kind.SQUARED -> "The longest grows 'most'. The other two may not keep up."
    Claim.Kind.TWO_EQUAL -> "They close over a short one, but not over a 'very' long one."; Claim.Kind.SUM_IS_LONGEST -> "They only just reach along it, so they lie 'flat' every time." }

/** The symbols that go with what is shown. */
private fun sum(q: Q, given: String): String { val ns = given.split(" ").mapNotNull { it.toIntOrNull() }; return when (q) { is Close -> check(q.t); is Third -> "${q.lo} < x < ${q.hi}"; is Widest -> if (q.fromCorners) "widest ${q.v[q.best]}° ↔ ${q.called(q.best)}" else "longest ${q.v[q.best]} ↔ ${q.called(q.best)}"
    is Mend -> check(listOf(ns[0], q.b, q.c)); is Rod -> if (ns[0] in 1 until q.l) check(split(q.l, ns[0].let { if (closes(split(q.l, it)) && "$it" != q.answer) q.answer.toInt() else it })) else "${q.l} cm in all"; is Doors -> "${q.lo} < x < ${q.hi}"; is Claim -> ns.takeIf { it.size == 3 && q.breaks(it) }?.let { check(q.kind.to(it)) } ?: if (q.kind.no.isNotEmpty()) check(q.kind.to(q.kind.no)) else check(q.kind.to(q.kind.yes)); else -> "" } }
/** A rod of [l] with one piece [n] and the rest shared as evenly as can be. */
internal fun split(l: Int, n: Int): List<Int> { val r = l - n; return listOf(n, r - r / 2, max(r / 2, 0)) }

private fun scale(t: List<Int>, w: Float, h: Float, u: Float) = Seat(t.map { it.toDouble() }, Rect(0f, 0f, w, h), u, 5.0, 40f).k

private fun DrawScope.scene(q: Q, fig: List<P>?, said: String?, k: Float, u: Float, set: GeoSetter, lies: List<Lie>, trial: List<Int>?) { val whole = Rect(Offset.Zero, size); val ns = said?.split(" ")?.mapNotNull { it.toIntOrNull() } ?: emptyList()
    when (q) {
        is Close -> { val s = Seat(q.t.map { it.toDouble() }, whole, u, 5.0, 40f); val long = q.t.map { it * s.k }; if (said == null || lies.size < 3) loose(set, lies, long, q.t.map { "$it" }, u) else if (k < 0.22f) { val g = part(k, 0f, 0.2f); val to = s.lies(); for (i in listOf(s.who[0], s.who[1], s.who[2])) { val l = lies[i].to(to[i], g); stick(l.a(long[i]), l.b(long[i]), Woods.three[i], mix(14f, if (i == s.who[0]) 19f else 12f, g) * u, u) } } else laying(set, s, (k - 0.22f) / 0.78f, u) }
        is Third -> if (said == null) { val p = plotIn(fig!!, whole, 46 * u, 26 * u); val (a, b, c) = fig.map(p::at); drawLine(Hue.tomatoDeep, a, b, 3 * u, StrokeCap.Round, dots(8 * u, 8 * u)); val m = (a + b + c) / 3f; stick(c, b, Woods.teal, 15 * u, u); stick(c, a, Woods.brass, 15 * u, u); pin(c, u); length(set, "${q.a}", c, b, u, (c + b) / 2f - m); length(set, "${q.b}", c, a, u, (c + a) / 2f - m); stamp(set, "?", (a + b) / 2f + unit((a + b) / 2f - m) * (18 * u), u, Color.White, Hue.tomatoDeep, 20f) }
            else ends(set, whole, listOf(q.a to q.b), if (q.ask == Third.Ask.TAP) q.list else emptyList(), ns.takeIf { q.ask != Third.Ask.COUNT } ?: emptyList(), k, u)
        is Mend -> { val t = listOf(if (said == null) q.a else ns[0], q.b, q.c); val far = ns.isNotEmpty() && ns[0] > q.b + q.c; val s = Seat((if (far) listOf(q.answer.toInt(), q.b, q.c) else t).map { it.toDouble() }, whole, u, -6.0, 40f); if (said == null) { pinned(set, s, 0.0, 0.0, u); val a = s.left(0.0); val b = s.right(0.0); if (!s.lay.flat) drawLine(Hue.tomatoDeep, a, b, 3 * u, StrokeCap.Round, dots(5 * u, 7 * u)); val i = s.who.indexOf(0); if (i > 0) { val m = if (i == 1) (s.o + a) / 2f else (s.end + b) / 2f; stamp(set, "${q.a} → ?", m + ray(84.0) * (25 * u), u, Color.White, Hue.tomatoDeep) } } else laying(set, s, k, u) }
        is Rod -> { val s = Rect(20 * u, whole.center.y - 9 * u, whole.right - 20 * u, whole.center.y + 9 * u); val n = ns.getOrNull(0); if (n == null || n >= q.l) rod(s.left, s.right, s.center.y, u).also { bracket(Offset(s.left, s.center.y), Offset(s.right, s.center.y), Offset(0f, 26 * u), u, Hue.pale); stamp(set, "${q.l} cm", Offset(s.center.x, s.center.y + 46 * u), u) }
            else { val show = split(q.l, if (closes(split(q.l, n)) && "$n" != q.answer) q.answer.toInt() else n); if (show.min() < 1) { rod(s.left, s.right, s.center.y, u); return }; laying(set, Seat(show.map { it.toDouble() }, whole, u, 4.0, 26f), k, u, woods = List(3) { STEEL }) } }
        is Doors -> if (said == null) { val ps = fig ?: listOf(P.O); if (fig != null) { val p = plotIn(ps, whole, 40 * u, 26 * u); val o = ps.map(p::at); drawPath(pathOf(listOf(o[0], o[2], o[3])), Hue.brass.copy(alpha = 0.20f)); drawPath(pathOf(listOf(o[0], o[1], o[2])), Hue.teal.copy(alpha = 0.16f)); val m = (o[0] + o[1] + o[2] + o[3]) / 4f
            drawLine(Hue.tomatoDeep, o[0], o[2], 3.4f * u, StrokeCap.Round, dots(9 * u, 8 * u)); for ((i, j, n) in listOf(Triple(2, 3, q.b), Triple(3, 0, q.a), Triple(0, 1, q.c), Triple(1, 2, q.d))) { stick(o[i], o[j], if (i in 2..3) Woods.brass else Woods.teal, 13 * u, u); length(set, "$n", o[i], o[j], u, (o[i] + o[j]) / 2f - m) }; for (x in o) pin(x, u); stamp(set, "x", (o[0] + o[2]) / 2f, u, Color.White, Hue.tomatoDeep, 19f) }
            else { stamp(set, "x is in both", Offset(whole.center.x, whole.center.y - 40 * u), u, Color.White, Hue.tomatoDeep); stamp(set, "${q.a}, ${q.b}, x", Offset(whole.center.x - 70 * u, whole.center.y + 14 * u), u, size = 19f); stamp(set, "${q.c}, ${q.d}, x", Offset(whole.center.x + 70 * u, whole.center.y + 14 * u), u, size = 19f) } } else ends(set, whole, listOf(q.a to q.b, q.c to q.d), emptyList(), ns, k, u)
        is Claim -> claim(set, q, said, ns, trial, k, u)
        else -> {} } }

internal val STEEL = Wood(Color(0xFFC3CDD2), Color(0xFF55636B), Color.White)
/** A straight steel rod. */
internal fun DrawScope.rod(x0: Float, x1: Float, y: Float, u: Float, thick: Float = 13f) = stick(Offset(x0, y), Offset(x1, y), STEEL, thick * u, u, holes = false)

/** Why the third side has two ends: the pair pulled straight and folded shut, over one strip. Two pairs: both strips' share. */
internal fun DrawScope.ends(set: GeoSetter, r: Rect, pairs: List<Pair<Int, Int>>, list: List<Int>, said: List<Int>, k: Float, u: Float) { val top = max(pairs.maxOf { it.first + it.second }, said.maxOrNull() ?: 0).coerceAtMost(pairs.maxOf { it.first + it.second } + 8) + 2; val sr = Rect(12 * u, 0f, r.width - 12 * u, 34 * u); val one = pairs.size == 1; val f = (r.height / ((if (one) 250 else 262) * u)).coerceIn(1f, 1.45f); val high = (if (one) 200 else 214) * u * f; val y0 = r.top + max(4 * u, (r.height - high) / 2); val every = if (top > 45) 10 else if (top > 22) 5 else if (top > 15) 2 else 1
    fun bars(a: Int, b: Int, y: Float, folded: Boolean, s: Strip, g: Float, thin: Boolean) { val l = max(a, b); val m = min(a, b); val (wl, wm) = if (a >= b) Woods.teal to Woods.brass else Woods.brass to Woods.teal; val p = Offset(s.x(0.0), y); val q = Offset(s.x(l.toDouble()), y); val turn = if (folded) 180.0 * g else 0.0; val e = q + ray(turn) * (m * s.step); val t = (if (thin) 0.8f else 1f) * min(f, 1.25f); stick(p, q, wl, 16 * t * u, u); stick(q, e, wm, 10 * t * u, u); pin(q, u, 5f); if (!thin) { stamp(set, "$l", if (folded) Offset((p.x + max(e.x, p.x + 18 * u)) / 2, y).let { if (l - m < 4) Offset(q.x + 22 * u, y) else it } else (p + q) / 2f, u, size = 14f); stamp(set, "$m", (q + e) / 2f, u, size = 14f) } }
    if (one) { val (a, b) = pairs[0]; val s = Strip(sr.translate(Offset(0f, y0 + 124 * u * f)), top, u); val lo = abs(a - b); val hi = a + b; bars(a, b, y0 + 30 * u * f, false, s, 1f, false); bars(a, b, y0 + 82 * u * f, true, s, part(k, 0f, 0.4f), false); val g = part(k, 0.4f, 0.6f)
        if (g > 0) for ((v, y) in listOf(hi to y0 + 30 * u * f, lo to y0 + 82 * u * f)) drawLine(Hue.tomatoDeep, Offset(s.x(v.toDouble()), y + 10 * u), Offset(s.x(v.toDouble()), mix(y + 10 * u, s.r.top, g)), 2 * u, pathEffect = dots(4 * u, 4 * u)); strip(s, set, u, every); if (g > 0) band(s, lo.toDouble(), lo + (hi - lo) * g.toDouble(), u, open = g >= 1f)
        if (k > 0.6f) for (v in (list + said).toSet()) { val x = s.x(v.toDouble()); val y = s.r.bottom + 15 * u; val chosen = v in said; val good = closes(a, b, v); if (chosen && good) drawCircle(Hue.teal, 7 * u, Offset(x, y)) else if (chosen) { for (z in -1..1 step 2) drawLine(Hue.tomatoDeep, Offset(x - 6 * u, y - 6f * z * u), Offset(x + 6 * u, y + 6f * z * u), 3.4f * u, StrokeCap.Round) } else if (good) drawCircle(Hue.teal, 6 * u, Offset(x, y), style = Stroke(2.4f * u, pathEffect = dots(3 * u, 3 * u))) } }
    else for ((i, p) in pairs.withIndex()) { val s = Strip(sr.translate(Offset(0f, y0 + (34 + i * 100) * u * f)), top, u); val lo = abs(p.first - p.second); val hi = p.first + p.second; bars(p.first, p.second, y0 + (14 + i * 100) * u * f, false, s, 1f, true); strip(s, set, u, every); val g = part(k, 0.15f + 0.2f * i, 0.35f + 0.2f * i); if (g > 0) band(s, lo.toDouble(), lo + (hi - lo) * g.toDouble(), u, if (i == 0) Hue.brassDeep else Hue.teal, open = g >= 1f)
        if (i == 1 && k > 0.6f) { val a = pairs.maxOf { abs(it.first - it.second) }; val b = pairs.minOf { it.first + it.second }; val f = part(k, 0.6f, 0.9f); for (v in listOf(a, b)) drawLine(Hue.tomatoDeep, Offset(s.x(v.toDouble()), y0 + 34 * u * f), Offset(s.x(v.toDouble()), mix(y0 + 34 * u * f, s.r.bottom + 12 * u, f)), 2.6f * u, pathEffect = dots(6 * u, 4 * u)); drawRect(Hue.tomato.copy(alpha = 0.13f * f), Offset(s.x(a.toDouble()), y0 + 34 * u * f), Size(s.x(b.toDouble()) - s.x(a.toDouble()), s.r.bottom + 12 * u - y0 - 34 * u * f)); if (f > 0.9f) stamp(set, "x", Offset((s.x(a.toDouble()) + s.x(b.toDouble())) / 2, s.r.bottom + 24 * u), u, Color.White, Hue.tomatoDeep) } } }

/** A claim before an answer: what is done to three sticks. After one: sticks that obey it, and sticks that break it. */
private fun DrawScope.claim(set: GeoSetter, q: Claim, said: String?, ns: List<Int>, trial: List<Int>?, k: Float, u: Float) { val whole = Rect(Offset.Zero, size); val kind = q.kind
    if (said == null) { val t = trial ?: when (kind) { Claim.Kind.TWO_EQUAL -> listOf(6, 6, 9); Claim.Kind.SUM_IS_LONGEST -> listOf(4, 6, 10); else -> listOf(5, 7, 9) }; val to = kind.to(t); val most = max(to.max(), t.max()).coerceAtMost(if (kind == Claim.Kind.SQUARED) 14 else 60); val f = (size.width - 90 * u) / max(most, 10); val row = min(54 * u, size.height / 3.3f); val y0 = whole.center.y - row; if (kind == Claim.Kind.SUM_IS_LONGEST && trial == null) { val a = Offset(45 * u, y0 + row * 1.6f); stick(a, a + Offset(t[2] * f, 0f), Woods.tomato, 16 * u, u); stick(a - Offset(0f, 34 * u), a + Offset(t[0] * f, -34 * u), Woods.teal, 16 * u, u); stick(a + Offset(t[0] * f, -34 * u), a + Offset(t[2] * f, -34 * u), Woods.brass, 16 * u, u); return }
        for (i in 0..2) { val a = Offset(28 * u, y0 + i * row); val b = a + Offset(t[i] * f, 0f); val c = a + Offset(min(to[i], most) * f, 0f); val w = if (kind == Claim.Kind.TWO_EQUAL && trial == null) Woods.three[if (i == 2) 2 else 0] else Woods.three[i]
            if (to[i] > t[i]) { drawLine(w.body.copy(alpha = 0.30f), b, c, 14 * u, StrokeCap.Round); drawLine(w.edge, b, c, 2 * u, StrokeCap.Round, dots(5 * u, 5 * u)); if (to[i] > most) for (j in 0..2) drawCircle(w.edge, 2 * u, c + Offset((9 + 7 * j) * u, 0f)) }; stick(a, if (to[i] < t[i]) c else b, w, 16 * u, u); if (to[i] < t[i]) { drawLine(w.body.copy(alpha = 0.30f), c, b, 14 * u, StrokeCap.Round); drawLine(w.edge, c, b, 2 * u, StrokeCap.Round, dots(5 * u, 5 * u)) }
            if (trial != null) stamp(set, if (to == t) "${t[i]}" else "${t[i]} → ${to[i]}", Offset(size.width - 40 * u, a.y), u) else if (kind == Claim.Kind.LONGER || kind == Claim.Kind.SHORTER) stamp(set, if (kind == Claim.Kind.LONGER) "+1" else "−1", (if (to[i] > t[i]) c else b) + Offset(24 * u, 0f), u, Color.White, Hue.tomatoDeep, 15f) }; return }
    val broke = ns.takeIf { it.size == 3 && q.breaks(it) }; val own = ns.takeIf { it.size == 3 && broke == null && q.speaksOf(it) }; val shown = listOfNotNull(own ?: kind.yes.takeIf { it.isNotEmpty() && broke == null }, broke ?: kind.no.takeIf { it.isNotEmpty() }); val same = kind.to(shown[0]) == shown[0]; val cells = if (shown.size == 2 || same) shown.map { null to it } else listOf("before" to shown[0], "after" to shown[0]); val h = size.height / cells.size
    fun seat(i: Int, most: Float): Seat { val c = cells[i]; val r = Rect(0f, i * h, size.width, (i + 1) * h); val t = if (c.first == "before") c.second else kind.to(c.second); return Seat(t.map { it.toDouble() }, Rect(r.left, r.top + (if (same) 0f else 14 * u), r.right, r.bottom), u, if (i == 0) 3.0 else -3.0, most) }
    // Before and after are drawn to one scale, so that twice as long looks twice as long.
    val one = if (cells[0].first == "before") cells.indices.minOf { seat(it, 40f).k } / u else 40f
    for ((i, c) in cells.withIndex()) { val r = Rect(0f, i * h, size.width, (i + 1) * h); val s = seat(i, one); val t = s.t.map { it.toInt() }; laying(set, s, part(k, 0f, 1f), u); val b = c.second; val label = if (c.first == "before") null else if (same) null else "${b.joinToString(", ")} → ${t.joinToString(", ")}"; if (label != null) stamp(set, label, Offset(size.width / 2, r.top + 13 * u), u, size = 14f, ground = Color.White) } }

/** Tap a corner, or a side. Afterwards the crown and its thread show which faces which. */
@Composable private fun BoxWithConstraintsScope.WidestScene(q: Widest, ps: List<P>, picked: List<Int>, said: String?, k: Float, tap: (Int) -> Unit) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val set = rememberGeo(); val p = remember(ps, w, h) { plotIn(ps, Rect(0f, 0f, w, h), 56 * d, 32 * d) }; val o = remember(p) { ps.map(p::at) }; val mid = (o[0] + o[1] + o[2]) / 3f
    fun out(i: Int) = unit(o[i] - mid)
    fun face(i: Int) = (o[(i + 1) % 3] + o[(i + 2) % 3]) / 2f
    fun off(i: Int) = upper(o[(i + 1) % 3], o[(i + 2) % 3]).let { n -> if (((face(i) - mid).x * n.x + (face(i) - mid).y * n.y) < 0) -n else n }
    Canvas(Modifier.fillMaxSize().testTag("ask").semantics { contentDescription = if (q.fromCorners) "A triangle ${q.n} with corners ${(0..2).joinToString { "${q.n[it]} ${q.v[it]} degrees" }}." else "A triangle ${q.n} with sides ${(0..2).joinToString { "${Widest.side(q.n, it).toList().joinToString(" ")} ${q.v[it]}" }}." }) { val u = density; val b = q.best
        drawPath(pathOf(o), Color(0xFFFFFDF6)); drawPath(pathOf(o), Hue.brass.copy(alpha = 0.16f)); if (said != null) halo(o[(b + 1) % 3], o[(b + 2) % 3], u, wide = 26f * part(k, 0.25f, 0.5f))
        if (q.fromCorners) for (i in 0..2) { val a = o[(i + 1) % 3] - o[i]; val c = o[(i + 2) % 3] - o[i]; val r = min(30 * u, min(a.getDistance(), c.getDistance()) * 0.4f); val f = (kotlin.math.atan2(a.y, a.x) * 180 / Math.PI).toFloat(); val t = shortWay(f.toDouble(), kotlin.math.atan2(c.y, c.x) * 180 / Math.PI).toFloat(); drawArc(Hue.teal.copy(alpha = 0.32f), f, t, true, o[i] - Offset(r, r), Size(r * 2, r * 2)) }
        for (i in 0..2) { val on = i in picked; if (on && q.fromCorners) halo(o[(i + 1) % 3], o[(i + 2) % 3], u, Color(0xFFB07BE8)); stick(o[(i + 1) % 3], o[(i + 2) % 3], Woods.cream, 11 * u, u, holes = false) }
        for (i in 0..2) { if (i in picked && !q.fromCorners) drawCircle(Color(0xFFB07BE8).copy(alpha = 0.5f), 21 * u, o[i]); drawCircle(Hue.brassDeep, 7 * u, o[i]); drawCircle(Hue.brass, 5 * u, o[i]) }
        if (said != null) thread(o[b], o[(b + 1) % 3], o[(b + 2) % 3], u, k = part(k, 0.2f, 0.5f))
        for (i in 0..2) { stamp(set, "${q.n[i]}", o[i] + out(i) * ((if (said != null && i == b) 24 + 21 * part(k, 0f, 0.2f) else 24f) * u), u, ground = Color.Transparent, size = 20f); if (q.fromCorners) { val deg = q.v[i]; stamp(set, "$deg°", cornerPlace(o, i, deg, u, 21f, true), u, size = 15f, ground = if (said != null && i == b) Color(0xFFFFFDF6) else Color.Transparent) } else stamp(set, "${q.v[i]}", face(i) + off(i) * (21 * u), u, size = 18f, ground = Color.White) }
        if (q.order) for ((n, i) in picked.withIndex()) { val at = if (q.fromCorners) face(i) - off(i) * (20 * u) else o[i] + inward(o, i) * (30 * u); stamp(set, listOf("1st", "2nd", "3rd")[n], at, u, Color.White, org.navgurukul.geometry.kit.Ella.purpleDark, 14f) }
        if (said != null) { crown(o[b] + out(b) * (6 * u), out(b), u, part(k, 0f, 0.2f)) } }
    if (said == null && !q.words) for (i in 0..2) Spot(if (q.fromCorners) "Side ${q.called(i).toList().joinToString(" ")}" else "Corner ${q.n[i]}", if (q.fromCorners) face(i) else o[i], 56.dp) { tap(i) } }
/** Where the degrees of corner [i] stand: inside it, as near as its two sides leave [room] for the number, or just outside when there is none and it need not be [inside]. */
internal fun cornerPlace(o: List<Offset>, i: Int, deg: Int, u: Float, room: Float, inside: Boolean): Offset { val far = room / kotlin.math.sin(Math.toRadians(deg / 2.0)).toFloat() * u; val near = min((o[i] - o[(i + 1) % 3]).getDistance(), (o[i] - o[(i + 2) % 3]).getDistance()); return o[i] + inward(o, i) * (if (inside) min(far, 72 * u) else if (far <= min(62 * u, near * 0.45f)) far else -27 * u) }
/** Into the triangle, along the middle of corner [i]. */
internal fun inward(o: List<Offset>, i: Int) = unit(unit(o[(i + 1) % 3] - o[i]) + unit(o[(i + 2) % 3] - o[i]))
