package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.ray
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin

// "Where does it break?": lay one triangle on another, one step at a time, and give the tight part that makes each step sure.

/** One step of laying ABC on PQR. [does]: a move anyone may make. [asks]: something that needs a reason, [because] a tight part, or null when nothing makes it sure. */
internal class Step(val flown: Double, val does: String? = null, val asks: String = "", val because: Part? = null, val sure: String = "", val stage: String = "")
/** The steps for three tight parts of ABC. Every reason is worked out from what is tight. */
internal fun steps(s: Set<Part>, over: Boolean): List<Step> = buildList {
    add(Step(1.0, "Put A on P")); add(Step(2.0, "Turn it: AB along PQ"))
    // AB lies along PQ. B lands on Q only when that length is tight.
    if (Part.AB !in s) { add(Step(2.0, asks = "AB runs along PQ, but what makes sure that B lands on Q?", stage = "B")); return@buildList }
    add(Step(2.0, asks = "AB runs along PQ, but what makes sure that B lands on Q?", because = Part.AB, sure = "AB is as long as PQ, so B lands on Q.", stage = "B"))
    add(Step(3.0, if (over) "Turn it over: C to R's side" else "Look at side AC"))
    if (Part.A in s) add(Step(3.0, asks = "What makes sure that AC runs along PR?", because = Part.A, sure = "Corner A is as wide as corner P, so AC runs along PR.", stage = "AC"))
    if (Part.A in s && Part.CA in s) add(Step(3.0, asks = "C is on the line PR, but what makes sure that it lands on R?", because = Part.CA, sure = "AC is as long as PR, so C lands on R.", stage = "C"))
    else if (Part.A in s && Part.B in s) add(Step(3.0, asks = "C is on the line PR, but what makes sure that it lands on R?", because = Part.B, sure = "Corner B is as wide as corner Q, so BC runs along QR. Two lines cross only once, at R.", stage = "C"))
    else if (Part.A in s) add(Step(3.0, asks = "C is on the line PR, but what makes sure that it lands on R?", stage = "C")) }

