package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.round
import kotlin.random.Random

// "Five the same. Still different.": two steel plates with five equal parts, and one of them is bigger.

/** Two plates: the second is the first grown so that its short side is the first one's middle side. */
internal class Five(val k: Double, x: Double, rng: Random, looks: List<Look> = listOf(Look.PLAIN, Look.PLAIN)) { val one = Tri(x, x * k, x * k * k); val two = Tri(x * k, x * k * k, x * k * k * k); val a: List<P>; val b: List<P>; val span: Span
    init { // Each plate lies its own way round, and they lie one above the other or side by side, whichever shows them larger on a tall page.
        fun lay(t: Tri, look: Look): List<P> { val ps = t.ps.let { q -> if (rng.nextBoolean()) q.map { P(-it.x, it.y) } else q }; val c = centroid(ps); return look.pose(ps.map { it - c }, rng) }
        fun need(s: Span) = maxOf((s.hi.x - s.lo.x) / 0.72, s.hi.y - s.lo.y)
        val gap = two.c * 0.17
        val laid = List(4) { val u = lay(one, looks[0]); val v = lay(two, looks[1]); val su = Span.of(u); val sv = Span.of(v)
            listOf(P(sv.mid.x - su.mid.x, sv.hi.y - su.lo.y + gap), P(sv.lo.x - su.hi.x - gap, sv.mid.y - su.mid.y)).map { by -> u.map { it + by } to v } }.flatten().minBy { (p, q) -> need(Span.of(p + q)) }
        a = laid.first; b = laid.second; span = Span.of(a + b) }
    /** Equal parts, one from each plate. */
    val pairs = Part.entries.flatMap { p -> Part.entries.filter { q -> p.pole == q.pole && kotlin.math.abs(one[p] - two[q]) < 1e-6 }.map { p to it } }
    /** The length both have, and the corner it faces on each plate. */
    val shared = Part.CA; val inOne = Part.B; val inTwo = Part.A
    /** The small plate laid into the corner C of the big one. */
    val laid: List<P> get() { val c = b[2]; val to = (b[0] - c).unit; val o = (b[1] - c).unit; return listOf(c + to * one.b, c + o * one.a, c) }
    companion object { fun pick(rng: Random, looks: List<Look> = listOf(Look.PLAIN, Look.PLAIN)) = Make.FIVES.filter { it.first > 50 }.random(rng).let { (x, y, _) -> Five(y / x, x, rng, looks) } } }

/** A bench covered in stitched leather. */
@Composable internal fun Leather() = Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); val r = Random(3); val grain = List(160) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }
    onDrawBehind { for ((i, o) in grain.withIndex()) drawLine(if (i % 2 == 0) Color(0x1A000000) else Color(0x14FFE3C4), o, o + Offset((4 + i % 5) * u, (i % 3 - 1) * 2 * u), 1.6f * u, StrokeCap.Round); var x = 12 * u; while (x < size.width - 12 * u) { for (y in listOf(7 * u, size.height - 7 * u)) drawLine(Color(0x99FFCB7A), Offset(x, y), Offset(x + 9 * u, y), 2.2f * u, StrokeCap.Round); x += 16 * u } } })
/** A steel plate with a brushed face and a bright edge. */
internal fun DrawScope.steel(plot: Plot, ps: List<P>, path: Path, alpha: Float = 1f, warm: Boolean = false) { path.rewind(); ps.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); val face = if (warm) Color(0xFFE3C48F) else Color(0xFFB9C7D1)
    translate(3.dp.toPx(), 6.dp.toPx()) { drawPath(path, Color.Black.copy(alpha = 0.35f * alpha)) }; drawPath(path, face.copy(alpha = alpha)); val b = path.getBounds(); clipPath(path) { var y = b.top; var k = 0; while (y < b.bottom) { drawLine((if (k % 3 == 0) Color.White else Color(0xFF6F808C)).copy(alpha = 0.16f * alpha), Offset(b.left, y), Offset(b.right, y + 5.dp.toPx()), 1.3.dp.toPx()); y += 5.dp.toPx(); k++ } }
    drawPath(path, (if (warm) Color(0xFF6B4A12) else Color(0xFF3B4A55)).copy(alpha = alpha), style = Stroke(2.6.dp.toPx(), join = StrokeJoin.Round)); for (i in 0..2) plot.ink.line(plot.at(ps[i]), plot.at(ps[(i + 1) % 3]), 2.dp.toPx()) }
