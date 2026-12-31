package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// One short experience for each wrong idea: do the thing the idea forbids, see it, then one fresh question that the idea gets wrong.

@Composable internal fun Mend(stage: Stage, bug: String) { var asking by remember { mutableStateOf(false) }; val q = remember { Make.showing(bug, stage.rng, stage.world) }; val ask = { asking = true }
    val keep = when (bug) { Bug.ANY -> Keepsake("Three tight parts are not always enough. Three corners let it grow.", "AAA", "I pulled a frame bigger, and all three corners stayed."); Bug.CORNERS -> Keepsake("Equal corners give the same shape, not the same size.", "AAA", "One set square fitted into every corner of a bigger one."); Bug.LOOSE -> Keepsake("Two sides and a corner: look whether the corner lies between them.", "SAS, not SSA", "I swung one pole to two places on the line."); Bug.SIX -> Keepsake("Three well-placed clamps hold all six parts.", "3, not 6", "I took off three clamps, and it stayed stiff.")
        Bug.PLACE -> Keepsake("Match parts by the order of the letters, not by where they stand on the page.", "△ABC ≅ △PQR", "I flew a turned plate home by its name."); Bug.COUNT -> Keepsake("Equal parts count only when they sit in matching places.", "", "Side by side, longest to longest, not one pair was equal."); Bug.MIRROR -> Keepsake("A triangle turned over is still the same triangle.", "≅", "I turned a plate over, and it covered."); else -> Keepsake("A triangle holds with its sides alone. A frame of four or more poles leans.", "4 poles: 1 more", "I pushed a square frame over, then held it with one more part.") }
    if (asking) { val end: (Boolean) -> Unit = { stage.done(keep) }; when (q) { is HowMany -> HowManyAsk(stage, q, Hue.fair, onDone = end); is WhatMatches -> MatchAsk(stage, q, Hue.pad, onDone = end); is SameOrNot -> SameAsk(stage, q, Hue.glass, onDone = end); is ThirdPart -> ThirdAsk(stage, q, Hue.fair, end); is Fewest -> FewestAsk(stage, q, Hue.field, onDone = end); else -> stage.done(keep) } }
    else when (bug) { Bug.ANY -> Swell(stage, ask); Bug.CORNERS -> SetSquares(stage, ask); Bug.LOOSE -> TwoPlaces(stage, ask); Bug.SIX -> Loosen(stage, ask); Bug.PLACE -> FlyHome(stage, ask); Bug.COUNT -> SideBySide(stage, ask); Bug.MIRROR -> TurnOver(stage, ask); else -> BareRing(stage, Hue.yard, "All four poles of this window frame are tight. Push a corner: does it hold?", "One question") { ask() } } }

/** any-three: three tight corners, and the frame swells. */
@Composable private fun Swell(stage: Stage, onAsk: () -> Unit) { val rig = rememberRig(stage, setOf(Part.A, Part.B, Part.C)); val t = Hue.fair; val sounds = LocalSounds.current; var big by remember { mutableStateOf<List<P>?>(null) }; var stop by remember { mutableStateOf(false) }; val held = rig.stiff && rig.pulls > 0
    Place(t, when { big == null -> "All three corners are tight. Can you pull the frame until it no longer fits the cloth?"; !stop -> "All three corners still measure the same, yet it does not fit. The size was never held."; held -> "Stiff! With one pole tight, the size is held too."; rig.stiff -> "Now pull it, or shake it."; else -> "Which kind of part would hold the size? Tighten one." }, "", 118, pad = {
        if (big == null) Card("Shake it") { rig.shake(rig.around()) } else if (!stop) Go(t, "Hold its size") { stop = true; rig.rest() } else if (held) Go(t, "One question", onTap = onAsk) else { Clamps(rig, open = { it.pole }) { sounds.pop(); rig.clamp(it) }; if (rig.stiff) Card("Shake it") { rig.shake(rig.around()) } } }) { size -> val plot = rememberPlot(size, rig.home, 5.6)
        RigScene(size, rig, plot, if (big == null) "PULL" else if (!stop) "SEEN" else "HOLD", big == null || stop, onPulled = { if (big == null) { val f = Tri.of(rig.far); if (abs(maxOf(f.a, f.b, f.c) / maxOf(rig.t.a, rig.t.b, rig.t.c) - 1) > 0.07) big = rig.far } }) { val b = big; if (b != null && !stop) { path(plot, b, Hue.roseDark, 5.dp, closed = true); area(plot, b, Color(0x33A3123F)) } } } }

