package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.abs
import kotlin.random.Random

// "The letters say how to land": a painted triangle on a landing pad, and its twin, a plate that flies home corner by corner in the order of its letters.

/** The painted triangle and its twin, laid out on one page: [pad] at the top left, [plate] at the bottom right. Corner i of one is corner i of the other. */
internal class Landing(val tw: Twins, val letters: String, val twin: String, look: Look? = null, rng: Random = Random(1)) { val pad: List<P>; val plate: List<P>; val span: Span
    init { val a = look?.let { l -> l.pose(tw.one, rng).let { q -> val c = centroid(q); q.map { it - c } } } ?: tw.one
        // The pose may stand the pad differently; the twin keeps its own turn from it.
        val b = tw.two.map { spin(it, P.O, (a[1] - a[0]).dir - (tw.one[1] - tw.one[0]).dir) }
        // Where the third corner lies before the plate is turned over: that place must be on the page too.
        val also = if (tw.over) listOf(flip(a[2], a[0], a[1])) else emptyList(); pad = a; plate = beside(a, b, also); span = Span.of(pad + plate + also) }
    val page = byPlace(pad, plate); val over = signedArea(pad) * signedArea(plate) < 0
    companion object {
        private fun off(p: P, u: P, v: P): Double { val w = v - u; return p far (u + w * (((p - u) dot w) / (w dot w)).coerceIn(0.0, 1.0)) }
        private fun out(x: List<P>, y: List<P>, by: Double) = x.all { p -> y.indices.all { off(p, y[it], y[(it + 1) % y.size]) >= by } && !holds(y, p) }
        /** The second figure pushed up to the first, as near as the sizes between them allow, from the side (down or right) where both come out largest on a tall page. */
        fun beside(a: List<P>, b: List<P>, also: List<P> = emptyList()): List<P> { val x = Span.of(a); val y = Span.of(b); val tall = x.hi.y - x.lo.y + y.hi.y - y.lo.y; val gap = tall * 0.13; val ca = centroid(a); val at = b.map { it + ca - centroid(b) }; val reach = a.maxOf { it far ca } + at.maxOf { it far ca } + gap; val hop = reach / 40; var best = at; var cost = Double.MAX_VALUE
            for (k in 0..14) { val dir = P.polar(1.0, -170.0 + k * 13.5); var d = reach; while (d > hop && clear(a, at.map { it + dir * (d - hop) }, gap)) d -= hop; val q = at.map { it + dir * d }; val s = Span.of(a + q + also); val need = maxOf((s.hi.x - s.lo.x) / 0.8, s.hi.y - s.lo.y); if (need < cost - 1e-9) { cost = need; best = q } }; return best }
        /** At least [by] between every corner of one and every side of the other, and neither over the other. */
        fun clear(a: List<P>, b: List<P>, by: Double) = out(a, b, by) && out(b, a, by) } }

/** The same turn, between -180 and 180. */ private fun turnTo(d: Double) = ((d + 540) % 360 + 360) % 360 - 180
/** The plate's flight: corner o0 to A, then turned until o1 points to B, then turned over if that brings o2 to C's side. */
internal class Flight(private val l: Landing, val order: List<Int>) { val at: List<List<P>> = buildList { add(l.plate); if (order.isNotEmpty()) add(last().let { ps -> val by = l.pad[0] - ps[order[0]]; turnedIn(ps.map { it + by }, l.pad[0]) })
        if (order.size > 1) add(last().let { ps -> val by = (l.pad[1] - l.pad[0]).dir - (ps[order[1]] - ps[order[0]]).dir; ps.map { spin(it, l.pad[0], if (by > 180) by - 360 else if (by < -180) by + 360 else by) } })
        if (order.size > 2) add(last().let { ps -> val c = (l.pad[1] - l.pad[0]) cross (l.pad[2] - l.pad[0]); val mine = (l.pad[1] - l.pad[0]) cross (ps[order[2]] - l.pad[0]); if (c * mine < 0) ps.map { flip(it, l.pad[0], l.pad[1]) } else ps }) }
    val home get() = order == listOf(0, 1, 2)
    /** The first place on the pad where the wrong corner has come to lie. */ val miss get() = order.indices.firstOrNull { order[it] != it }
    /** One corner lies on [q], so the plate may still turn about it: as little as keeps all of it on the page, and not yet onto the pad. */
    private fun turnedIn(ps: List<P>, q: P): List<P> { val s = l.span; fun out(p: P) = maxOf(s.lo.x - p.x, 0.0, p.x - s.hi.x) + maxOf(s.lo.y - p.y, 0.0, p.y - s.hi.y)
        return (0..23).map { k -> val d = (if (k % 2 == 0) 1 else -1) * ((k + 1) / 2) * 15.0; val r = ps.map { spin(it, q, d) }; val near = r.filter { it far q > 1e-6 }.minOf { c -> abs(turnTo((c - q).dir - (l.pad[1] - q).dir)) }; r to r.sumOf(::out) * 40 + abs(d) / 15 + (if (holds(l.pad, centroid(r))) 6 else 0) + (if (near < 14) 8 else 0) }.minBy { it.second }.first } }