internal fun DrawScope.steelTags(plot: Plot, ps: List<P>, t: Tri, key: String, parts: Collection<Part> = Part.entries, ink: Color = Color(0xFFFFF4E4), dark: Color = Color(0xFF22303A)): List<Tag> { val m = centroid(ps); return parts.map { p -> val u = ps[(p.i + 1) % 3]; val w = ps[(p.i + 2) % 3]; if (p.pole) onSide(t.show(p), u, w, m, ink, 19f, "$key$p") else cornerTag(plot, ps, p.i, t.show(p), dark, ink, 16f, "$key$p") } }
internal fun spotOf(ps: List<P>, p: Part): P = if (p.pole) mid(ps[(p.i + 1) % 3], ps[(p.i + 2) % 3]) else ps[p.i] + (centroid(ps) - ps[p.i]) * 0.24

private enum class Act { COUNT, HUNT, BET, COVER, FACE, MAKE, LIMIT }
@Composable internal fun FiveSame(stage: Stage) { val t = Hue.bench; val sounds = LocalSounds.current; var f by remember { mutableStateOf(Five.pick(stage.rng, listOf(stage.pose(), stage.pose()))) }; val deep = stage.depth >= 4
    // Depth 2 hunts first; depth 3 says how many equal parts there are, and then has to find them; depth 4 goes straight to the bet, builds a pair of its own, and explains that one.
    var act by remember { mutableStateOf(if (deep) Act.BET else if (stage.depth == 3) Act.COUNT else Act.HUNT) }; var count by remember { mutableIntStateOf(0) }; var misses by remember { mutableIntStateOf(0) }; var held by remember { mutableStateOf<Pair<Int, Part>?>(null) }; var found by remember { mutableStateOf(emptyList<Pair<Part, Part>>()) }; var note by remember { mutableStateOf("") }; var bet by remember { mutableStateOf("") }; var off by remember { mutableStateOf(P.O) }; val lay = rememberEase(0.0, stage.still); var down by remember { mutableStateOf(false) }; var faced by remember { mutableStateOf(emptySet<Int>()) }; var r by remember { mutableStateOf(1.0) }; var kept by remember { mutableStateOf<Double?>(null) }
    fun more() = (5 - found.size).let { "${COUNT[it.coerceAtLeast(0)].replaceFirstChar { c -> c.uppercase() }} more ${if (it == 1) "pair" else "pairs"} to find." }.let { if (count == 0 || found.size > count) it else if (found.isEmpty()) "None of your ${COUNT[count]} yet." else if (found.size < count) "That makes ${COUNT[found.size]} of your ${COUNT[count]}." else "Those are your ${COUNT[count]}, but there is another!" }
    val more = more()
    val s = f.one.show(f.shared); val opens = 1 + r <= r * r + 1e-9; fun size(n: Int) = num(60 * Math.pow(r, n - 1.0))
    val say = when (act) {
        Act.COUNT -> "How many of the six parts of one plate have an equal on the other?"
        Act.HUNT -> if (found.size == 5) (if (count == 0) "Five parts of one are equal to five parts of the other." else if (count == 5) "Five, as you said: five parts of one are equal to five of the other." else "You said ${COUNT[count]}, but five parts of one are equal to five of the other.") else if (count > 0 && note.isEmpty()) "Find your ${COUNT[count]} pairs. Tap a side or corner of one plate, then its equal on the other." else note.ifEmpty { "Hunt for equal parts. Tap a side or corner of one plate, then its equal on the other." }
        Act.BET -> if (deep) "These two plates have five equal parts. Would one plate cover the other?" else "Five of the six parts are the same. So would one plate cover the other?"
        Act.COVER -> if (!down) "Slide the small plate onto the big one." else (if (bet == "same") "You said they match, but one plate is bigger." else "They differ, as you said: one plate is bigger.") + " Yet all three corners and two lengths are equal!"
        Act.FACE -> if (faced.size < 2) note.ifEmpty { "Both plates have a side of $s. On each plate, tap the corner that this side faces." } else "The $s faces ${f.one.show(f.inOne)} on one plate and ${f.two.show(f.inTwo)} on the other. Equal parts must also sit in matching places."
        Act.MAKE -> if (r < 1.04) "Now make a pair of your own. Slide the knob: each side is the one before it, stretched." else if (opens) "${size(0)} and ${size(1)} cannot reach the ends of ${size(2)}, so there is no such plate. Slide back a little." else "Yours share five parts: three corners, ${size(1)} and ${size(2)}. The last sides are ${size(0)} and ${size(3)}."
        Act.LIMIT -> if (opens) "${size(0)} and ${size(1)} together are not longer than ${size(2)}, so the ends cannot meet. Here no such plate exists." else "How far can you stretch? Slide on until it goes wrong." }
    fun tap(plate: Int, p: Part) { if (act == Act.FACE) { if (p.pole) return; val want = if (plate == 0) f.inOne else f.inTwo; if (p == want) { sounds.rung(faced.size); faced = faced + plate; note = "" } else { sounds.thud(); note = "The side of $s ends at that corner. Which corner lies across from it?" }; return }
        val h = held; if (h == null || h.first == plate) { held = plate to p; note = "Now find ${(if (plate == 0) f.one else f.two).show(p)} on the other plate."; sounds.pop(); return }
        val pair = if (plate == 0) p to h.second else h.second to p; held = null
        if (pair in found) { note = "You have that pair already. $more"; return }
        if (pair in f.pairs) { found = found + pair; note = if (found.size < 5) "Both plates have ${f.one.show(pair.first)}. " + (if (found.size == 1) "Are there more equal parts?" else more()) else ""; sounds.rung(found.size) } else { misses++; note = "${f.one.show(pair.first)} and ${f.two.show(pair.second)} are not equal. $more"; sounds.thud() } }
    fun cover() { if (down) return; down = true; lay.go(1.0, 800) { sounds.thud() } }
    Place(t, say, "", 62, pad = { when (act) {
        Act.COUNT -> Line(6) { for (k in 2..6) Card("$k", size = 20) { count = k; act = Act.HUNT } }
        Act.HUNT -> if (found.size == 5) Go(t, "So are they the same?") { act = Act.BET; stage.asked() } else if (misses >= 3) Card("Show me a pair") { held = null; val p = f.pairs.first { it !in found }; found = found + p; sounds.pop(); note = if (found.size < 5) "Both plates have ${f.one.show(p.first)}. ${more()}" else "" } else Unit
        Act.BET -> Line { for ((a, text) in listOf("same" to "Yes, they match", "different" to "No, they differ")) Card(text) { bet = a; val q = SameOrNot(SameOrNot.How.FIVE, f.one, f.two, 0.0, false, Part.entries.toSet(), listOf(0, 1, 2)); stage.answered(q, a, guess = 0.5, look = Look.of(f.a, others = 1), stage = q.deep); act = Act.COVER } }
        Act.COVER -> if (!down) Card("Lay it on") { cover() } else Go(t, if (deep) "Make my own pair" else "How can that be?", !lay.busy) { note = ""; if (deep) act = Act.MAKE else { act = Act.FACE; off = P.O; lay.go(0.0, 700) } }
        Act.FACE -> if (faced.size == 2) Go(t, if (stage.depth == 3) "Make my own pair" else "Keep this") { if (stage.depth == 3) act = Act.MAKE else stage.done(keep(f, kept)) }
        Act.MAKE, Act.LIMIT -> { Stretch(r, act.name) { r = it }
            if (act == Act.MAKE) Go(t, if (deep) "This is my pair" else "Keep this", r > 1.09 && !opens) { kept = r; if (deep) act = Act.LIMIT else stage.done(keep(f, r)) }
            // The learner's own pair is the one to be explained.
            else Go(t, "Back to my pair", opens) { val k = kept!!; f = Five(k, 60 / k, stage.rng, listOf(stage.pose(), stage.pose())); down = false; off = P.O; lay.set(0.0); act = Act.FACE } } } }) { size ->
        Leather(); if (act == Act.MAKE || act == Act.LIMIT) Own(size, r, act.name) else Plates(size, f, act, held, found, faced, off, lay, down, ::tap, { off += it }, { if ((f.a.middle + off far f.laid.middle) < f.two.c * 0.32) cover() }) } }
