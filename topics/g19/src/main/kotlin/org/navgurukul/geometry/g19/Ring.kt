package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

// "Will the ring close?": carry each new thread so that it faces the same way as the one inside, and see where the last one arrives.

/** A web turned the way this learner's eye needs, and how it sits. */
internal class Posed(val web: Web, val look: Look)
internal fun Stage.posed(web: Web): Posed { val ring = web.ring { web.inner(it).toDouble() }; val move = pose().posing(ring, rng); val deg = (move(P(1.0, 0.0)) - move(P.O)).dir; val w = web.turnedBy(deg, flip = rng.nextBoolean()); return Posed(w, Look.of(w.ring { w.inner(it).toDouble() }, others = 2)) }

@Composable
internal fun WillItClose(stage: Stage) { val posed = remember { stage.posed(if (stage.depth == 1) Web.FIRST else Web.make(stage.rng)) }; val w = posed.web
    var part by remember { mutableStateOf(if (stage.depth >= 3) "FOG" else "WEAVE") }
    fun end() = stage.done(Keepsake("Threads that face the same way cut off triangles of one 'shape'. One number, 'how many times', does every side.", "PQ ∥ BC, so AP/AB = AQ/AC = PQ/BC", (0..2).joinToString(", ") { "${w.inner(it)} → ${num(w.outer(it))}" } + ": each ${times(w.k)}"))
    when (part) { "FOG" -> Fog(stage, posed) { part = "LIFT" }
        "WEAVE" -> Weave(stage, posed) { if (stage.depth == 1) end() else part = "OTHER" }
        "OTHER" -> OtherSpinner(stage, w) { part = "LIFT" }
        "LIFT" -> LiftOut(stage, w) { part = "LAST" }
        else -> { val q = remember { Make.showing(Bug.GAP, stage.rng, stage.world) }; AskView(stage, q, Hue.dawn) { end() } } } }

internal fun webPlot(web: Web, area: Size, pad: Float) = fitIn(web.ring { web.out(it) } + web.ring { web.inner(it).toDouble() } + P.O, Rect(Offset.Zero, area), pad)
/** The direction of spoke [i] on the screen, one pixel long. */
private fun Plot.way(web: Web, i: Int): Offset { val o = at(web.at(i, 1.0)) - at(P.O); return o / o.getDistance() }