@Composable internal fun WhyLands(stage: Stage) { val t = Hue.film; val sounds = LocalSounds.current; val sas = setOf(Part.AB, Part.CA, Part.A); val ssa = setOf(Part.AB, Part.BC, Part.A); val asa = setOf(Part.AB, Part.A, Part.B); val aaa = setOf(Part.A, Part.B, Part.C)
    val runs = remember { if (stage.depth >= 4) listOf(asa, ssa, aaa) else listOf(sas, ssa) }; var run by remember { mutableIntStateOf(0) }; val tight = runs[run]
    // Depth 4 opens with a bet: which three are enough? Laying the triangles down answers it.
    var bet by remember { mutableStateOf<Set<Part>?>(null) }; val betting = stage.depth >= 4 && bet == null; fun all(s: Set<Part>) = listed(s.sortedBy { (if (it.pole) "" else "~") + it.say() }.map { it.say() })
    val l = remember(run) { val tw = Twins(Nice.frames.random(stage.rng), stage.rng.nextInt(4, 21) * 15.0, run != 1 || stage.rng.nextBoolean()); Landing(tw, "PQR", "ABC", stage.pose(), stage.rng) }; val plan = remember(run) { steps(tight, l.over) }
    var at by remember(run) { mutableIntStateOf(0) }; var said by remember(run) { mutableStateOf<String?>(null) }; var sure by remember(run) { mutableStateOf(false) }; var tried by remember(run) { mutableStateOf(false) }; val fly = rememberEase(0.0, stage.still, run)
    val step = plan.getOrNull(at); val broke = step != null && step.does == null && step.because == null && sure; val done = step == null; val tri = l.tw.t
    fun next() { at++; said = null; sure = false; tried = false }
    fun answer(p: Part?) { val s = step ?: return; if (sure) return
        if (s.because == null && s.stage == "C" && !tried) stage.answered(HowMany(tri, tight, false, "ABC", Kit(Life.ART, "a paper triangle", "cm")), if (p == null) "two" else "one", guess = 0.25, look = Look.of(l.pad, others = 1), stage = 4)
        tried = true
        if (p == s.because) { sure = true; sounds.rung(at); said = if (p != null) s.sure else if (s.stage == "B") "Right. Nothing says how long AB is, so B can stop anywhere on this line." else "Right. BC says how far C is from B, and two places on this line are that far away." }
        else { sounds.thud(); said = when { p == null -> "Something does. Which tight part speaks about ${if (s.stage == "B") "the length from A to B" else if (s.stage == "AC") "the way AC leaves A" else "where C is"}?"; s.stage == "B" -> "${p.say()} is tight, but it does not say how far B is from A."; s.stage == "AC" -> "${p.say()} is tight, but it does not say which way AC leaves A."
            s.because == null && p == Part.BC -> "BC keeps C on a ring round B. Look: the ring meets the line in two places."; p == Part.AB -> "AB put B on Q. It does not say where C is."; p == Part.A -> "Corner A put C on this line. It does not say how far along."; else -> "${p.say()} does not settle where C is." } } }
    val say = when { betting -> "Three parts are tight, and the same in both triangles. With which three must ABC fit on PQR?"; done -> if (bet == null) "B is on Q and C is on R, so BC fits QR. The whole triangle fits!" else if (bet == tight) "B is on Q and C is on R: the whole triangle fits, as you said." else "B is on Q and C is on R: the whole triangle fits. Now see whether your three do as well."; said != null -> said!!; step!!.does != null -> if (at == 0) (if (run == 0) "${all(tight)} are tight, and the same in PQR. Must ABC fit on PQR?" else if (tight == bet) "Now your three: ${all(tight)}. Where does it break?" else "Now other parts are tight: ${all(tight)}. Where does it break?") else "This move is always allowed."; else -> step.asks }
    val under = if (done || said != null || step?.does != null) "" else "Tap a tight part, or say that nothing does."
    Place(t, say, under, 118, pad = { when { betting -> Line { for (s in runs) Card(all(s)) { bet = s; sounds.pop() } }; done || broke -> Go(t, if (run < runs.lastIndex) "Other tight parts" else "Keep this", !fly.busy) { if (run < runs.lastIndex) run++ else stage.done(keepWhy(tri, stage.depth >= 4)) }
        step!!.does != null -> Go(t, step.does!!, !fly.busy) { fly.go(step.flown, 700) { sounds.pop(); next() } }
        sure -> Go(t, "Next step") { next() }
        else -> { Line { for (p in tight.sorted()) PartChip(p, true, p.say(), null, says = "Because ${p.say()} is tight") { answer(p) } }; Card("Nothing does") { answer(null) } } } }) { size ->
        Film(size, l, if (betting) emptySet() else tight, plan, at, sure, fly.v, step, broke || said != null && step?.because == null && step?.stage == "C", done, "RUN$run STEP$at", stage.still) } }
private fun keepWhy(t: Tri, deep: Boolean) = Keepsake(if (deep) "Two corners and the side between them leave C one place to land." else "Two sides and the corner between them leave every point one place to land.", if (deep) "ASA" else "SAS", "With AB, BC and corner A tight it breaks at C: CA could be ${solve(setOf(Part.AB, Part.BC, Part.A).associateWith { t[it] }).map { num(it.b) }.sortedBy { it.toDouble() }.joinToString(" or ")}.")

