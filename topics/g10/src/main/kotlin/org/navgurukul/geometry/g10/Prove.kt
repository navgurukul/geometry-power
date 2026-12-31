package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.rememberSketch
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.sans
import kotlin.math.min

// Nothing here looks like the practice: a tree and two friends in words alone, a triangle that says it is drawn wrong, and sticks between two wires.

@Composable
internal fun ProveView(stage: Stage) { val which = remember { if (stage.depth >= 3) 2 else stage.rng.nextInt(2) }; val end = { k: Keepsake -> stage.done(k) }; when (which) { 0 -> TreeTask(stage, end); 1 -> WeekTask(stage, end); else -> ZigTask(stage, end) } }

/** Two numbers to write, each with its own name. */
@Composable
private fun Two(names: List<String>, typed: List<String>, at: Int, unit: String = "°", onAt: (Int) -> Unit, onType: (List<String>) -> Unit, onDone: () -> Unit) { Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) { for (i in names.indices) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) { T(names[i], sans(16.sp, Hue.ink, FontWeight.SemiBold)); Slot(typed[i], unit, at == i, names[i]) { onAt(i) } } }
    Go("Done", typed.all { (it.toIntOrNull() ?: 0) > 0 }, onDone); MathKeys(typed[at], { v -> onType(typed.mapIndexed { i, s -> if (i == at) v.trimStart('0').take(3) else s }) }, keys = KEYS, max = 3) }

/** Words only. Both stand equally far from the tree, so the corners at the two friends match. One turn is asked for at a time, and both are judged together. */
@Composable
private fun TreeTask(stage: Stage, end: (Keepsake) -> Unit) { val x = remember { listOf(25, 32, 35, 38, 42, 48, 55).random(stage.rng) }; val far = remember { stage.rng.nextInt(5, 13) }; val q = remember { FillCorner(false, x, 0.0) }; var typed by remember { mutableStateOf("") }; var ravi by remember { mutableStateOf<Int?>(null) }; var said by remember { mutableStateOf<List<Int>?>(null) }; val run by rememberRun(said, stage.still || said == null, 1300); val sounds = LocalSounds.current; val names = rememberNames(); LaunchedEffect(Unit) { stage.asked() }; val s = said; val first = ravi; val right = s == listOf(x, q.apex)
    fun say(bird: Int) { val v = listOf(first!!, bird); said = v; val ok = v == listOf(x, q.apex); if (ok) sounds.good() else sounds.thud(); stage.answered(q, if (v[0] == x) "$bird" else "Ravi ${v[0]}, bird $bird", ok, stage = 2) }
    Fair(if (s == null) (if (first == null) "Asha and Ravi are each $far m from a tree. Asha turns $x°, from it to Ravi." else "A bird in that tree looks at Asha, then turns to look at Ravi.") else if (right) "Yes: the two $far m sides match. Both friends turn $x°: ${q.apex}° is left." else "Both $far m sides match, so both friends turn $x°. That leaves ${q.apex}°.", ground = { Morning() },
        pad = { if (s != null) { Line(q.sum); Go("Go on") { end(Keep.of(q)) } } else Number(typed, { typed = it }, lead = if (first == null) "How far does Ravi turn, from it to Asha?" else "How far does the bird turn?") { if (first == null) { ravi = it; typed = "" } else say(it) } }) {
        val sketch = rememberSketch(); if (s == null) { if (sketch.strokes.isEmpty()) Hint("Sketch it here, if that helps"); SketchPad({}, sketch = sketch, tidy = false, color = Hue.ink, width = 3.dp, says = "Paper to sketch on, if you like") } else Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Seen from above: the tree, Asha and Ravi." }) { val u = density; val ps = iso(q.apex.toDouble()); val plot = Plot.fit(ps, size, 62 * u); val (t, a, r) = ps; corner(plot, t, a, r, Hue.same, 2, size = 36.dp); corner(plot, t, r, a, Hue.same, 2, size = 36.dp); if (run > 0.5f) corner(plot, a, t, r, Hue.odd, 1, size = 32.dp); side(plot, a, r, Hue.soft, 3.dp, dash = true); side(plot, t, a, Hue.ink); side(plot, t, r, Hue.ink); marks(plot, t, a); marks(plot, t, r)
            val o = plot.at(t); drawCircle(Color(0xFF6FA84A), 17 * u, o); drawCircle(Color(0xFF8CC657), 11 * u, o - Offset(3 * u, 3 * u)); for ((p, c) in listOf(a to Hue.left, r to Hue.right)) { drawCircle(Color.White, 10 * u, plot.at(p)); drawCircle(c, 8 * u, plot.at(p)) }; plot.ink.dot(o, 17 * u); plot.ink.dot(plot.at(a), 10 * u); plot.ink.dot(plot.at(r), 10 * u)
            val tags = arrayListOf(name("Asha", a, Hue.left, 17f), name("Ravi", r, Hue.right, 17f), inCorner("$x°", t, a, r, color = Hue.ink, size = 17f, key = "a"), inCorner("$x°", t, r, a, color = Hue.ink, size = 17f, key = "r")); if (run > 0.5f) tags += inCorner("${q.apex}°", a, t, r, color = Hue.ink, size = 17f, key = "t"); names(plot, names, tags, paper = Hue.peach) } } }