private fun keep(f: Five, r: Double?) = Keepsake("Equal parts must sit in matching places. Five equal parts are not enough.", "", if (r == null) "${f.one} and ${f.two}: the corners match too, yet one is bigger." else "My own pair: ${num(60 / r)}, 60, ${num(60 * r)} and 60, ${num(60 * r)}, ${num(60 * r * r)}.")

@Composable private fun BoxScope.Plates(size: Size, f: Five, act: Act, held: Pair<Int, Part>?, found: List<Pair<Part, Part>>, faced: Set<Int>, off: P, lay: Ease, down: Boolean, onTap: (Int, Part) -> Unit, onDrag: (P) -> Unit, onDrop: () -> Unit) { val names = rememberNames(); val set = rememberGeo(); val pa = remember { Path() }; val pb = remember { Path() }; val edge = with(LocalDensity.current) { 10.dp.toPx() + 30.sp.toPx() }; val plot = remember(size, f, edge) { Plot.fit(f.span, size, edge) }; val glide = remember(down, act == Act.FACE) { Glide(f.a.moved(off), f.laid) }
    val a = if (down) glide.at(lay.v) else f.a.moved(off); val hot = Color(0xFFD9360B)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two steel plates. One has sides ${f.one}, the other ${f.two}." + if (down && act == Act.COVER) " The small one lies inside the big one." else ""; shows(Seen(act.name, plot::at, f, a)) }
        .fingerFor(act, onDown = { act == Act.COVER && !down }, onMove = { o, by -> onDrag(plot.back(o) - plot.back(o - by)) }, onUp = { _, tapped -> if (!tapped) onDrop() })) { plot.ink.clear(); steel(plot, f.b, pb); steel(plot, a, pa, warm = true, alpha = if (act == Act.COVER) 0.93f else 1f)
        fun mark(ps: List<P>, p: Part, c: Color) { val u = ps[(p.i + 1) % 3]; val w = ps[(p.i + 2) % 3]; if (p.pole) side(plot, u, w, c, 6.dp) else corner(plot, u, ps[p.i], w, c) }
        held?.let { (n, p) -> mark(if (n == 0) a else f.b, p, hot) }
        if (act == Act.FACE) { mark(a, f.shared, hot); mark(f.b, Part.BC, hot); for (n in faced) { val ps = if (n == 0) a else f.b; val p = if (n == 0) f.inOne else f.inTwo; mark(ps, p, hot); val m = spotOf(ps, p.faces); arrow(plot, m, m + (ps[p.i] - m) * 0.6, hot) } }
        val face = act == Act.FACE; val corners = listOf(Part.A, Part.B, Part.C); val tags = steelTags(plot, a, f.one, "a", if (face) corners + f.shared else Part.entries, dark = Color(0xFF3F2B08)) + steelTags(plot, f.b, f.two, "b", if (face) corners + Part.BC else Part.entries); val flies = act == Act.FACE && lay.v > 0.01; if (flies) Unit else if (!(act == Act.COVER && down)) names(plot, names, tags, Color(0x00FFFFFF)) else names(plot, names, steelTags(plot, f.b, f.two, "b", listOf(Part.AB)) + onSide(f.one.show(Part.AB), a[0], a[1], f.b[2], Color(0xFF3F2B08), 19f, "small"), Color(0x00FFFFFF))
        // Each found pair carries the same little number on both plates.
        if (act == Act.HUNT || act == Act.BET) found.forEachIndexed { i, (p, q) -> for ((ps, x) in listOf(a to p, f.b to q)) { val m = plot.at(ps[x.i]).let { far -> if (!x.pole) far else { val u = plot.at(ps[(x.i + 1) % 3]); val s = plot.at(ps[(x.i + 2) % 3]) - u; val n = Offset(-s.y, s.x) / s.getDistance(); val away = if (n.x * (far.x - u.x) + n.y * (far.y - u.y) > 0) -9.dp.toPx() else 9.dp.toPx(); u + s * 0.25f + n * away } }; drawCircle(Color(0xFF7D1D3F), 10.dp.toPx(), m); drawCircle(Color.White, 10.dp.toPx(), m, style = Stroke(1.5.dp.toPx())); geo(set, "${i + 1}", m, display(14.sp, Color.White)) } } }
    if (act == Act.HUNT && found.size < 5 || act == Act.FACE && faced.size < 2) for (n in 0..1) for (p in Part.entries) if (act == Act.HUNT || !p.pole) Spot((if (n == 0) "Small plate: " else "Big plate: ") + (if (p.pole) "side " else "corner ") + (if (n == 0) f.one else f.two).show(p), plot.at(spotOf(if (n == 0) a else f.b, p)), if (p.pole) 50.dp else 52.dp) { onTap(n, p) } }