@Composable
private fun Weave(stage: Stage, posed: Posed, onNext: () -> Unit) { val web = posed.web; val t = Hue.dawn; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val path = remember { Path() }
    var beat by remember { mutableStateOf("TIE") }; var done by remember { mutableIntStateOf(0) }; var d by remember { mutableDoubleStateOf(web.inner(1).toDouble()) }; val slid = rememberEase(0.0, stage.still); val wave = rememberEase(0.0, stage.still)
    var wrong by remember { mutableStateOf<Int?>(null) }; var tries by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var bet by remember { mutableIntStateOf(-1) }; var five by remember { mutableStateOf(false) }; var stuck by remember { mutableStateOf(false) }
    val more = web.outer(0) - web.inner(0).r; val end = d.roundToInt(); val awake = rememberAwake(); val time by rememberFrames(!stage.still, awake); val live = (beat == "TIE" || beat == "ROUND") && !slid.busy; val trail = remember { ArrayList<Triple<Number, Number, Number>>() }
    fun tie() { if (!live) return; val e = end; val ok = web.fits(done, e.toDouble()); val i = done; wrong = null; slid.set(0.0); slid.go(1.0, 750) {
        // The first is tied by eye, the fourth by the number found. Those between are practice, and the fifth has its goal in sight.
        if (tries++ == 0 && (i == 0 || i == 3)) { val q = TieNext(web.inner(i), web.inner(i + 1), web.k, true, posed.look.tilt); stage.answered(q, if (ok) q.answer else num(e.r), look = posed.look, stage = 2) }
        if (ok) { d = web.out(i + 1); done++; moved = false; tries = 0; stuck = false; sounds.note(330.0 + 55 * done, 220); if (beat == "TIE") beat = "TIED" else if (done == 5) { beat = "CLOSED"; sounds.good(); wave.go(1.0, 1500) } else { d = web.inner(done + 1).toDouble(); slid.set(0.0); stage.asked() } } else { wrong = e; sounds.thud() } } }
    fun bend(to: Double) { val was = end; d = to.coerceIn(2.0, web.widest * 1.25); if (d.roundToInt() != was) { buzz(); moved = true; wrong = null; slid.set(0.0) } }
    if (beat == "WALK") { TwoThumbs(stage, web) { beat = "BET" }; return }
    val lean = wrong?.let { abs(web.turned(done, web.out(done), it.toDouble())) } ?: 0.0
    val say = when (beat) { "TIE", "ROUND" -> wrong?.let { e -> if (beat == "TIE" && e.r == web.adder(1)) "${num(more)} more on both, and a 'gap' opens. The gold thread is the inner one, slid out." else "Yours leans ${one(lean)}° from the gold one. Pull its end '${if (e < web.out(done + 1)) "further out" else "back in"}'." }
            ?: if (beat == "TIE") "Carry the new thread to the next spoke. Make it face the 'same way' as the one inside." else if (done < 4) "Tie the next one, facing the 'same way' as the thread inside." else "The last thread. Does it come back to the 'first knot'?"
        "TIED" -> if (five) "${web.inner(1)} + ${num(more)} is ${num(web.adder(1))}, and there it would lean. So what is the 'same' in both?" else "${web.inner(0)} became ${num(web.outer(0))}, and ${web.inner(1)} became ${num(web.outer(1))}. What is the 'same' in both?"
        "BET" -> "Tie the rest the same way. Where will the last thread 'arrive'?"
        else -> (if (bet == 2) "Just as you said: it " else "It ") + "comes back to the first knot, and the ring 'closed'!" }
    Place(t, say, when { beat == "TIE" && wrong == null -> "Pull the lamp, then let go."; stuck && live && wrong != null -> "Slide the inner thread out in your mind."; beat == "CLOSED" -> "Each triangle handed its number to the next."; else -> "" }, back = dawnBack, pad = {
        when (beat) { "TIE", "ROUND" -> { Line { Key("End one step in", Icon.LESS, live) { bend(d.roundToInt() - 1.0) }; Plate("${web.inner(done + 1)} → $end"); Key("End one step out", Icon.MORE, live) { bend(d.roundToInt() + 1.0) } }; Go(t, "Tie it", live && moved) { tie() } }
            "TIED" -> Line { if (!five) Card("${num(more)} more each time") { five = true; sounds.thud() }; Card("${num(web.k)} times each time") { sounds.good(); if (stage.depth == 1) beat = "WALK" else beat = "BET" } }
            "BET" -> Line { listOf("Inside the first knot", "Outside it", "Right on it").forEachIndexed { i, s -> Card(s) { bet = i; beat = "ROUND"; d = web.inner(2).toDouble(); slid.set(0.0); stage.asked() } } }
            else -> Go(t, if (stage.depth == 1) "Keep this" else "Next", !wave.busy, onNext) } }) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { webPlot(web, area, with(dens) { 48.dp.toPx() }) }; val spoke = web.at(done + 1, 1.0)
        Canvas(Modifier.fillMaxSize().wakes(awake).testTag("scene").semantics { contentDescription = "A web with five spokes. " + if (live) "The new thread runs from ${num(web.outer(done))} on one spoke to $end on the next" else "$done of 5 new threads are tied"; shows(Seen(beat, plot::at, web, listOf(done, end))) }
            .fingerFor(beat to done, { trail.clear(); live }, { at, by -> val u = plot.way(web, done + 1); trail += Triple((time * 1000).toLong(), at.x / dens.density, at.y / dens.density); val to = d + (by.x * u.x + by.y * u.y) / plot.scale; bend(to) }, { at, tap -> if (tap) { val u = plot.way(web, done + 1); val o = at - plot.at(P.O); bend(((o.x * u.x + o.y * u.y) / plot.scale).toDouble()) } else if (moved) { stuck = stage.hand(trail).most.let { it == Drag.STUCK || it == Drag.TESTING }; tie() } })) { plot.ink.clear()
            spokes(plot, web, web.widest * 1.3); ring(plot, web) { web.inner(it).toDouble() }
            for (j in 0 until done) silk(plot.at(web.at(j, web.out(j))), plot.at(web.at(j + 1, web.out(j + 1))), Silk.NEW, color = if (beat == "CLOSED") Color(0xFFFFF0BE) else null); for (j in 0..minOf(done, 4)) knot(plot.at(web.at(j, web.out(j))), Hue.gold)
            if (beat == "TIE" || beat == "ROUND") { val a = plot.at(web.at(done, web.out(done))); val b = plot.at(web.at(done + 1, end.toDouble()))
                if (slid.v > 0 && (wrong != null || slid.busy)) { val s = 1 + (web.k.toDouble() - 1) * slid.v; val g = plot.at(web.at(done, web.inner(done) * s)); val h = plot.at(web.at(done + 1, web.inner(done + 1) * s)); if (wrong != null) { path.rewind(); path.moveTo(a.x, a.y); path.lineTo(b.x, b.y); path.lineTo(h.x, h.y); path.close(); drawPath(path, Hue.coral.copy(alpha = 0.55f)) }; silk(g, h, Silk.NEW, color = Hue.gold) }
                silk(a, b, Silk.NEW); spinner(b, time); ringOn(b, 17f, Color(0xFFFFF6D6), 2f) }
            if (beat == "CLOSED" && wave.busy) for (j in 0..4) { val k = within(wave.v, j * 0.16, j * 0.16 + 0.36); drawCircle(Hue.gold.copy(alpha = (0.55 * (1 - k)).toFloat()), (8 + 30 * k).toFloat() * density, plot.at(web.at(j, web.out(j)))) }
            labels(set, plot, web, when (beat) { "TIE" -> listOf(0, 1); "ROUND" -> listOf(done, done + 1); "TIED" -> listOf(0, 1); "CLOSED" -> listOf(0, 1, 2, 3, 4); else -> listOf(0, 1) }, if (live) done + 1 else -1, if (done == 4 || wrong != null) max(end.toDouble(), web.out(done + 1)) else end.toDouble()) { i -> if (beat == "CLOSED") times(web.k) else if (i == done + 1 && beat != "TIED") "${web.inner(i)} → $end" else "${web.inner(i)} → ${num(web.outer(i))}" }
            if (beat == "ROUND" && done == 4) ringOn(plot.at(web.at(0, web.out(0))), 11f, Hue.gold, 2f) }
        if (live) QuietSpot("The end of the new thread", plot.at(spoke * end.toDouble())) {} } }

