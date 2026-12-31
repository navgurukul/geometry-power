package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random

// Tell it to someone who can't see. Ella wears the sleeping mask from the props box. In her mind the figure flaps about, and holds still only where your words have pinned it.

/** What one says aloud for a line. */
internal fun Line.aloud(c: Cast): String { val f = c.facts[fact]; return when (how) { How.GIVEN -> "I was told that ${f.plain()}."; How.LOOKS -> "You can see that ${f.plain()}."
    How.SEEN -> if (c.rows.size == 2 && c.model.id != "wings") "${c.rows[0][0]}${c.rows[0][2]} and ${c.rows[1][0]}${c.rows[1][2]} are straight and cross at ${c.rows[0][1]}, so ${f.plain()}." else if (f is org.navgurukul.geometry.core.geo.SameLength) "The side ${f.x} is in both triangles." else "The corner ${f.parts()[0].say().drop(1)} is in both triangles."
    How.STEP -> "So ${f.plain()}" + (if (br!!.twins) ": ${br.plain}." else if (br == Br.PARTS) "." else ": ${br.plain}.") } }

@Composable internal fun EyesShut(stage: Stage) { val q = remember { talk(stage) }; val c = q.cast; val m = c.model; val sounds = LocalSounds.current; val names = rememberNames(); val d = px(); val goal = c.facts[q.top].plain()
    var said by remember { mutableStateOf(emptyList<Line>()) }; /** The first sentence that stood on nothing yet. */ var early by remember { mutableStateOf<Line?>(null) }; var puzzled by remember { mutableStateOf<Line?>(null) }; var told by remember { mutableStateOf(false) }; val facts = said.map { it.fact }; val over = q.top in facts
    val all = remember { q.given.map { Line(it, How.GIVEN) } + q.cards }; val order = remember { all.shuffled(stage.rng) }; val left = order.filter { it !in said }; val able = left.filter { it.works(m, q.given, facts) }
    // Five at most, and one that fits always among them.
    val tray = left.take(5).let { t -> if (able.isEmpty() || t.any { it in able }) t else t.dropLast(1) + able.first() }
    val pics = remember(facts) { if (over) listOf(c.even) else listOf(c.even) + m.bends.filter { b -> maskOf(facts) within b.holds }.map { c.at(it.ps) }.shuffled(Random(3)).take(4) }
    val awake = rememberAwake(); val time = rememberFrames(!stage.still && !over, awake); LaunchedEffect(Unit) { stage.asked() }
    fun tell(l: Line) { if (l.works(m, q.given, facts)) { said = said + l; puzzled = null; sounds.pop(); awake.stir(); if (l.fact == q.top) { sounds.good(); if (!told) { told = true; stage.answered(q, early?.let { "too soon: ${c.said[it.fact]}, ${it.br?.code ?: it.why()}" } ?: q.answer, early == null, guess = 0.02, look = q.look, stage = 4) } } } else { early = early ?: l; puzzled = l; sounds.note(260.0) } }
    val p = puzzled
    val say = when { over -> "\"I never saw it, and I am 'certain'.\" The figure in her mind has stopped moving."; p != null -> asked(q, p, facts); said.isEmpty() -> "Ella cannot see the picture. Tell her what makes her certain that '$goal'."; facts.size == 1 -> "\"Mm-hm.\" In her mind it can still flap about, so tell her more."; m.twins in facts -> "\"So they match! And then?\""; else -> "\"Mm-hm. Go on.\"" }
    Place(say, Air.INSIDE, high = 0, pad = { if (over) { Strip(signs(c, q.given, q.proof), Air.INSIDE, size = 15); Go("Go on") { stage.done(Keepsake("Say only what was given, what is shared, and what follows. Then even someone who cannot see is certain.", signs(c, q.given, q.proof), "I told Ella step by step why $goal.")) } }
        else for (l in tray) Soft(l.aloud(c), Air.INSIDE, l == p, modifier = Modifier.fillMaxWidth(), size = 15) { tell(l) } }) { Mind(c, pics, time.takeIf { !stage.still }, facts, over, p != null, Modifier.wakes(awake)) } }