/** The learner's own two plates for a stretch of [r]. When the short sides cannot meet they lie there, apart. */
@Composable private fun BoxScope.Own(size: Size, r: Double, beat: String) { val names = rememberNames(); val pa = remember { Path() }; val pb = remember { Path() }; val open = 1 + r <= r * r + 1e-9; val s = List(4) { 60 * Math.pow(r, it - 1.0) }; val wide = 162.0; val plot = remember(size) { Plot.fit(Span(P(-wide / 2, -72.0), P(wide / 2, 72.0)), size, 8f) }
    fun put(n: Int): List<P>? { if (open) return null; val t = Tri(s[n], s[n + 1], s[n + 2]); val ps = t.ps; val y = if (n == 0) 14.0 else -62.0; return ps.map { it + P(-t.c / 2, y) } }
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (open) "The two short sides lie flat and do not meet." else "Your two plates: ${s.take(3).joinToString { num(it) }} and ${s.drop(1).joinToString { num(it) }}."; shows(Seen(beat, plot::at, r)) }) { plot.ink.clear(); val tags = ArrayList<Tag>()
        for (n in 0..1) { val ps = put(n); if (ps != null) { steel(plot, ps, if (n == 0) pa else pb, warm = n == 0); tags += steelTags(plot, ps, Tri(s[n], s[n + 1], s[n + 2]), "$n", dark = if (n == 0) Color(0xFF3F2B08) else Color(0xFF22303A)) }
            else if (n == 0) { val k = wide * 0.86 / s[2]; val l = P(-s[2] * k / 2, 0.0); val e = P(s[2] * k / 2, 0.0); pole(plot, l, e, true, 9.dp, Color(0xFF6E7F8A), clamp = false); pole(plot, l + P(0, 8), l + P(s[1] * k, 8.0), true, 9.dp, Color(0xFFC79A4A), clamp = false); pole(plot, e + P(-s[0] * k, 16.0), e + P(0, 16), true, 9.dp, Color(0xFFC79A4A), clamp = false); tags += onSide(num(s[2]), l, e, P(0, 9), Color.White, 19f, "l"); tags += onSide(num(s[1]), l + P(0, 8), l + P(s[1] * k, 8.0), P(0, 0), Color.White, 17f, "m"); tags += onSide(num(s[0]), e + P(-s[0] * k, 16.0), e + P(0, 16), P(0, 0), Color.White, 17f, "s") } }
        names(plot, names, tags, Color(0x00FFFFFF)) } }