@Composable private fun BoxScope.Film(size: Size, l: Landing, tight: Set<Part>, plan: List<Step>, at: Int, sure: Boolean, flown: Double, step: Step?, two: Boolean, done: Boolean, beat: String, still: Boolean) { val names = rememberNames(); val awake = rememberAwake(); val plot = remember(size, l) { Plot.fit(l.span, size, size.width * 0.105f) }; val glides = remember(l) { Flight(l, listOf(0, 1, 2)).at.zipWithNext { a, b -> Glide(a, b) } }; val k = flown.toInt().coerceAtMost(2); val now = glides[k].at(flown - k); val tri = l.tw.t
    val settled = plan.take(at + if (sure) 1 else 0).filter { it.does == null && it.because != null }.map { it.stage }.toSet(); val open = step != null && step.does == null && !sure || step != null && step.does == null && step.because == null
    // The point in question wanders for as long as it is in question.
    val time = rememberFrames(open && !still, awake)
    val gold = Color(0xFFFFC79E); val white = Color(0xFFF3ECFF)
    Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); onDrawBehind { var x = 0f; while (x < this.size.width) { drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, this.size.height), 1f * u); x += 24 * u }; var y = 0f; while (y < this.size.height) { drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(this.size.width, y), 1f * u); y += 24 * u } } })
    Canvas(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { contentDescription = "Triangle PQR is drawn. ABC " + if (flown <= 0) "lies beside it." else if (done) "covers it." else "is being laid on it. Sure so far: ${listed(listOf("A on P") + settled.map { if (it == "B") "B on Q" else if (it == "AC") "AC along PR" else "C on R" })}."; shows(Seen(beat, plot::at, l, step)) }) { plot.ink.clear(); val p = l.pad
        for (i in 0..2) side(plot, p[(i + 1) % 3], p[(i + 2) % 3], white, 3.dp)
        // Where the point in question could be: B along the line from P, C along the line PR.
        val swing = if (!open) 0.0 else if (still) 0.8 else sin(time.value * 1.7).toDouble(); val what = step?.stage.takeIf { open }
        val shown = if (what == "B" && step?.because == null) { val m = 1 + 0.22 * swing; now.map { now[0] + (it - now[0]) * m } } else now
        area(plot, shown, gold.copy(alpha = if (done) 0.5f else 0.24f))
        for (part in Part.entries) if (part.pole) side(plot, shown[(part.i + 1) % 3], shown[(part.i + 2) % 3], gold, if (part in tight) 5.dp else 3.dp, dash = part !in tight && !done) else if (part in tight) corner(plot, shown[(part.i + 1) % 3], shown[part.i], shown[(part.i + 2) % 3], gold)
        if (what == "C") { val from = p[0]; val dir = (p[2] - p[0]).unit; ray(plot, from, from + dir, gold.copy(alpha = 0.5f), 2.dp, dash = true); if (two) { val far = l.tw.t; ring(plot, Circle(p[1], far.a), white.copy(alpha = 0.8f), 2.dp, dash = true); for (x in solve(setOf(Part.AB, Part.BC, Part.A).associateWith { far[it] })) { val c = from + dir * x.b; side(plot, p[1], c, white.copy(alpha = 0.75f), 3.dp); drawCircle(Color(0xFFFF7A59), 8.dp.toPx(), plot.at(c)); drawCircle(Color.White, 3.5.dp.toPx(), plot.at(c)) } }
            else { val c = plot.at(p[2] + dir * (1.1 * swing)); drawCircle(Color(0xFFFF7A59).copy(alpha = 0.35f), 15.dp.toPx(), c); drawCircle(Color(0xFFFF7A59), 7.dp.toPx(), c) } }
        if (what == "B") { val c = plot.at(shown[1]); drawCircle(Color(0xFFFF7A59).copy(alpha = 0.35f), 15.dp.toPx(), c); drawCircle(Color(0xFFFF7A59), 7.dp.toPx(), c) }
        if (what == "AC") { val e = shown[2]; val c = plot.at(shown[0] + (e - shown[0]) * 0.75); drawCircle(Color(0xFFFF7A59).copy(alpha = 0.35f), 15.dp.toPx(), c) }
        for ((s, i) in listOf("B" to 1, "C" to 2)) if (s in settled) drawCircle(Color(0xFF8FE3A8), 7.dp.toPx(), plot.at(p[i])); if (flown >= 1) drawCircle(Color(0xFF8FE3A8), 7.dp.toPx(), plot.at(p[0]))
        val tags = ArrayList<Tag>(); val m = p.middle
        if (flown < 1) { for (i in 0..2) { tags += name("${"PQR"[i]}", p[i], white, 20f, "p$i"); tags += name("${"ABC"[i]}", shown[i], gold, 20f, "a$i") } } else for (i in 0..2) { val on = i == 0 || i == 1 && "B" in settled || i == 2 && "C" in settled; if (on) tags += name("${"ABC"[i]} on ${"PQR"[i]}", p[i], gold, 17f, "p$i") else { tags += name("${"PQR"[i]}", p[i], white, 20f, "p$i"); if (flown < 2 || flown < 3 && i == 2) tags += name("${"ABC"[i]}", shown[i], gold, 20f, "a$i") } }
        for (part in tight) { val u = shown[(part.i + 1) % 3]; val w = shown[(part.i + 2) % 3]; tags += if (part.pole) onSide(tri.show(part), u, w, if (flown >= 1) m else shown.middle, gold, 17f, "t$part") else cornerTag(plot, shown, part.i, tri.show(part), gold, gold, 15f, "t$part") }
        names(plot, names, tags, Hue.film.low) } }