/** A triangle that says it is not drawn to size: only the numbers count. Then a line from where the matching sides meet. */
@Composable
private fun WeekTask(stage: Stage, end: (Keepsake) -> Unit) { val p = remember { listOf(52, 48, 54, 66, 70, 46).random(stage.rng) }; val top = 180 - 2 * p; val name = remember { listOf("KLM", "PQR", "DEF").random(stage.rng) }
    // The first point is the hidden equal corner, the second is told as p, the third is where the matching sides meet.
    val lie = remember { val f = tri(if (p > 60) 48.0 else 72.0, if (p > 60) 78.0 else 41.0); stage.sit(f, 0.3) }; val q = remember { IsIt(p, top, 0.3, name, lie) }; var picked by remember { mutableStateOf(emptyList<Int>()) }; var one by remember { mutableStateOf<String?>(null) }; var typed by remember { mutableStateOf(listOf("", "")) }; var at by remember { mutableIntStateOf(0) }; var two by remember { mutableStateOf<List<Int>?>(null) }; val run by rememberRun(two, stage.still || two == null, 1300); val real = remember { laidOver(iso(top.toDouble()).let { listOf(it[1], it[2], it[0]) }, lie, 2) }; val trued by remember { derivedStateOf { two != null && run >= 1f } }; val geo = rememberGeo(); val sounds = LocalSounds.current; val names = rememberNames(); LaunchedEffect(Unit) { stage.asked() }; val s1 = one; val s2 = two; val half = top / 2
    fun pick(i: Int) { if (one == null) { picked = if (i in picked) picked - i else picked + i; sounds.note(380.0 + 60 * i, 70, 0.14f) } }
    fun say(t: String) { one = t; if (t == q.answer) sounds.good() else sounds.thud(); stage.answered(q, t, guess = 0.25, look = looks(lie), stage = 3, turned = 0.0); stage.asked() }
    val v = name[2]; val foot = facing(name, 2); Fair(if (s1 == null) "Only the numbers are true here. Tap 'every' side that matches another." else if (s2 == null) (if (s1 == q.answer) "Yes:" else "The third corner is ${q.a}°, so") + " ${facing(name, 1)} and ${facing(name, 0)} match." else if (s2 == listOf(90, half)) "Yes: it is 'square-on', 90°, and each part is $half°." else "The middle line is 'square-on', 90°. It halves the $top°: $half° each.",
        if (s1 == null) "" else if (s2 == null) "A line runs from $v to the middle of $foot." else "Now the figure is drawn true.", room = true, ground = { Morning() }, pad = { if (s2 != null) { Line("$top° ÷ 2 = $half°"); Go("Go on") { end(Keep.of(FromTop(Line3.MID, FromTop.Ask.HALF, 10, 10, 10, top, 0.3, real))) } } else if (s1 != null) Two(listOf("Corner at $foot", "Each part of $top°"), typed, at, onAt = { at = it }, onType = { typed = it }) { val n = typed.map { it.toInt() }; two = n; val ok = n == listOf(90, half); if (ok) sounds.good() else sounds.thud(); val f = FromTop(Line3.MID, FromTop.Ask.HALF, 10, 10, 10, top, 0.3, lie); stage.answered(f, if (n[0] == 90) "${n[1]}" else "meets at ${n[0]}, parts ${n[1]}", ok, look = looks(lie), stage = 3, turned = 0.0) }
        else Tickets { Ticket("None match", enabled = picked.isEmpty()) { say("none") }; Go("Done", picked.size >= 2) { say(sidesText(picked.map { facing(name, it) })) } } }) {
        val d = LocalDensity.current.density; val room = androidx.compose.ui.geometry.Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val pad = min(46 * d, room.minDimension * 0.17f); val o = remember(room) { Plot.fit(lie + real, room, pad).let { f -> lie.map(f::at) } }; fun mid(i: Int) = (o[(i + 1) % 3] + o[(i + 2) % 3]) / 2f
        Canvas(Modifier.fillMaxSize().testTag("week").semantics { contentDescription = "Triangle $name, ${if (trued) "drawn true" else "not to size"}. Corner ${name[1]} is $p degrees and corner $v is $top degrees." }.finger({ s1 == null }, onUp = { a, tapped -> if (tapped) (0..2).minBy { gapTo(a, o[(it + 1) % 3], o[(it + 2) % 3]) }.takeIf { gapTo(a, o[(it + 1) % 3], o[(it + 2) % 3]) < 46 * d }?.let(::pick) })) { val u = density; val plot = Plot.fit(lie + real, size, pad); val k = if (s2 == null) 0.0 else ease(run).toDouble(); val ps = if (k == 0.0) lie else (0..2).map { mix(lie[it], real[it], k) }; sign(ps.map(plot::at), u, EDGES[2]); val tags = ArrayList<Tag>()
            for (i in 0..2) { val (x, y) = ends(ps, i); plot.block(x, y, 3 * u); if (i > 0 || s1 != null) { corner(plot, x, ps[i], y, if (s1 == null) (if (i == 1) Hue.left else Hue.right) else if (i == 2) Hue.odd else Hue.same, if (s1 == null || i == 2) 1 else 2, size = 30.dp, square = false); if (i < 2 || k < 1) tags += inCorner("${q.deg[i]}°", x, ps[i], y, color = Hue.ink, size = 18f, key = "w$i") }; tags += name("${name[i]}", ps[i]); if (s1 == null && i in picked) side(plot, x, y, Hue.mark, 8.dp) }
            if (s1 != null) { val f = (ps[0] + ps[1]) / 2.0; marks(plot, ps[2], ps[0]); marks(plot, ps[2], ps[1]); val m = plot.at(f); stringOf(0, plot.at(ps[2]), m, u); plot.ink.line(plot.at(ps[2]), m, 3 * u); drawCircle(Hue.ink, 5 * u, m); if (k >= 1) { corner(plot, ps[2], f, ps[0], Hue.square, 1, size = 22.dp, square = false); tags += inCorner("90°", ps[2], f, ps[0], color = Hue.square, size = 17f, key = "sq"); for (i in 0..1) tags += inCorner("$half°", ps[i], ps[2], f, color = Hue.ink, size = 17f, key = "h$i") } }
            // The figure keeps saying that it lies, until it no longer does.
            if (k < 1) { val y = size.height - 16 * u; plot.ink.line(Offset(size.width / 2 - 50 * u, y), Offset(size.width / 2 + 50 * u, y), 14 * u); tag(geo, "not to size", Offset(size.width / 2, y), u, Hue.mark, size = 15f) }; names(plot, names, tags, paper = Hue.peach) }
        if (s1 == null) for (i in 0..2) QuietSpot("Side ${facing(name, i)}" + if (i in picked) ", chosen" else "", mid(i)) { pick(i) } } }