/** three-angles: a small set square fits into every corner of a big one. */
@Composable private fun SetSquares(stage: Stage, onAsk: () -> Unit) { val t = Hue.film; val sounds = LocalSounds.current; val tri = remember { Nice.small.filter { t -> listOf(Part.A, Part.B, Part.C).all { t[it] in 38.0..100.0 } }.random(stage.rng) }; val big = remember { stage.pose().pose(tri.ps, stage.rng).let { ps -> val c = centroid(ps); ps.map { (it - c) * 1.7 } } }; val small = remember { big.map { it / 1.7 } }; val start = remember { Landing.beside(big, small)[0] - small[0] }
    var off by remember { mutableStateOf(start) }; var fits by remember { mutableStateOf(emptySet<Int>()) }; val go = rememberEase(1.0, stage.still); var from by remember { mutableStateOf(start) }; var to by remember { mutableStateOf(start) }; val done = fits.size == 3
    fun put(i: Int) { from = off; to = big[i] - small[i]; off = to; go.set(0.0); go.go(1.0, 500) { sounds.rung(fits.size); fits = fits + i } }
    Place(t, if (done) "Every corner fits, so all three corners are equal. Yet one is bigger: corners give the shape, not the size." else if (fits.isEmpty()) "Two set squares. Slide the small one into each corner of the big one." else "It fits corner ${"ABC"[fits.last()]}. Try the ${if (fits.size == 1) "other two" else "last one"}.", "", 62, pad = { if (done) Go(t, "One question", onTap = onAsk) }) { size -> val plot = remember(size) { Plot.fit(big + small.map { it + start }, size, size.width * 0.1f) }; val names = rememberNames(); val p1 = remember { Path() }; val p2 = remember { Path() }; val at = mix(from, to, go.v)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A big and a small set square with the same corners. The small one has fitted ${fits.size} of 3 corners."; shows(Seen("FIT", plot::at, big, small.map { it + at })) }.fingerFor(go.busy, onDown = { !done && !go.busy }, onMove = { o, by -> off += plot.back(o) - plot.back(o - by); from = off; to = off }, onUp = { _, tapped -> if (!tapped) { val c = off; val i = (0..2).minBy { (big[it] - small[it]) far c }; if (((big[i] - small[i]) far c) < 2.4) put(i) } })) { plot.ink.clear(); square(plot, big, p1, Color(0xFF7FB6E6), 0.3); square(plot, small.map { it + at }, p2, Color(0xFFFFA765), 0.0); val tags = ArrayList<Tag>(); val s = small.map { it + at }; for (i in 0..2) { tags += near("${"ABC"[i]}", big[i], (big[i] - centroid(big)).dir, Color.White, 20f, "n$i"); tags += inCorner(tri.show(Part.corner(i)), s[(i + 1) % 3], s[i], s[(i + 2) % 3], false, Color(0xFF3B1A05), 15f, "c$i"); if (i in fits) drawCircle(Color(0xFF8FE3A8), 6.dp.toPx(), plot.at(big[i])) }; names(plot, names, tags, Color(0x00000000)) }
        if (!done) for (i in 0..2) QuietSpot("Corner ${"ABC"[i]} of the big one", plot.at(big[i])) { put(i) } } }
/** Clear coloured plastic with a hole in the middle. */
private fun DrawScope.square(plot: Plot, ps: List<P>, path: Path, c: Color, hole: Double) { path.rewind(); path.fillType = PathFillType.EvenOdd; val m = centroid(ps); for (k in listOf(1.0, hole)) { ps.forEachIndexed { i, p -> val o = plot.at(m + (p - m) * k); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close() }; drawPath(path, c.copy(alpha = 0.78f)); drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(1.8.dp.toPx())) }