/** A plate past the outer knot of each spoke in [which]. The one on spoke [loose] goes along with the end that is still held, past [end]: standing still, it would give the place away. */
private fun DrawScope.labels(set: GeoSetter, plot: Plot, web: Web, which: List<Int>, loose: Int, end: Double, text: (Int) -> String) { for (i in which) if (i == loose) plate(set, text(i), plot.at(web.at(i, end)), plot.way(web, i), 20f) else plate(set, text(i), plot.at(web.at(i, web.out(i))), plot.way(web, i)) }

// ------------------------------------------------------------------------------------------------ two thumbs

/** Each finger takes the nearer end of the thread and runs it along its own spoke. Both may move together. */
private fun Modifier.thumbs(plot: Plot, web: Web, ends: () -> List<Double>, onMove: (Int, Double) -> Unit): Modifier = composed { val now = latest(ends); val go = latest(onMove)
    pointerInput(plot) { awaitEachGesture { val held = HashMap<PointerId, Pair<Int, Double>>()
        fun along(i: Int, o: Offset): Double { val u = plot.way(web, i); val v = o - plot.at(P.O); return ((v.x * u.x + v.y * u.y) / plot.scale).toDouble() }
        do { val e = awaitPointerEvent(); for (c in e.changes) { if (c.changedToDown()) { val free = (0..1).filter { i -> held.values.none { it.first == i } }; free.minByOrNull { i -> (plot.at(web.at(i, now.f()[i])) - c.position).getDistance() }?.let { i -> held[c.id] = i to now.f()[i] - along(i, c.position) }; c.consume() }
            else if (!c.pressed) held.remove(c.id) else held[c.id]?.let { (i, off) -> go.f(i, along(i, c.position) + off); c.consume() } } } while (e.changes.any { it.pressed }) } } }