@Composable private fun BoxWithConstraintsScope.Mind(c: Cast, pics: List<List<org.navgurukul.geometry.core.geo.P>>, time: State<Float>?, facts: List<Int>, over: Boolean, puzzled: Boolean, modifier: Modifier) { val d = px(); val size = constraints.box(); val names = rememberNames(); val eh = minOf(74 * d, size.height * 0.34f); val ew = eh * 1.9f
    val cloud = Rect(16 * d, 2 * d, size.width - 16 * d, size.height - eh * 0.72f); val plot = remember(size) { Plot.fit(Span.of(c.even + c.model.bends.flatMap { c.at(it.ps) }), Size(cloud.width * 0.8f, cloud.height), minOf(30 * d, cloud.height * 0.17f)).let { Plot(it.rect.translate(cloud.topLeft + Offset(cloud.width * 0.1f, 0f)), it.bounds) } }
    val calm = remember(pics) { Drawn2(c, pics.last()) }; val marks = remember(facts) { facts.filter { it != c.model.seen && it != c.model.twins } }
    Canvas(modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "In Ella's mind: a figure that " + if (over) "holds still" else "still moves"; shows(Seen("mind${facts.size}$puzzled", pics)) }) {
        val o = Color(0xFFF7EDFF); for (k in 0..6) drawCircle(o, cloud.height * 0.22f, Offset(cloud.left + cloud.width * (0.11f + 0.13f * k), cloud.top + cloud.height * (if (k % 2 == 0) 0.25f else 0.22f))); for (k in 0..6) drawCircle(o, cloud.height * 0.22f, Offset(cloud.left + cloud.width * (0.11f + 0.13f * k), cloud.bottom - cloud.height * (if (k % 2 == 0) 0.22f else 0.25f))); drawRoundRect(o, cloud.topLeft + Offset(0f, cloud.height * 0.2f), Size(cloud.width, cloud.height * 0.6f), CornerRadius(cloud.height * 0.25f))
        drawCircle(o, 8 * d, Offset(size.width / 2 + ew * 0.62f, size.height - eh * 0.62f)); drawCircle(o, 5 * d, Offset(size.width / 2 + ew * 0.52f, size.height - eh * 0.4f))
        // Only this drawing listens to the clock: the sentences below stay as they are.
        val beat = (time?.value ?: 0f) / 1.5f; val i = beat.toInt(); val t = (1 - cos((beat - i) * PI)) / 2; val a = pics[i % pics.size]; val b = pics[(i + 1) % pics.size]; val fig = if (time == null || pics.size == 1) calm else Drawn2(c, List(a.size) { a[it] + (b[it] - a[it]) * t })
        plot.ink.clear(); figureOn(plot, names, fig, marks, ink = if (over) Hue.ink else Color(0xFF6D5A8C), fill = if (over) Color(0x80FFC94D) else Color(0x40B79CE8), paper = o, letters = 17f, line = if (over) 3.4f else 2.6f) }
    Ella(Modifier.offset(((size.width - ew) / 2 / d).dp, ((size.height - eh) / d).dp).size((ew / d).dp, (eh / d).dp), if (over) EllaMood.CHEER else if (puzzled) EllaMood.CURIOUS else EllaMood.HAPPY)
    // The mask, over her eyes.
    if (!over) Canvas(Modifier.offset(((size.width - ew) / 2 / d).dp, ((size.height - eh) / d).dp).size((ew / d).dp, (eh / d).dp)) { val w = this.size.width; val h = this.size.height; val y = h * 0.55f; drawLine(Color(0xFF14283F), Offset(w * 0.12f, y - h * 0.02f), Offset(w * 0.88f, y - h * 0.02f), 3 * d); drawRoundRect(Color(0xFF1E3B5C), Offset(w * 0.33f, y - h * 0.13f), Size(w * 0.34f, h * 0.25f), CornerRadius(h * 0.12f)); for (s in listOf(0.425f, 0.575f)) drawArc(Color(0xFFFFD37A), 20f, 140f, false, Offset(w * s - h * 0.07f, y - h * 0.09f), Size(h * 0.14f, h * 0.12f), style = androidx.compose.ui.graphics.drawscope.Stroke(2 * d)) } }

/** What Ella asks when a sentence stands on nothing she knows. */
private fun asked(q: Build, l: Line, facts: List<Int>): String { val m = q.cast.model; return when { l.how == How.LOOKS -> "\"I can't see. 'Who told you' that?\""; l.br == Br.PARTS -> "\"Why? I do not know yet that the two triangles match.\""; l.br?.twins == true -> { val best = m.rules.filter { it.out == l.fact && it.br == l.br }.maxOf { r -> r.legs.count { it in facts } }; "\"${l.br.plain.replaceFirstChar { it.uppercase() }}? You have told me ${listOf("none", "only one", "only two", "three")[best.coerceAtMost(2)]} of those.\"" }; else -> "\"Not yet. What does that stand on?\"" } }
/** Two givens, something in both, and two or more steps; with one sentence that only looks. */
private fun talk(stage: Stage): Build { val rng = stage.rng; val m = if (stage.depth <= 3) Model.KITE else Model.BOW; val c = Cast.of(m, stage.pose(), rng, plain = stage.depth <= 3); val given = (if (m == Model.KITE) listOf("AB = AD", "∠BAC = ∠DAC") else listOf("AM = DM", "BM = CM")).map { m.id(it) }; val top = m.id(if (m == Model.KITE) "CB = CD" else "AB ∥ CD"); val proof = m.prove(maskOf(given), top)!!
    val good = (if (proof.any { m.seen in it.legs }) listOf(Line(m.seen, How.SEEN)) else emptyList()) + proof.map { Line(it.out, How.STEP, it.br, it.legs) }; return Build(c, given, top, proof, good + Line(top, How.LOOKS), false) }