/** loose-angle: the pole that faces the corner meets the line twice. */
@Composable private fun TwoPlaces(stage: Stage, onAsk: () -> Unit) { val s = setOf(Part.AB, Part.BC, Part.A); val rig = rememberRig(stage, s); val t = Hue.fair; var found by remember { mutableStateOf(emptySet<Int>()) }; val auto = rememberEase(0.0, stage.still); val w = remember { Swing(rig.home, rig.t, s) }
    Place(t, if (found.size == 2) "Two triangles, and both keep AB, BC and corner A. Corner A does not lie between those two poles." else if (found.size == 1) "Here is one triangle. Swing on: does BC meet the line anywhere else?" else "AB, BC and corner A are tight. Swing BC from B until its end meets the line from A.", "", 62, pad = { if (found.size == 2) Go(t, "One question", !auto.busy, onTap = onAsk) else Card("Swing it for me") { auto.set(0.0); if (stage.still) found = setOf(0, 1) else auto.go(1.0, 3200) } }) { size -> SwingScene(size, rememberPlot(size, rig.home, 5.6), rig, w, found, stage.still, auto, "SWING") { found = found + it } } }

/** all-six: loosen clamps for as long as it stays stiff. */
@Composable private fun Loosen(stage: Stage, onAsk: () -> Unit) { val rig = rememberRig(stage, Part.entries.toSet()); val t = Hue.fair; val sounds = LocalSounds.current; val n = rig.tight.size; val gives = !rig.stiff; val two = !gives && builds(rig.t, rig.tight) == Count.TWO; val done = n == 3 && !gives && !two
    Place(t, when { gives -> "Now it gives: ${rig.last?.let { "corner ${rig.letters[it.first]}" } ?: "it"} moves. Put that clamp back."; two -> "Stiff, but a second frame keeps these three too. Put one back and loosen another."; done -> "Three clamps, and all six parts are settled. The other three were never needed."; n == 6 -> "All six parts are tight. Loosen one: does it stay stiff?"; else -> "Still stiff with ${COUNT[n]}. Loosen another." }, "", 172, pad = { Clamps(rig, open = { !done && (it in rig.tight && !gives && !two || it !in rig.tight) }) { sounds.pop(); rig.clamp(it); rig.shake(rig.around()) }; if (done) Go(t, "One question", onTap = onAsk) else Card("Shake it") { rig.shake(rig.around()) } }) { size -> RigScene(size, rig, rememberPlot(size, rig.home, 5.6), "LOOSEN", true) } }

/** same-place: the plate is flown home by its name, whatever lies where on the page. */
@Composable private fun FlyHome(stage: Stage, onAsk: () -> Unit) { val t = Hue.pad; val sounds = LocalSounds.current; val q = remember { Make.whatMatches(stage.rng, stage.world, false, trap = true).let { if (it.ask.pole) it else Make.showing(Bug.PLACE, stage.rng) as WhatMatches } }; val l = remember { Landing(q.tw, q.names, q.twin, stage.pose(), stage.rng) }; var order by remember { mutableStateOf(emptyList<Int>()) }; val fly = rememberEase(0.0, stage.still); val flight = remember(order) { Flight(l, order) }; val down = order.size == 3 && fly.v >= 3; val home = down && flight.home; val twin = q.ask.say(q.twin); val alike = Part.entries[(if (q.ask.pole) 0 else 3) + l.page.indexOf(q.ask.i)]
    fun tap(i: Int) { if (i in order || order.size == 3 || fly.busy) return; sounds.rung(order.size); order = order + i; fly.go(order.size * 1.0, 650) { if (order.size == 3) { if (order == listOf(0, 1, 2)) sounds.good() else sounds.thud() } } }
    val say = if (home) "$twin lies on ${q.ask.say(q.names)}, so it is ${q.answer}." + (if (alike != q.ask) " Not ${alike.say(q.names)}, though they looked alike on the page." else "") else if (down) "It does not cover. Which letter comes first in the name △${q.twin}?" else if (order.isEmpty()) "Is $twin equal to ${alike.say(q.names)}, as it seems on the page? Tap the plate's corners in the order of its name." else "${q.twin[order.last()]} goes to ${q.names[order.lastIndex]}. Which letter comes next in the name?"
    Place(t, say, "", 118, pad = { Match(q.names, q.twin, 3, t); if (home) Go(t, "One question", onTap = onAsk) else if (down) Go(t, "Lift it off") { order = emptyList(); fly.set(0.0) } }) { size -> PadScene(size, l, Part.entries.filter { it.pole == q.ask.pole }.toSet(), emptySet(), fly.v, flight, "FLY", q.ask, if (home) q.ask else null, if (order.size < 3) ::tap else null) } }