/** A knob on a rail: how much longer each side is than the one before. */
@Composable private fun Stretch(r: Double, step: String, onSet: (Double) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { fun snap(v: Double) = (round(v * 20) / 20).coerceIn(1.0, 1.75)
    var wide by remember { mutableIntStateOf(1) }; val pad = with(LocalDensity.current) { 20.dp.toPx() }
    Card("Less", on = r > 1.001) { onSet(snap(r - 0.05)) }
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Geo("each side × ${num2(r)}", style = display(17.sp, Hue.bench.ink, FontWeight.Bold))
        Canvas(Modifier.fillMaxWidth().height(48.dp).onSizeChanged { wide = it.width }.testTag("knob").semantics { contentDescription = "Stretch: each side is ${num2(r)} times the one before, step $step" }.finger({ true }, { o, _ -> onSet(snap(1 + 0.75 * (o.x - pad) / (wide - 2 * pad))) }, { o, _ -> onSet(snap(1 + 0.75 * (o.x - pad) / (wide - 2 * pad))) })) { val x = pad + ((r - 1) / 0.75).toFloat() * (size.width - 2 * pad); drawLine(Color(0xFF2B160B), Offset(pad, center.y), Offset(size.width - pad, center.y), 8.dp.toPx(), StrokeCap.Round); drawLine(Hue.bench.key, Offset(pad, center.y), Offset(x, center.y), 4.dp.toPx(), StrokeCap.Round); drawCircle(Color.White, 15.dp.toPx(), Offset(x, center.y)); drawCircle(Color(0xFF7D1D3F), 10.dp.toPx(), Offset(x, center.y)) } }
    Card("More", on = r < 1.749) { onSet(snap(r + 0.05)) } }
private fun num2(v: Double) = (round(v * 100) / 100).toString()