/** Asphalt with painted rings and a runway edge. */
@Composable internal fun Tarmac(plot: Plot, on: P) = Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); val r = Random(9); val grit = List(140) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }; val c = plot.at(on)
    onDrawBehind { for (o in grit) drawCircle(Color(0x22FFFFFF), 1.1f * u, o); drawCircle(Color(0x24FFE14D), 118 * u, c, style = Stroke(9 * u)); drawCircle(Color(0x1AFFE14D), 158 * u, c, style = Stroke(3 * u)); for (k in 0..11) { val y = size.height * (k + 0.5f) / 12; drawLine(Color(0x55FFE14D), Offset(5 * u, y - 8 * u), Offset(5 * u, y + 8 * u), 4 * u); drawLine(Color(0x55FFE14D), Offset(size.width - 5 * u, y - 8 * u), Offset(size.width - 5 * u, y + 8 * u), 4 * u) } } })
/** The painted triangle. */
internal fun DrawScope.stencil(plot: Plot, ps: List<P>, show: Set<Part>, hot: Set<Part> = emptySet()) { for (i in 0..2) if (Part.corner(i) in show || Part.corner(i) in hot) corner(plot, ps[(i + 1) % 3], ps[i], ps[(i + 2) % 3], if (Part.corner(i) in hot) Hue.pad.glow else Color.White)
    for (i in 0..2) { val a = ps[(i + 1) % 3]; val b = ps[(i + 2) % 3]; side(plot, a, b, if (Part.entries[i] in hot) Hue.pad.glow else Color.White, if (Part.entries[i] in hot) 8.dp else 5.dp) } }