/** count-matches: poles taken off and laid side by side, longest with longest. */
@Composable private fun SideBySide(stage: Stage, onAsk: () -> Unit) { val t = Hue.bench; val sounds = LocalSounds.current; val f = remember { Five.pick(stage.rng) }; val orders = remember { List(2) { listOf(0, 1, 2).shuffled(stage.rng) } }; var step by remember { mutableIntStateOf(0) }; var took by remember { mutableStateOf(emptySet<Int>()) }; var note by remember { mutableStateOf("") }; val go = rememberEase(0.0, stage.still, step)
    // Poles by length: 2 the longest, 0 the shortest. Each step wants the same rank from both plates.
    val rank = 2 - step; val word = listOf("shortest", "middle", "longest"); fun len(plate: Int, r: Int) = (if (plate == 0) f.one else f.two)[listOf(Part.BC, Part.CA, Part.AB)[r]]
    fun tap(plate: Int, r: Int) { if (step > 2 || go.busy) return; if (r != rank) { sounds.thud(); note = "That is ${num(len(plate, r))}, not the ${word[rank]} left on this side."; return }; if (plate in took) return; sounds.rung(took.size + step); took = took + plate; note = ""; if (took.size == 2) go.go(1.0, 600) { note = "${num(len(0, rank))} and ${num(len(1, rank))}: not equal."; step++; took = emptySet() } }
    val both = "${num(len(0, 1))} and ${num(len(0, 2))}"
    Place(t, if (step == 3) "Not one pair is equal! $both were in both frames, but never in matching places." else "${note.ifEmpty { "These two frames share two lengths." }} Take the ${word[rank]} pole ${if (step == 0) "of each frame" else "from each side"}.", "", 62, pad = { if (step == 3) Go(t, "One question", onTap = onAsk) }) { size -> val set = rememberGeo(); val top = size.height * 0.48f; val k = (size.height * 0.37f) / len(1, 2).toFloat(); val w = size.width; Leather()
        fun rack(plate: Int, r: Int) = Offset(w * ((if (plate == 0) 0.12f else 0.6f) + 0.145f * orders[plate].indexOf(r)), top - 12f)
        val d = with(LocalDensity.current) { 1.dp.toPx() }; fun lane(plate: Int, r: Int) = Offset(w * (0.14f + 0.31f * (2 - r) + 0.12f * plate), size.height - 46 * d)
        fun foot(plate: Int, r: Int): Offset = if (2 - r < step) lane(plate, r) else if (2 - r == step && took.size == 2) rack(plate, r).let { a -> a + (lane(plate, r) - a) * go.f } else rack(plate, r)
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "The poles of two frames: ${f.one} and ${f.two}. ${if (step == 0) "None" else COUNT[step].replaceFirstChar { it.uppercase() }} compared."; shows(Seen("RANK", { P -> Offset(P.x.toFloat(), P.y.toFloat()) }, f, step)) }) { drawLine(Color(0x66FFCB7A), Offset(w * 0.04f, top), Offset(w * 0.96f, top), 2.dp.toPx()); for (r in 0..2) { val a = lane(0, r); val b = lane(1, r); drawLine(Color(0x66FFCB7A), a + Offset(-20 * d, 12 * d), b + Offset(20 * d, 12 * d), 2 * d); geo(set, word[r], (a + b) / 2f + Offset(0f, 25 * d), display(16.sp, Color(if (r == rank) 0xFFFFCB7A else 0xB3FFF4E4))) }; for (p in 0..1) for (r in 0..2) { val a = foot(p, r); val b = a - Offset(0f, len(p, r).toFloat() * k); val lit = 2 - r == step && p in took; val c = if (p == 0) Color(0xFFD9A858) else Color(0xFFA9BBC7); drawLine(Color(0x55000000), a + Offset(3.dp.toPx(), 4.dp.toPx()), b + Offset(3.dp.toPx(), 4.dp.toPx()), 17.dp.toPx(), StrokeCap.Round); drawLine(if (lit) Color.White else Color(0xFF2B160B), a, b, 17.dp.toPx(), StrokeCap.Round); drawLine(c, a, b, 13.dp.toPx(), StrokeCap.Round); geo(set, num(len(p, r)), b - Offset(0f, 21.dp.toPx()), display(17.sp, Color(0xFFFFF4E4))) } }
        if (step < 3) for (p in 0..1) for (r in 0..rank) Spot("Pole ${num(len(p, r))} of the ${if (p == 0) "first" else "second"} frame", rack(p, r) - Offset(0f, len(p, r).toFloat() * k / 2), 50.dp) { tap(p, r) } } }