/** How far, in degrees, a thread lets itself be turned by one end alone. */
private const val GIVES = 13.0

@Composable
private fun TwoThumbs(stage: Stage, web: Web, onNext: () -> Unit) { val t = Hue.dawn; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val from = 0.5; val a = web.inner(0) * from; val b = web.inner(1) * from
    var u by remember { mutableDoubleStateOf(a) }; var v by remember { mutableDoubleStateOf(b) }; val trail = remember { mutableStateListOf<Pair<Double, Double>>() }; var over by remember { mutableStateOf(false) }; val lean = web.turned(0, u, v); val solid = abs(lean) <= 4.0
    // The thread gives a little and then holds: an end can not run away from the other one.
    fun move(i: Int, to: Double) { if (over) return; val goal = if (i == 0) to.coerceIn(a, web.out(0)) else to.coerceIn(b, web.out(1)); val by = if (goal > (if (i == 0) u else v)) 0.25 else -0.25; var n = 0
        while (n++ < 400) { val now = if (i == 0) u else v; if (now == goal) break; val next = if (abs(goal - now) <= 0.25) goal else now + by; val x = if (i == 0) next else u; val y = if (i == 0) v else next; val turned = abs(web.turned(0, x, y)); if (turned > GIVES && turned > abs(web.turned(0, u, v))) { if (n == 1) sounds.thud(); break }; u = x; v = y }
        if (abs(web.turned(0, u, v)) <= 4.0) { val last = trail.lastOrNull()?.first ?: a; if (u >= last + 1) { trail += u to u * web.inner(1) / web.inner(0); buzz(); sounds.note(300.0 + 14 * u, 70, 0.12f) }; if (u > web.out(0) - 0.7 && v > web.out(1) - 1.0) { u = web.out(0); v = web.out(1); over = true; sounds.good() } } }
    val p = web.inner(0); val q = web.inner(1); val g = org.navgurukul.geometry.core.math.gcd(p, q)
    Place(t, if (over) "One end went ${one(web.out(0) - a)} steps, the other '${one(web.out(1) - b)}', and the thread never turned." else "Now walk one thread out to the two rings, and never let it 'turn'.", if (over) "For every ${p / g} steps of one, the other takes ${q / g}." else if (solid) "A thumb on each end, or tap the two buttons." else if (lean < 0) "It is turning: bring the 'gold' end on." else "It is turning: bring the 'white' end on.", back = dawnBack, pad = {
        if (over) Go(t, "Next", onTap = onNext) else Line { Key("White end on", Icon.MORE, face = Color(0xFFF7FBF6)) { move(0, u + 1) }; Plate("${one(u)} and ${one(v)}"); Key("Gold end on", Icon.MORE, face = Hue.gold) { move(1, v + 1) } } }) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { fitIn(listOf(P.O, web.at(0, web.out(0)), web.at(1, web.out(1))), Rect(Offset.Zero, area), with(dens) { 56.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "Two spokes. The thread runs from ${one(u)} on one to ${one(v)} on the other" + if (solid) ", facing the same way" else ", turned"; shows(Seen("WALK", plot::at, web, listOf(u, v, over))) }.thumbs(plot, web, { listOf(u, v) }, ::move)) { plot.ink.clear()
            for (i in 0..1) silk(plot.at(P.O), plot.at(web.at(i, web.out(i) * 1.12)), Silk.SPOKE); silk(plot.at(web.at(0, p.toDouble())), plot.at(web.at(1, q.toDouble())), Silk.OLD, color = Color(0xFFBFD8CC))
            for ((x, y) in trail) drawLine(Color.White.copy(alpha = 0.35f), plot.at(web.at(0, x)), plot.at(web.at(1, y)), 1.4f.dp.toPx())
            for (i in 0..1) ringOn(plot.at(web.at(i, web.out(i))), 9f, Color(0xFFFFF6D6).copy(alpha = 0.8f), 2f)
            val x = plot.at(web.at(0, u)); val y = plot.at(web.at(1, v)); silk(x, y, if (solid) Silk.NEW else Silk.LOOSE); grab(x, plot.way(web, 0), Color(0xFFF7FBF6)); grab(y, plot.way(web, 1), Hue.gold)
            pill(set, one(u), past(plot, web, 0, u, 12f, if (web.dirs[1] - web.dirs[0] > 0) 40f else -40f)); pill(set, one(v), past(plot, web, 1, v, 12f, if (web.dirs[1] - web.dirs[0] > 0) -40f else 40f)) }
        QuietSpot("White end of the thread", plot.at(web.at(0, u))) {}; QuietSpot("Gold end of the thread", plot.at(web.at(1, v))) {} } }