/** Equal sticks between two wires. Two answers in one: where the last stick lands, and why there is no room for more. */
internal class ZigAsk(val z: Zigzag, val n: Int) : org.navgurukul.geometry.kit.Problem { override val family = Fam.TWO; override val difficulty = 0.75; val fits = n < z.most; override val answer = "${z.lands(n)} ${if (fits) "yes" else "no"}"; override val bugAnswers = mapOf(Bug.MEETS to "${180 - z.lands(n)} ${if (fits) "yes" else "no"}") }
private val NTH = listOf("", "first", "second", "third", "fourth", "fifth", "sixth", "seventh")

@Composable
private fun ZigTask(stage: Stage, end: (Keepsake) -> Unit) { val q = remember { val z = Zigzag(listOf(14, 16, 18, 20, 22, 24).random(stage.rng)); ZigAsk(z, if (stage.rng.nextInt(3) == 0) z.most - 1 else z.most) }; val z = q.z; var typed by remember { mutableStateOf("") }; var deg by remember { mutableStateOf<Int?>(null) }; var fit by remember { mutableStateOf<Boolean?>(null) }; val run by rememberRun(fit, stage.still || fit == null, 700 * z.most); val sounds = LocalSounds.current; val names = rememberNames(); LaunchedEffect(Unit) { stage.asked() }; val d = deg; val f = fit; val ok = d == z.lands(q.n) && f == q.fits
    Fair(if (d == null) "Equal sticks zigzag between two wires, ${z.wedge}° apart. The first one is laid." else if (f == null) "Now the ${NTH[q.n + 1]} stick. Is there a place for it 'further out'?" else (if (ok) "Yes: each" else "Each") + " lands ${z.wedge}° wider. " + if (q.fits) "The next, at ${z.lands(q.n + 1)}°, still fits." else "One more would need 'two' corners of ${z.lands(q.n + 1)}°.", ground = { Morning() }, pad = { if (f != null) Go("Go on") { end(Keep.zigzag(z)) } else if (d == null) Number(typed, { typed = it }, lead = "At what corner does the ${NTH[q.n]} one land?") { deg = it } else Tickets { for ((t, v) in listOf("It fits" to true, "No room" to false)) Ticket(t, wide = 110.dp) { fit = v; val given = "$d ${if (v) "yes" else "no"}"; if (given == q.answer) sounds.good() else sounds.thud(); stage.answered(q, given, stage = 3, turned = 0.0) } } }) {
        val all = remember { z.points(z.most) }; Canvas(Modifier.fillMaxSize().testTag("zigzag").semantics { contentDescription = "Two wires that meet at ${z.wedge} degrees, and sticks between them." }) { val u = density; val full = all.maxOf { it.len } + 0.5; val long = full + (min(full, 3.6) - full) * (1 - ease(run * 5)); val lean = -z.wedge / 2.0 + 90; fun t(p: P) = org.navgurukul.geometry.core.geo.spin(p, P.O, lean)
            val far = listOf(P.O, t(P(long, 0.0)), t(P.polar(long, z.wedge.toDouble()))); val plot = Plot.fit(far, size, 26 * u); val shown = if (f == null) 1f else 1 + (z.most - 1) * run; val k = shown.toInt().coerceIn(1, z.most); val pts = all.map(::t)
            for (e in far.drop(1)) { drawLine(Color(0xFF5A6472), plot.at(P.O), plot.at(e), 3 * u, StrokeCap.Round); plot.ink.line(plot.at(P.O), plot.at(e), 2 * u) }; val tags = arrayListOf(inCorner("${z.wedge}°", far[1], P.O, far[2], color = Hue.ink, size = 15f, key = "o"))
            corner(plot, far[1], P.O, far[2], Hue.odd, 1, size = 30.dp); for (i in 1..k) { val a = pts[i]; val b = pts[i + 1]; corner(plot, a, b, P.O, if (i == q.n && f != null) Hue.mark else Hue.same, 1, size = 22.dp, square = false); if (f != null) tags += inCorner("${z.lands(i)}°", a, b, P.O, color = if (i == q.n) Hue.mark else Hue.ink, size = 14f, key = "z$i") }
            for (i in 0..k) stick(plot.at(pts[i]), plot.at(pts[i + 1]), u, i == 0); for (i in 0..k) plot.block(pts[i], pts[i + 1], 4 * u); if (f == null) for (i in 0..1) marks(plot, pts[i], pts[i + 1])
            if (f != null && k < z.most) stick(plot.at(pts[k + 1]), mix(plot.at(pts[k + 1]), plot.at(pts[k + 2]), shown - k), u, false); names(plot, names, tags, paper = Hue.peach) } } }
private fun DrawScope.stick(a: Offset, b: Offset, u: Float, ghost: Boolean) { if (ghost) { drawLine(Hue.mark.copy(alpha = 0.55f), a, b, 5 * u, StrokeCap.Butt, dash(5 * u, 5 * u)); return }; drawLine(Hue.ropeDark, a, b, 6.4f * u, StrokeCap.Round); drawLine(Color(0xFFE0A95A), a, b, 4.2f * u, StrokeCap.Round) }