/** mirror-differs: a plate is turned over like a page, and covers. */
@Composable private fun TurnOver(stage: Stage, onAsk: () -> Unit) { val t = Hue.pad; val sounds = LocalSounds.current; val l = remember { val tri = Nice.wide.random(stage.rng); val a = stage.pose().pose(tri.ps, stage.rng).let { ps -> val c = centroid(ps); ps.map { it - c } }; a to Landing.beside(a, a.map { P(-it.x, it.y) }) }; val pad = l.first; val plate = l.second; val c = centroid(plate); val tri = remember { Tri.of(pad) }; var half by remember { mutableDoubleStateOf(0.0) }; val swing = rememberEase(0.0, stage.still); val lay = rememberEase(0.0, stage.still); var over by remember { mutableStateOf(false) }; var going by remember { mutableStateOf(false) }
    val deg = if (going) swing.v else half; fun turned(d: Double) = plate.map { P(c.x + (it.x - c.x) * cos(d * PI / 180), it.y) }
    val by = centroid(pad) - c
    fun finish(from: Double) { going = true; swing.set(from); swing.go(180.0, 700) { over = true; sounds.pop() } }
    Place(t, if (lay.v >= 1) "It covers. Turning a triangle over changes none of its six parts." else if (over) "Now its other face is up. Lay it on the painted one." else "The sizes agree, but it looks back to front. Drag across the plate to turn it over like a page.", "", 62, pad = { if (lay.v >= 1) Go(t, "One question", onTap = onAsk) else if (over) Go(t, "Lay it on", !lay.busy) { lay.go(1.0, 800) { sounds.good() } } else Card("Turn it over") { finish(half) } }) { size -> val plot = remember(size) { Plot.fit(pad + plate, size, size.width * 0.11f) }; val names = rememberNames(); val path = remember { Path() }; val front = signedArea(pad) > 0
        Tarmac(plot, pad.middle); Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A painted triangle and a plate with the same sizes, back to front."; shows(Seen(if (over) "OVER" else "TURN", plot::at, pad, plate)) }.fingerFor(over, onDown = { !over && !going }, onMove = { _, m -> half = (half + abs(m.x) / (plot.px(1.0) * 5) * 90).coerceIn(0.0, 180.0); if (half >= 180) finish(180.0) }, onUp = { _, tapped -> if (!tapped && !going) { if (half > 70) finish(half) else half = 0.0 } })) { plot.ink.clear(); val now = turned(deg).map { it + by * lay.v }; stencil(plot, pad, emptySet()); slab(plot, now, signedArea(now) * (if (front) 1 else -1) > 0, path, alpha = if (lay.v > 0) 0.88f else 1f); val tags = ArrayList<Tag>()
            fun sizes(ps: List<P>, key: String, ink: Color) { val m = centroid(ps); for (p in Part.entries) if (p.pole) tags += onSide(tri.show(p), ps[(p.i + 1) % 3], ps[(p.i + 2) % 3], m, ink, 18f, "$key$p") }; if (lay.v < 1) sizes(pad, "a", Color.White); if (abs(abs(deg) - 90) > 50) sizes(now, "b", Color(0xFFFFE9C8)); names(plot, names, tags, Hue.pad.low) } } }