// ------------------------------------------------------------------------------------------------ the other spinner

/** A closed outline, drawn as big as it goes, to pick. */
@Composable
private fun OutlineCard(says: String, ps: List<P>, onTap: () -> Unit) = Press(onTap, Modifier.size(132.dp, 124.dp).semantics { contentDescription = says }, color = Hue.paper, shape = RoundedCornerShape(16.dp), border = Color(0x33000000)) { val path = remember { Path() }
    Canvas(Modifier.fillMaxSize()) { val plot = fitted(ps, Rect(Offset.Zero, size), 14f); path.again(ps.size, true) { plot.at(ps[it]) }; drawPath(path, Color(0xFFDDEFE2)); drawPath(path, Color(0xFF1E5C4A), style = Stroke(3.dp.toPx(), join = StrokeJoin.Round)); for (p in ps) { drawLine(Color(0x661E5C4A), plot.at(P.O), plot.at(p), 1.2f.dp.toPx()) } } }

@Composable
private fun OtherSpinner(stage: Stage, web: Web, onNext: () -> Unit) { val t = Hue.dawn; val sounds = LocalSounds.current; val set = rememberGeo(); val by = (web.out(0) - web.inner(0)).roundToInt(); var beat by remember { mutableStateOf("BET") }; var rings by remember { mutableIntStateOf(0) }; var bet by remember { mutableStateOf(false) }
    val rad = rememberEase(web.widest * 1.25, stage.still); val mine = rememberEase(0.0, stage.still); val adds = { i: Int, n: Int -> (web.inner(i) + by * n).toDouble() }; fun ratio(n: Int) = Web.lopsided(web.inner, by, n);
    val order = remember { listOf(true, false).shuffled(stage.rng) }
    fun again() { if (rad.busy || rings >= 4) return; rings++; sounds.note(420.0 - 40 * rings, 200); rad.go(maxOf(web.widest * 1.25, (0 until 5).maxOf { adds(it, rings) } * 1.22), 700) { if (rings == 4) beat = "SEEN" } }
    Place(t, when (beat) { "BET" -> "Another spinner adds '$by' on every spoke, again and again. What will her fourth ring look like?"; "SPIN" -> if (rings == 0) "Here is the first ring. She adds $by everywhere." else "$rings ${if (rings == 1) "ring" else "rings"} on. Watch the 'shape'."
        "SEEN" -> (if (bet) "It lost its shape, as you said. " else "It lost its shape. ") + "The longest spoke was ${one(ratio(0))} times the shortest; now only '${one(ratio(4))}' times."; else -> "Your way, ${times(web.k)} each ring: the longest is still '${one(ratio(0))}' times the shortest." }, if (beat == "MINE") "Bigger and bigger, and always one shape." else "", back = dawnBack, pad = {
        when (beat) { "BET" -> Line(14) { for (same in order) OutlineCard(if (same) "As lopsided as the first ring" else "Rounder than the first ring", web.ring { if (same) web.inner(it).toDouble() else adds(it, 4) }) { bet = !same; beat = "SPIN" } }
            "SPIN" -> Go(t, if (rings == 0) "Add $by" else "Again", !rad.busy, ::again); "SEEN" -> Go(t, "And your way?") { beat = "MINE"; rad.set(web.widest * 1.25); rad.go(web.inner.max() * Math.pow(web.k.toDouble(), 4.0) * 1.22, 2200); mine.go(4.0, 2200) { sounds.good() } }
            else -> Go(t, "Next", !rad.busy, onNext) } }) { area -> val hub = remember(area) { Rect(Offset.Zero, area) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A web of ${if (beat == "MINE") 5 else rings + 1} rings"; shows(Seen(beat, { Offset.Zero }, web, rings)) }) { val r = rad.v; val plot = Plot(hub, Span(P(-r, -r), P(r, r)))
            spokes(plot, web, r * 1.5)
            if (beat == "MINE") for (j in 0..4) { val grown = Math.pow(web.k.toDouble(), minOf(j.toDouble(), mine.v)); ring(plot, web, if (j == 0) Silk.OLD else Silk.NEW, color = if (j == 4) Hue.gold else null, knots = j == 0 || j == 4) { web.inner(it) * grown } }
            else for (j in 0..rings) ring(plot, web, if (j == 0) Silk.OLD else Silk.NEW, color = if (j == 0) null else if (j == rings) Color(0xFFFF9E80) else Color(0xFFFFC7B3), knots = j == 0 || j == rings) { adds(it, j) }
            if (beat == "SEEN" || beat == "MINE") { val long = web.inner.indexOf(web.inner.max()); val short = web.inner.indexOf(web.inner.min()); val f = if (beat == "MINE") Math.pow(web.k.toDouble(), 4.0) else null; for (i in listOf(long, short)) { val far = f?.let { web.inner(i) * it } ?: adds(i, 4); drawLine(Hue.gold, plot.at(P.O), plot.at(web.at(i, far)), 4.dp.toPx()); if (!rad.busy) pill(set, if (far > 99) "${far.roundToInt()}" else one(far), past(plot, web, i, far, -26f, 24f)) } } } } }