/** The plate: orange above, blue below, so turning over can be seen. */
internal fun DrawScope.slab(plot: Plot, ps: List<P>, front: Boolean, path: Path, hot: Set<Part> = emptySet(), up: Color = Color(0xFFF59A32), down: Color = Color(0xFF58B3E8), alpha: Float = 1f) { val face = if (front) up else down; path.rewind(); ps.forEachIndexed { i, p -> val o = plot.at(p); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close()
    translate(2.5.dp.toPx(), 5.dp.toPx()) { drawPath(path, Color.Black.copy(alpha = 0.32f * alpha)) }; drawPath(path, face.copy(alpha = alpha)); drawPath(path, lerp(face, Color.Black, 0.55f).copy(alpha = alpha), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
    for (i in 0..2) { val c = plot.at(ps[i]) + (plot.at(centroid(ps)) - plot.at(ps[i])) * 0.12f; drawCircle(lerp(face, Color.Black, 0.55f).copy(alpha = alpha), 2.4.dp.toPx(), c); val a = ps[(i + 1) % 3]; val b = ps[(i + 2) % 3]; plot.ink.line(plot.at(a), plot.at(b), 1.5.dp.toPx())
        if (Part.entries[i] in hot) side(plot, a, b, Color(0xFF8C1230), 6.dp); if (Part.corner(i) in hot) corner(plot, a, ps[i], b, Color(0xFF8C1230)) } }
internal fun DrawScope.plateTags(plot: Plot, ps: List<P>, letters: String, t: Tri, show: Set<Part>, ink: Color, key: String, blank: Part? = null, size: Float = 21f, inner: Color = ink): List<Tag> { val m = centroid(ps); val out = ArrayList<Tag>(); for (i in 0..2) out += name("${letters[i]}", ps[i], ink, size, key + "n$i")
    for (p in Part.entries) { val s = if (p == blank) "?" else if (p in show) t.show(p) else continue; val u = ps[(p.i + 1) % 3]; val w = ps[(p.i + 2) % 3]; out += if (p.pole) onSide(s, u, w, m, if (p == blank) Hue.pad.glow else ink, 19f, "${key}s${p.i}") else (if (p == blank) Hue.pad.glow else ink).let { cornerTag(plot, ps, p.i, s, inner, it, 16f, "${key}c${p.i}") } }; return out }

/** The pad and its twin. [flown]: how far along the flight, 0 to 3. Corners of the plate can be tapped when [onCorner] is given, parts of the pad when [onPart] is. */
@Composable internal fun BoxScope.PadScene(size: Size, l: Landing, show: Set<Part>, plateShow: Set<Part>, flown: Double, flight: Flight, beat: String, blank: Part? = null, hot: Part? = null, onCorner: ((Int) -> Unit)? = null, onPart: ((Part) -> Unit)? = null, parts: List<Part> = emptyList()) { val names = rememberNames(); val path = remember { Path() }; val plot = remember(size, l) { Plot.fit(l.span, size, size.width * 0.105f) }; val glides = remember(flight) { flight.at.zipWithNext { a, b -> Glide(a, b) } }; val k = flown.toInt().coerceAtMost(glides.size - 1)
    val now = if (glides.isEmpty()) l.plate else glides[k.coerceAtLeast(0)].at(flown - k)
    val frontIs = signedArea(l.pad) > 0
    Tarmac(plot, l.pad.middle)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Triangle ${l.letters} is painted on the ground. Plate ${l.twin} " + (if (flown <= 0) "lies beside it, turned${if (l.over) " over" else ""}." else if (flown >= 3 && flight.home) "covers it." else "is on its way to it."); shows(Seen(beat, plot::at, l, now)) }) { plot.ink.clear(); val gone = flown >= 3 && flight.home
        stencil(plot, l.pad, show, setOfNotNull(hot)); slab(plot, now, (signedArea(now) > 0) == frontIs, path, setOfNotNull(blank).takeIf { flown <= 0 } ?: emptySet(), alpha = if (flown > 0) 0.86f else 1f)
        val tags = ArrayList<Tag>(); val miss = if (flown >= 3) flight.miss else null; val poles = Part.AB in show
        // One on top of the other, the same sizes would stand twice. A wrong landing shows only the corner where it goes wrong.
        fun at(i: Int) = if (poles) setOf(Part.entries[(i + 1) % 3], Part.entries[(i + 2) % 3]) else setOf(Part.corner(i))
        val mine = if (miss != null) at(miss) else if (plateShow.isNotEmpty() && (centroid(now) far centroid(l.pad)) < l.tw.t.c * 0.08) emptySet() else show
        if (!gone) tags += plateTags(plot, l.pad, l.letters, l.tw.t, mine, Color.White, "a"); tags += plateTags(plot, now, l.twin, l.tw.t, if (gone) show else if (miss != null) at(flight.order[miss]) else plateShow, Color(0xFFFFE9C8), "b", blank.takeIf { !gone }, inner = Color(0xFF231811)); names(plot, names, tags, Hue.pad.low) }
    if (onCorner != null) for (i in 0..2) Spot("Corner ${l.twin[i]} of the plate", plot.at(now[i])) { onCorner(i) }
    if (onPart != null) for (p in parts) Spot(if (p.pole) "Side ${p.say(l.letters)}, ${l.tw.t.show(p)}" else "Corner ${l.letters[p.i]}, ${l.tw.t.show(p)}", plot.at(if (p.pole) mid(l.pad[(p.i + 1) % 3], l.pad[(p.i + 2) % 3]) else l.pad[p.i] + (centroid(l.pad) - l.pad[p.i]) * 0.2), 56.dp) { onPart(p) } }

/** "△ABC ≅ △P??": the name grows as corners land. */
@Composable internal fun Match(l: String, r: String, known: Int, t: Tone, size: Int = 26) = Geo("△$l ≅ △" + (0..2).joinToString("") { if (it < known) "${r[it]}" else "?" }, Modifier.background(t.ink.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 4.dp), display(size.sp, t.ink))

private enum class Part3 { WATCH, FILL, ALL, SIDE, NAMES }
@Composable internal fun LandIt(stage: Stage) { val t = Hue.pad; val deep = stage.depth >= 3; val sounds = LocalSounds.current
    val rounds = remember { if (deep) listOf(Part3.ALL, Part3.SIDE, Part3.NAMES, Part3.NAMES) else listOf(Part3.WATCH, Part3.FILL, Part3.ALL, Part3.SIDE, Part3.NAMES) }
    var at by remember { mutableIntStateOf(0) }; val round = rounds[at]
    // A new pair for every round. The first is only turned; the one to do alone is turned over.
    val land = remember(at) { val over = when (round) { Part3.WATCH -> false; Part3.ALL -> true; else -> null }; val q = Make.whatMatches(stage.rng, stage.world, false, over, trap = round == Part3.SIDE, side = round == Part3.SIDE); Landing(q.tw, q.names, q.twin, stage.pose(), stage.rng) to q }
    val l = land.first; val q = land.second; val names = remember(at) { if (round == Part3.NAMES) Make.whatMatches(stage.rng, stage.world, true).let { if (deep && at == 3 && it.ask.pole) WhatMatches(it.tw, it.names, it.twin, Part.corner(stage.rng.nextInt(3)), false, true, it.kit) else it } else null }
    var order by remember(at) { mutableStateOf(if (round == Part3.FILL) listOf(0) else emptyList()) }; val fly = rememberEase(if (round == Part3.FILL) 1.0 else 0.0, stage.still, at); var pick by remember(at) { mutableStateOf<Part?>(null) }; var said by remember(at) { mutableStateOf<String?>(null) }; var slips by remember { mutableIntStateOf(0) }
    val flight = remember(at, order, pick != null) { Flight(l, if (round == Part3.SIDE && pick != null) listOf(0, 1, 2) else order) }; val full = order.size == 3; val home = full && flight.home; val down = fly.v >= 3
    fun tap(i: Int) { if (i in order || full || fly.busy) return; sounds.rung(order.size); order = order + i; fly.go(order.size * 1.0, 650) { if (order.size == 3) { if (order == listOf(0, 1, 2)) sounds.good() else { sounds.thud(); slips++ } } } }
    val corners = setOf(Part.A, Part.B, Part.C); val sides = setOf(Part.AB, Part.BC, Part.CA); val show = if (round == Part3.SIDE) sides else if (deep) sides else corners
    val bad = order.indices.firstOrNull { order[it] != it }; val tri = l.tw.t
    fun wrong(): String { val i = bad ?: return ""; val j = order[i]; return if (deep) "${l.twin[j]} landed on ${l.letters[i]}. But ${l.letters[i]} lies between ${tri.show(Part.entries[(i + 1) % 3])} and ${tri.show(Part.entries[(i + 2) % 3])}, and ${l.twin[j]} does not." else "${l.twin[j]} landed on ${l.letters[i]}. But ${l.letters[i]} is ${tri.show(Part.corner(i))}, and ${l.twin[j]} is ${tri.show(Part.corner(j))}." }
    val beat = "$round$at"
    if (names != null) { val done = said != null; Place(t, if (!done) "No picture this time. Which ${if (names.ask.pole) "side" else "corner"} of the second one equals ${names.ask.say(names.names)}?" else if (said == names.answer) "Yes: read both names in the same order." else "The order tells: ${names.ask.say(names.names)} and ${names.ask.say(names.twin)} stand in the same places.", "", 70, pad = { if (done) Go(t, if (at < rounds.lastIndex) "One more" else "Keep this") { if (at < rounds.lastIndex) at++ else stage.done(Keepsake("The order of the letters tells which parts match.", "△${names.names} ≅ △${names.twin}", "So ${names.ask.say(names.names)} = ${names.ask.say(names.twin)}. I landed a turned-over plate by its letters.")) } }) { Names(names, t, said) { said = it; stage.answered(names, it, guess = 1 / 3.0, stage = names.deep); if (it == names.answer) sounds.good() else sounds.thud() } }; return }
    val say = when (round) { Part3.WATCH -> when (order.size) { 0 -> "This plate is the twin of the painted triangle. Its name says how it lands: ${l.twin[0]} goes first, onto ${l.letters[0]}." ; 1 -> "Next comes ${l.twin[1]}. It turns towards ${l.letters[1]}."; 2 -> "Last comes ${l.twin[2]}. It lies on ${l.letters[2]} already!"; else -> "It covers. First on first, second on second, third on third." }
        Part3.FILL, Part3.ALL -> if (home && down) (if (l.over) "It turned over, and it covers. Same triangle, read in the right order." else "It covers. You read the corners in the right order.") else if (full && down) wrong() else if (order.isEmpty()) "Tap the corner of the plate that belongs on ${l.letters[0]}." else if (full) "Will it cover?" else "${l.twin[order.last()]} is on its way to ${l.letters[order.lastIndex]}. Which corner belongs on ${l.letters[order.size]}?"
        else -> if (pick == null) "How long is ${q.ask.say(l.twin)}? Tap the side of the painted triangle that it will cover." else if (tri.show(pick!!) == q.answer) "Yes. ${q.ask.say(l.twin)} covers ${q.ask.say(l.letters)}: ${q.answer}." else "${q.ask.say(l.twin)} lands on ${q.ask.say(l.letters)}, so it is ${q.answer}. ${pick!!.say(l.letters)} only stood in the same place on the page.".let { s -> if (q.bugAnswers[Bug.PLACE] == tri.show(pick!!)) s else "${q.ask.say(l.twin)} lands on ${q.ask.say(l.letters)}, so it is ${q.answer}. Read both names in the same order." } }
    Place(t, say, "", 118, pad = { Match(l.letters, l.twin, if (round == Part3.SIDE || round == Part3.WATCH) 3 else order.size, t)
        when (round) { Part3.WATCH -> if (order.size < 3) Go(t, listOf("Fly ${l.twin[0]} to ${l.letters[0]}", "Turn ${l.twin[1]} to ${l.letters[1]}", "Press it down")[order.size], !fly.busy) { tap(order.size) } else Go(t, "Now I fly one", down) { at++ }
            Part3.SIDE -> if (pick != null) Go(t, "Next", down) { at++ }
            else -> if (full && down) { if (home) Go(t, if (round == Part3.FILL) "Do a whole one" else "Next") { at++ } else Go(t, "Lift it off") { order = if (round == Part3.FILL) listOf(0) else emptyList(); fly.set(order.size * 1.0) } } } }) { size ->
        PadScene(size, l, show, if (round == Part3.SIDE) emptySet() else show, fly.v, flight, beat, if (round == Part3.SIDE) q.ask else null, if (round == Part3.SIDE && pick != null) q.ask else null, if (round != Part3.WATCH && round != Part3.SIDE && !full) ::tap else null,
            if (round == Part3.SIDE && pick == null) { p -> pick = p; stage.answered(q, tri.show(p), guess = 1 / 3.0, look = Look.of(l.plate, others = 1), stage = q.deep, turned = l.tw.turned); if (tri.show(p) == q.answer) sounds.good() else sounds.thud(); fly.go(3.0, 1700) } else null, sides.toList()) } }

/** Two names, one above the other. The asked part is marked in the first; its letters are picked from the second. */
@Composable internal fun BoxScope.Names(q: WhatMatches, t: Tone, said: String?, onSay: (String) -> Unit) { var picked by remember(q) { mutableStateOf(emptySet<Int>()) }; val need = if (q.ask.pole) 2 else 1; val asked = if (q.ask.pole) setOf((q.ask.i + 1) % 3, (q.ask.i + 2) % 3) else setOf(q.ask.i); val given = q.names.toList(); val other = q.twin.toList()
    Column(Modifier.align(Alignment.Center).testTag("scene"), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Geo("△", style = display(34.sp, t.ink)); for (i in 0..2) Tile("${given[i]}", if (i in asked) t.glow else t.ink.copy(alpha = 0.14f), if (i in asked) t.keyInk else t.ink, null) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Geo("≅", Modifier.padding(horizontal = 6.dp), display(34.sp, t.ink)); if (said != null) Canvas(Modifier.size(208.dp, 26.dp)) { for (i in asked) { val x = size.width * (i * 2 + 1) / 6; drawLine(t.glow, Offset(x, 0f), Offset(x, size.height), 4.dp.toPx(), StrokeCap.Round) } } else Box(Modifier.size(208.dp, 26.dp)) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Geo("△", style = display(34.sp, t.ink)); for (i in 0..2) Tile("${other[i]}", if (i in picked) Color(0xFFFFFDF8) else if (said != null && i in asked) t.glow else t.ink.copy(alpha = 0.14f), if (i in picked) Hue.dark else if (said != null && i in asked) t.keyInk else t.ink, if (said != null) null else { { val s = if (i in picked) picked - i else picked + i; picked = s; if (s.size == need) onSay(s.map { other[it] }.sorted().joinToString("")) } }) }
        Geo(if (said == null) (if (need == 2) "Tap its two letters." else "Tap its letter.") else "${q.ask.say(q.names)} = ${q.ask.say(q.twin)}", Modifier.padding(top = 6.dp), display(24.sp, t.ink)) } }
@Composable private fun Tile(s: String, ground: Color, ink: Color, onTap: (() -> Unit)?) { val shape = RoundedCornerShape(14.dp); if (onTap == null) Box(Modifier.size(64.dp).background(ground, shape), Alignment.Center) { Geo(s, style = display(34.sp, ink)) } else Press(onTap, Modifier.size(64.dp).semantics { contentDescription = "Letter $s" }, color = ground, shape = shape, border = ink.copy(alpha = 0.5f), borderWidth = 1.5.dp) { Box(Modifier.size(64.dp).border(0.dp, Color.Transparent), Alignment.Center) { Geo(s, style = display(34.sp, ink)) } } }