/** four-sides-too, and the last roof of the game: four tight poles lean until one more part holds them. */
@Composable internal fun BareRing(stage: Stage, t: Tone, intro: String, end: String, onDone: () -> Unit) { val sounds = LocalSounds.current; val home = remember { val w = 5.0 + stage.rng.nextInt(0, 3); val h = 4.0 + stage.rng.nextInt(0, 3); val s = stage.rng.nextInt(-1, 2) * 0.8; listOf(P.O, P(w, 0.0), P(w + s, h), P(s * 0.4, h + 0.6)) }; var ps by remember { mutableStateOf(home) }; var leaned by remember { mutableStateOf(false) }; var brace by remember { mutableStateOf<Brace?>(null) }; var held by remember { mutableStateOf(false) }; var stuck by remember { mutableIntStateOf(0) }; val auto = rememberEase(0.0, stage.still); val way = remember { if (stage.rng.nextBoolean()) 1.0 else -1.0 }
    val phase = if (!leaned) "PUSH" else if (brace == null) "ADD" else "TRY"
    fun push(to: P, v: Int) { val q = Loop.lean(ps, listOfNotNull(brace), v, to, setOf(0, 1)); if (q != null && (0..3).all { q[it].y > -0.1 }) { if (brace == null) { ps = q; if ((q[2] far home[2]) > 1.1 || (q[3] far home[3]) > 1.1) { if (!leaned) sounds.thud(); leaned = true } } else stuck++ } else if (brace != null) stuck++ }
    val say = when { phase == "PUSH" -> intro; phase == "ADD" -> "It leans, though no pole changed its length. Add just one part to hold it: a corner clamp, or a cross pole."; !held -> "Now push it again."; else -> "It holds. " + (if (brace!!.clamp != null) "A tight corner keeps two far corners at a fixed distance, as a cross pole would." else "The cross pole makes two triangles, and a triangle cannot lean.") }
    Place(t, say, "", 118, pad = { when { phase == "PUSH" -> Card("Push it") { push(home[2] + P(1.9 * way, -0.4), 2) }; phase == "ADD" -> Line { Card("Pole AC") { ps = home; brace = Brace(0, 2); sounds.pop() }; Card("Pole BD") { ps = home; brace = Brace(1, 3); sounds.pop() }; Card("Clamp corner A") { ps = home; brace = Brace(1, 3, 0); sounds.pop() }; Card("Clamp corner B") { ps = home; brace = Brace(0, 2, 1); sounds.pop() } }; !held -> Card("Push it") { held = true; sounds.thud(); auto.set(0.0); auto.go(1.0, 500) }; else -> Go(t, end, onTap = onDone) } }) { size -> val plot = remember(size) { val b = Span.of(home); Plot.fit(Span(b.lo - P(2.2, 0.9), b.hi + P(2.2, 0.9)), size, 12f) }; val names = rememberNames(); val shake = if (auto.busy) kotlin.math.sin(auto.v * 18) * 0.05 else 0.0; val now = ps.mapIndexed { i, p -> if (i > 1) p + P(shake, 0.0) else p }
        Floor(t); Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A frame of four tight poles standing on the ground." + if (phase == "ADD") " It leans." else if (held) " It holds." else ""; shows(Seen(phase, plot::at, ps, brace)) }.fingerFor(phase, onDown = { o -> phase != "ADD" && plot.back(o).y > 1 }, onMove = { o, _ -> val p = plot.back(o); val v = if ((p far ps[2]) < (p far ps[3])) 2 else 3; push(p, v) }, onUp = { _, tapped -> if (!tapped && phase == "TRY" && stuck > 0) { held = true; sounds.thud() } })) { plot.ink.clear(); val y = plot.at(P.O).y + 8.dp.toPx(); drawRect(t.ink.copy(alpha = 0.18f), Offset(0f, y), Size(this.size.width, this.size.height - y)); drawLine(t.ink.copy(alpha = 0.6f), Offset(0f, y), Offset(this.size.width, y), 3.dp.toPx())
            area(plot, now, Color(0x59FFFDF5)); brace?.let { b -> if (b.clamp == null) pole(plot, now[b.i], now[b.j], true, 8.dp, Hue.roseDark) else hinge(plot, now[(b.clamp + 1) % 4], now[b.clamp], now[(b.clamp + 3) % 4], true, 10.dp, r = 34.dp) }; for (i in 0..3) pole(plot, now[i], now[(i + 1) % 4], true, 10.dp); for (i in 0..3) knob(plot, now[i], brace?.clamp == i, 10.dp, grip = i > 1 && phase != "ADD")
            val m = centroid(now); val tags = ArrayList<Tag>(); for (i in 0..3) { tags += name("${"ABCD"[i]}", now[i], t.ink, 20f, "n$i"); tags += onSide(num(home[i] far home[(i + 1) % 4]), now[i], now[(i + 1) % 4], m, t.ink, 17f, "s$i") }; names(plot, names, tags, t.top) } } }