// ------------------------------------------------------------------------------------------------ lift one out

@Composable
private fun LiftOut(stage: Stage, web: Web, onNext: () -> Unit) { val t = Hue.dawn; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val out = rememberEase(0.0, stage.still); var s by remember { mutableDoubleStateOf(0.0) }; var beat by remember { mutableStateOf("LIFT") }; var said by remember { mutableIntStateOf(0) }
    val small = listOf(P.O, web.at(0, web.inner(0).toDouble()), web.at(1, web.inner(1).toDouble())); val big = listOf(P.O, web.at(0, web.out(0)), web.at(1, web.out(1))); val go = big[1] - small[1]; val at = if (out.busy) out.v else s
    fun land() { s = 1.0; out.set(1.0); if (beat == "LIFT") { beat = "ASK"; sounds.good() } }
    Place(t, when (beat) { "LIFT" -> "The small triangle fits into the corner at the 'hub'. Slide it out along the spoke."; "ASK" -> "Here its 'next' corner fits too. How many corners did we make sure of?"; else -> (if (said == 2) "Two, and " else "Only two, and ") + "the third had no choice. Such triangles are 'similar'." }, if (beat == "NAMED") "The sign for it is one wave: ~" else "", back = dawnBack, pad = {
        when (beat) { "LIFT" -> Go(t, "Slide it out", !out.busy) { out.set(s); out.go(1.0, 1100) { land() } }; "ASK" -> Line { for (n in 1..3) Card("$n", size = 20) { said = n; beat = "NAMED"; if (n == 2) sounds.good() else sounds.thud() } }
            else -> { Plate("△OAB ~ △OPQ"); Go(t, "Next", onTap = onNext) } } }) { area ->
        val dens = LocalDensity.current; val plot = remember(area) { fitIn(big, Rect(Offset.Zero, area), with(dens) { 44.dp.toPx() }) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A small triangle inside a big one"; shows(Seen(beat, plot::at, big[1] - small[1], at)) }.fingerFor(beat, { beat == "LIFT" && !out.busy }, { _, by -> val u = plot.at(go) - plot.at(P.O); s = (s + (by.x * u.x + by.y * u.y) / u.getDistanceSquared()).coerceIn(0.0, 1.0); if (s > 0.97) land() })) { plot.ink.clear()
            path.again(3, true) { plot.at(big[it]) }; drawPath(path, Color(0x40FFFFFF)); for (i in 0..1) silk(plot.at(P.O), plot.at(web.at(i, web.out(i) * 1.2)), Silk.SPOKE); silk(plot.at(big[1]), plot.at(big[2]), Silk.NEW); val shown = if (at >= 0.97) 1 else 0
            corner(plot, big[1], big[0], big[2], Hue.LIT[0], 1, fill = false, size = 34.dp); corner(plot, big[2], big[1], big[0], Hue.LIT[1], 2, fill = false, size = 34.dp); if (beat == "NAMED") corner(plot, big[0], big[2], big[1], Hue.LIT[2], 3, fill = false, size = 30.dp)
            val now = small.map { it + go * at }; piece(path, plot, now, Color(0xFFFFE9B0).copy(alpha = 0.92f), Color(0xFF6B4A12)); corner(plot, now[1], now[0], now[2], Hue.CORNER[0], 1, size = 20.dp); corner(plot, now[2], now[1], now[0], Hue.CORNER[1], 2, size = 20.dp); corner(plot, now[0], now[2], now[1], Hue.CORNER[2], 3, size = 18.dp)
            if (beat == "LIFT") { val m = now.reduce(P::plus) / 3.0; grab(plot.at(m), plot.at(go) - plot.at(P.O)) } else drawCircle(Hue.gold, 9.dp.toPx(), plot.at(big[shown]), style = Stroke(3.dp.toPx()))
            if (beat == "NAMED") { val c = big.reduce(P::plus) / 3.0; fun letter(x: String, p: P, off: P) = pill(set, x, plot.at(p) + (plot.at(p + off) - plot.at(p)).let { it / it.getDistance().coerceAtLeast(1f) * 20.dp.toPx() });
                val side = (go.unit.left).let { l -> if ((l dot (c - big[1])) > 0) -l else l }; val other = (big[2].unit.left).let { l -> if ((l dot (c - big[2])) > 0) -l else l }
                letter("O", big[0], -c); letter("A", small[1], side); letter("B", small[2], other); letter("P", big[1], side + go.unit); letter("Q", big[2], other + big[2].unit); silk(plot.at(small[1]), plot.at(small[2]), Silk.OLD) } }
        if (beat == "LIFT") QuietSpot("The small triangle", plot.at((small.reduce(P::plus) / 3.0) + go * at)) {} } }

// ------------------------------------------------------------------------------------------------ in the mist

/** Only the numbers can be read. Every knot is set by number, and then the mist lifts. */
@Composable
private fun Fog(stage: Stage, posed: Posed, onNext: () -> Unit) { val web = posed.web; val t = Hue.dawn; val sounds = LocalSounds.current; val set = rememberGeo(); val path = remember { Path() }; val vals = remember { mutableStateListOf(0, 0, 0, 0, 0) }; var sel by remember { mutableIntStateOf(1) }; var beat by remember { mutableStateOf("SET") }; val mist = rememberEase(1.0, stage.still); var tries by remember { mutableIntStateOf(0) }
    fun at(i: Int): Int { val j = i.mod(5); return if (j == 0) web.outer(0).n.toInt() else vals[j] }; fun off(i: Int) = i != 0 && at(i).r != web.outer(i);
    val bad = (1..4).firstOrNull { off(it) }
    fun lift() { if (tries++ == 0) { val i = bad ?: 1; val q = TieNext(web.inner(0), web.inner(i), web.k, false, posed.look.tilt); stage.answered(q, num(at(i).r), look = posed.look, stage = 2) }; mist.go(0.0, 1300) { beat = if (bad == null) "CLOSED" else "LEANS"; if (bad == null) sounds.good() else sounds.thud() } }
    fun step(by: Int) { if (beat != "SET") return; vals[sel] = ((if (vals[sel] == 0) web.inner(sel) else vals[sel]) + by).coerceIn(1, 60) }
    Place(t, when (beat) { "SET" -> if (mist.busy) "The mist lifts." else "${web.inner(0)} went to '${num(web.outer(0))}' in the mist, and every thread still faces the 'same way'. Tap each number and set it."; "LEANS" -> "This knot went from ${web.inner(bad ?: 1)} to ${at(bad ?: 1)}, and its threads 'lean'. ${web.inner(0)} → ${num(web.outer(0))} is how many times as far?"; else -> "Every thread faces the same way, and you never saw one: '${num(web.k)} times' was enough." },
        back = dawnBack, pad = {
            when (beat) { "SET" -> { Stepper("${web.inner(sel)} → ${if (vals[sel] == 0) "?" else "${vals[sel]}"}", "One less", "One more", !mist.busy && vals[sel] > 1, !mist.busy, ::step); Go(t, "Lift the mist", !mist.busy && (1..4).all { vals[it] > 0 }) { lift() } }
                "LEANS" -> Go(t, "Set it again") { sel = bad ?: 1; mist.go(1.0, 500) { beat = "SET" } }; else -> Go(t, "Next", onTap = onNext) } }) { area ->
        val dens = LocalDensity.current; val far = web.widest * 1.42; val plot = remember(area) { fitIn(web.ring { far } + P.O, Rect(Offset.Zero, area), with(dens) { 26.dp.toPx() }) }; val hub = plot.at(P.O); val r0 = plot.px(web.inner.min().toDouble()) * 0.8f; val r1 = maxOf(hub.y, area.height - hub.y); val broad = area.width * 0.80f / r1
        val fog = remember(area) { Brush.radialGradient(0f to Color(0x00F2F7F2), (r0 / r1) to Color(0x66F2F7F2), (r0 / r1 * 1.8f).coerceAtMost(0.6f) to Color(0xF2DDE9E1), 0.66f to Color(0xF0E2EDE5), 0.82f to Color(0x99E6F0E8), 1f to Color(0x00EAF2EA), center = hub, radius = r1) }; val spots = remember(area) { List(5) { clearOf(plot.at(web.at(it, web.widest)), plot.way(web, it), 37 * dens.density, 16 * dens.density, 9 * dens.density, area, 4 * dens.density) } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A web in the mist"; shows(Seen(beat, plot::at, web, vals.toList())) }) { plot.ink.clear(); spokes(plot, web, far)
            for (i in 0..4) if (at(i) > 0 && at(i + 1) > 0) { val a = plot.at(web.at(i, at(i).toDouble())); val b = plot.at(web.at(i + 1, at(i + 1).toDouble())); val leans = off(i) || off(i + 1); if (leans) { path.again(4, true) { k -> if (k == 0) a else if (k == 1) b else if (k == 2) plot.at(web.at(i + 1, web.out(i + 1))) else plot.at(web.at(i, web.out(i))) }; drawPath(path, Hue.coral.copy(alpha = 0.5f)) }; silk(a, b, Silk.NEW, color = if (beat == "CLOSED") Hue.gold else null) }; for (i in 0..4) if (at(i) > 0) knot(plot.at(web.at(i, at(i).toDouble())), if (off(i)) Hue.coral else Hue.gold)
            if (mist.v > 0) scale(broad.coerceAtLeast(1f), 1f, hub) { drawCircle(fog, r1, hub, alpha = mist.v.toFloat()) }; ring(plot, web) { web.inner(it).toDouble() }; for (i in 0..4) silk(hub, plot.at(web.at(i, web.inner(i).toDouble())), Silk.SPOKE)
            for (i in 0..4) pill(set, "${web.inner(i)} → ${if (at(i) == 0) "?" else "${at(i)}"}", spots[i], if (beat == "SET" && i == sel) Color(0xFF7A3B05) else Hue.night.copy(alpha = 0.9f), edge = if (beat == "SET" && i == sel) Hue.gold else if (beat == "LEANS" && off(i)) Hue.coral else null) }
        if (beat == "SET" && !mist.busy) for (i in 1..4) org.navgurukul.geometry.kit.Spot("Spoke with ${web.inner(i)}, number $i", spots[i], 56.dp) { sel = i } } }
