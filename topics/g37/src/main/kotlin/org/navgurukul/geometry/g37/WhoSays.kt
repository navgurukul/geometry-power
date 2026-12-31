package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.rememberNames
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.atan2
import kotlin.math.PI

// Says who? A stairwell seen from above. Each "says who?" is a flight down to the next door. Some walks end on the ground; on some you meet your own footprints.

/** A door on the way down, with its place in the stairwell as parts of the width and height. */
internal class Stop(val says: String, val x: Float, val y: Float, val ground: Boolean = false, val wide: Int = 150)
internal class Walkway(val stops: List<Stop>, val ways: List<List<Int>>)

/** Everyday walks. The first kind goes round; the second comes down to something that was weighed, counted or seen. */
internal object Tales { private class Tale(val round: List<String>, val down: List<String>)
    private val ALL = mapOf(Life.SHOP to Tale(listOf("This shop is honest.", "NAME says so.", "The shop says NAME never lies."), listOf("This bag holds 5 kg.", "NAME says so.", "NAME put it on the scale and read 5 kg.")),
        Life.PHONE to Tale(listOf("This news is true.", "NAME sent it.", "NAME read it in this news."), listOf("The video is 3 minutes long.", "NAME says so.", "NAME ran a watch from start to end.")),
        Life.GAMES to Tale(listOf("This cheat code works.", "NAME says so.", "NAME read it on the cheat code's own page."), listOf("This square must be 7.", "NAME says so.", "All the other numbers are printed in its row.")),
        Life.TRAVEL to Tale(listOf("The bus comes at 6.", "This note says so.", "NAME wrote the note after reading it here."), listOf("The bus comes at 6.", "NAME says so.", "NAME saw it leave the last stop at 5:50.")))
    val lives = ALL.keys.toList()
    private fun way(xs: List<String>, name: String, ground: Boolean) = Walkway(xs.mapIndexed { i, s -> Stop(s.replace("NAME", name), listOf(0.27f, 0.72f, 0.28f)[i], listOf(0.13f, 0.47f, 0.82f)[i], ground && i == 2, 168) }, listOf(listOf(1), listOf(2), if (ground) emptyList() else listOf(0)))
    fun round(l: Life, name: String) = way(ALL.getValue(l).round, name, false); fun down(l: Life, name: String) = way(ALL.getValue(l).down, name, true) }
internal fun wayOf(q: Painted, plain: Boolean): Walkway { val c = q.cast; fun say(f: Int) = if (plain) c.facts[f].plain().replaceFirstChar { it.uppercase() } + "." else c.said[f]
    val r = q.lines.first { it.fact == c.model.twins }; val legs = r.legs.sortedBy { if (it == q.top) 2 else if (it == c.model.seen) 1 else 0 }
    return Walkway(listOf(Stop(say(q.top), 0.7f, 0.1f, wide = 160), Stop("The triangles match: ${r.br!!.plain}.", 0.38f, 0.45f, wide = 186)) + legs.mapIndexed { i, f -> Stop(say(f), listOf(0.175f, 0.5f, 0.825f)[i], listOf(0.84f, 0.89f, 0.8f)[i], f != q.top, 108) }, listOf(listOf(1), listOf(2, 3, 4), emptyList(), emptyList(), listOf(0))) }

@Composable internal fun WhoSays(stage: Stage) { val deep = stage.depth; val acts = remember { when { deep <= 1 -> listOf("round", "down", "dev"); deep == 2 -> listOf("round", "dev"); else -> listOf("dev", "again") } }; var at by remember { mutableIntStateOf(0) }; val life = remember { stage.world.pick(stage.rng, Tales.lives) }; val who = remember { World.NAMES.filter { it != "Dev" }.shuffled(stage.rng) }
    var kept by remember { mutableStateOf<Keepsake?>(null) }; val end: (Keepsake?) -> Unit = { k -> if (k != null) kept = k; if (at < acts.lastIndex) at++ else stage.done(kept) }
    key(at) { when (acts[at]) { "round" -> Everyday(stage, remember { Tales.round(life, who[0]) }, end); "down" -> Everyday(stage, remember { Tales.down(Tales.lives.filter { it != life }.random(stage.rng), who[1]) }, end)
        else -> { val m = if (acts[at] == "again") listOf(Model.BOW, Model.LEAN) else if (deep >= 3) listOf(Model.POSTS, Model.KITE) else listOf(Model.KITE); val q = remember { devs(stage, m) }; DevsStairs(stage, q, mend = deep >= 3, end) } } } }
/** Dev's reason with "side, side, side", where one side is the very thing he wants to show. */
private fun devs(stage: Stage, ms: List<Model>): Painted { val rng = stage.rng; val m = ms.random(rng); val c = Cast.of(m, stage.pose(), rng, plain = stage.depth <= 1); val r = m.rules.filter { it.out == m.twins && it.br == if (m == Model.BOW) Br.SAS else Br.SSS }.filter { it.legs.all { l -> l in m.stones || l == m.seen } }.random(rng); val top = r.legs.filter { it != m.seen }.shuffled(rng).first { t -> val g = r.legs.first { it != t && it != m.seen }; m.known(bit(g), t) && mends(m, g, t) != null }; val g = r.legs.first { it != top && it != m.seen }
    return Painted(c, listOf(g), listOf(Line(g, How.GIVEN), Line(m.seen, How.SEEN), Line(m.twins, How.STEP, r.br, r.legs), Line(top, How.STEP, Br.PARTS, listOf(m.twins))), Spoil.LOOP) }
/** A stone that brings the top down to the ground with [g], and one that does not. */
internal fun mends(m: Model, g: Int, top: Int): Pair<Int, Int>? { val rest = m.stones - g - top; val yes = rest.firstOrNull { s -> !m.stands(bit(s), top) && m.rules.any { it.out == m.twins && it.br.holds && it.legs.toSet() == setOf(g, s, m.seen) } } ?: return null; val no = rest.firstOrNull { s -> !m.stands(maskOf(listOf(g, s)), top) && m.known(maskOf(listOf(g, s)), top) } ?: return null; return yes to no }

@Composable private fun Everyday(stage: Stage, w: Walkway, end: (Keepsake?) -> Unit) { val sounds = LocalSounds.current; var here by remember { mutableIntStateOf(0) }; var trail by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }; val walk = rememberRun(stage.still); val home = trail.any { it.second == 0 }; val round = home && here == 0; val ground = w.stops[here].ground
    fun go(to: Int) { if (walk.busy || to !in w.ways[here] || round) return; trail = trail + (here to to); walk.go(1000, even = true) { here = to; if (w.stops[to].ground) sounds.thud() else if (to == 0) sounds.note(300.0) else sounds.pop() } }
    val say = when { round -> "These are 'your own footprints'! You can walk down for ever and never reach the ground."; ground -> "This is the 'ground': somebody looked for themselves. Everything above now stands."; here == 0 -> "\"${w.stops[0].says}\" Go down one flight and ask: says who?"; here == 1 -> "\"${w.stops[1].says}\" And why believe that?"; else -> "\"${w.stops[2].says}\" And who says that?" }
    Place(say, Air.STAIRS, high = 74, pad = { if (round || ground) Go("Go on") { end(if (ground) null else Keepsake("Keep asking 'says who?'. A reason is good only if it reaches the ground.", "", "A walk that came back to my own footprints.")) } else Go("Says who?", enabled = !walk.busy) { go(w.ways[here][0]) } }) { Well(constraints.box(), w, here, trail, walk, "walk$here", emptySet(), Modifier) { go(it) } } }

@Composable private fun DevsStairs(stage: Stage, q: Painted, mend: Boolean, end: (Keepsake?) -> Unit) { val c = q.cast; val m = c.model; val sounds = LocalSounds.current; val plain = stage.depth <= 1; val names = rememberNames(); var here by remember { mutableIntStateOf(0) }; var trail by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }; val walk = rememberRun(stage.still); var told by remember { mutableStateOf(false) }
    val first = remember { wayOf(q, plain) }; var w by remember { mutableStateOf(first) }; val legs = remember { q.lines[2].legs.sortedBy { if (it == q.top) 2 else if (it == m.seen) 1 else 0 } }; val round = trail.any { it == (4 to 0) } && here == 0; var fix by remember { mutableStateOf<Int?>(null) }; val pair = remember { mends(m, q.given[0], q.top)!!.toList().shuffled(stage.rng) }; val good = remember { mends(m, q.given[0], q.top)!!.first }; val top = c.said[q.top]
    fun go(to: Int) { if (walk.busy || round || to !in w.ways[here]) return; val from = here; if (from == 1 && !told) { told = true; val i = q.lines.indexOfFirst { it.fact == legs[to - 2] }; stage.answered(q, if (to == 4) q.answer else q.say(i + 1), to == 4, guess = 1 / 3.0, look = q.look, stage = 3) }
        trail = trail.filter { it != (from to to) } + (from to to); walk.go(900, even = true) { here = to; if (w.stops[to].ground) sounds.thud() else sounds.pop() } }
    LaunchedEffect(here == 1) { if (here == 1 && !told) stage.asked() }
    /** Once read, the three doors stay readable. */ val read = here == 1 || trail.any { it.first == 1 }
    val s = w.stops[here]
    val say = when { fix == good -> "With '${c.said[good]}' every way down ends on the ground. Now '$top' is certain."; fix != null -> "With '${c.said[fix!!]}' the triangles still need not match. Take the other stone."; round && mend -> "Dev used '$top' to show '$top'. Which stone would give him ground?"; round -> "Dev used '$top' to show '$top'. He walks for ever, and never reaches the 'ground'."
        here == 0 -> "Dev says: '$top'. Says who?"; here == 1 && !told -> "He needs three things. Tap the door that has 'no ground' under it."; here == 1 -> "That one is on the ground. Try another door."; s.ground && legs[here - 2] == m.seen -> "The 'ground': anyone can see this in the picture."; s.ground -> "The 'ground': this was given."; else -> "'$top'? That is what Dev wants to show. Says who?" }
    Place(say, Air.STAIRS, high = 74, pad = { when { fix == good || round && !mend -> Go("Go on") { end(Keepsake("Never use the ending to show the ending. Every reason must come down to the ground.", (if (mend) signs(c, q.given + good, m.prove(maskOf(q.given + good), q.top)!!) else "$top ⇒ ${c.said[m.twins]} ⇒ $top"), "I followed Dev's reasons down and met my own footprints.")) }
        round -> Reach { for (f in pair) Soft(c.said[f], Air.STAIRS, fix == f) { fix = f; if (f == good) { val p = m.prove(maskOf(q.given + good), q.top)!!; w = Walkway(first.stops.mapIndexed { i, x -> if (i == 1) Stop("The triangles match: ${p[0].br.plain}.", x.x, x.y, wide = x.wide) else if (i == 4) Stop(c.said[good], x.x, x.y, true, x.wide) else x }, first.ways.take(4) + listOf(emptyList())); trail = listOf(0 to 1, 1 to 2, 1 to 3, 1 to 4); here = 4; walk.set(1f); sounds.good() } } }
        s.ground -> Go("Back up") { here = 1 }; here == 1 -> {}; else -> Go("Says who?", enabled = !walk.busy) { go(w.ways[here][0]) } } }) { val size = constraints.box(); val d = px()
        Well(size, w, here, trail, walk, "dev$here$round", if (here == 1) setOf(2, 3, 4) else emptySet(), Modifier, if (read) setOf(2, 3, 4) else emptySet()) { go(it) }
        val box = Rect(8 * d, 2 * d, size.width * 0.42f, size.height * 0.33f); val plot = remember(size) { Plot.fit(c.even, box.size, 25 * d).let { Plot(it.rect.translate(box.topLeft), it.bounds) } }; val f = remember { Drawn2(c, c.even) }
        Canvas(Modifier.fillMaxSize()) { drawRoundRect(Color(0xFFFFFBEF), box.topLeft, box.size, CornerRadius(8 * d)); drawRoundRect(Color(0xFF7C9A84), box.topLeft, box.size, CornerRadius(8 * d), style = Stroke(1.5f * d)); plot.ink.clear(); figureOn(plot, names, f, if (fix == good) q.given + good else q.given, paper = Color(0xFFFFFBEF), fill = Color(0x5558B07C), line = 2.4f, letters = 16f) } } }

/** The stairwell itself. Doors that can be reached are bright; the rest wait in the dark. */
@Composable private fun Well(size: Size, w: Walkway, here: Int, trail: List<Pair<Int, Int>>, walk: Run, beat: String, ask: Set<Int>, modifier: Modifier, read: Set<Int> = emptySet(), onDoor: (Int) -> Unit) { val d = px(); val names = rememberNames(); val seen = remember(trail, here) { trail.flatMap { listOf(it.first, it.second) }.toSet() + here }
    val at = remember(size, w) { w.stops.map { s -> val bw = s.wide * d; Rect(Offset((s.x * size.width - bw / 2).coerceIn(6 * d, size.width - bw - 6 * d), (s.y * size.height - 32 * d).coerceIn(4 * d, size.height - 68 * d)), Size(bw, 64 * d)) } }
    fun shown(i: Int) = i in seen && !(walk.busy && trail.last().second == i && trail.count { it.second == i } == 1 && i != 0) || i in ask || i in read
    Canvas(modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A stairwell. You stand at: ${w.stops[here].says}"; shows(Seen(beat, w) { o -> at[o as Int].center }) }.fingerFor(beat, onDown = { true }, onUp = { o, tapped -> if (tapped) at.indices.firstOrNull { at[it].inflate(6 * d).contains(o) }?.let(onDoor) })) {
        for ((i, to) in w.ways.withIndex()) for (j in to) flight(at[i].center, at[j].center, lit = trail.any { it == (i to j) }, back = j < i)
        for ((k, e) in trail.withIndex()) steps(at[e.first].center, at[e.second].center, if (k == trail.lastIndex && walk.busy) walk.v else 1f)
        for ((i, s) in w.stops.withIndex()) { val on = shown(i); val b = at[i]; val r = CornerRadius(9 * d); drawRoundRect(Color(0x4D06251B), b.topLeft + Offset(2 * d, 6 * d), b.size, r)
            if (s.ground && i in seen && on) { drawRoundRect(Color(0xFF6B4A2B), b.topLeft + Offset(0f, 5 * d), b.size, r); drawRoundRect(Color(0xFF8CC63F), b.topLeft, b.size, r); for (k in 0..8) { val x = b.left + (k + 0.6f) * b.width / 9.4f; drawLine(Color(0xFF4F8A1D), Offset(x, b.top + 3 * d), Offset(x - 2.5f * d, b.top - 5 * d), 2 * d, StrokeCap.Round); drawLine(Color(0xFF4F8A1D), Offset(x, b.top + 3 * d), Offset(x + 3 * d, b.top - 4 * d), 2 * d, StrokeCap.Round) } }
            else { drawRoundRect(if (on) Color(0xFFC9B79A) else Color(0xFF26483C), b.topLeft + Offset(0f, 4 * d), b.size, r); drawRoundRect(if (on) Color(0xFFFFF6E0) else Color(0xFF35604F), b.topLeft, b.size, r) }
            if (i == here && !walk.busy) drawRoundRect(Hue.gold, b.topLeft - Offset(2.5f * d, 2.5f * d), Size(b.width + 5 * d, b.height + 5 * d), CornerRadius(11 * d), style = Stroke(4 * d)); if (i in ask) drawRoundRect(Color(0xFF8A1F45), b.topLeft, b.size, r, style = Stroke(2.5f * d))
            if (on) wrapIn(names.set, s.says, b, 16f, Color(0xFF14261D)) else write(names.set, "?", b.center, 40 * d, 24f, Color(0xFFBFE0CF)) } }
    if (!walk.busy) for (j in w.ways[here]) QuietSpot("Door: ${if (shown(j)) w.stops[j].says else "not opened yet"}", at[j].center) { onDoor(j) } }

/** A flight of stairs from above, darker the lower it goes. */
private fun DrawScope.flight(a: Offset, b: Offset, lit: Boolean, back: Boolean) { val d = 1.dp.toPx(); val n = ((b - a).getDistance() / (13 * d)).toInt().coerceAtLeast(4); val u = (b - a) / (b - a).getDistance(); val h = Offset(-u.y, u.x) * 19f * d
    for (k in 0 until n) { val p = mix(a, b, (k + 0.5f) / n); val dark = k.toFloat() / n; drawLine(Color(0x44000000), p - h + Offset(0f, 3 * d), p + h + Offset(0f, 3 * d), 10 * d); drawLine(androidx.compose.ui.graphics.lerp(if (lit) Color(0xFFF1E7C9) else Color(0xFFA9C9B4), if (lit) Color(0xFFB59F6C) else Color(0xFF4F7F6B), dark), p - h, p + h, 9 * d) } }
/** Bare feet, left and right, as far as [t]. */
private fun DrawScope.steps(a: Offset, b: Offset, t: Float) { val d = 1.dp.toPx(); val l = (b - a).getDistance(); val u = (b - a) / l; val h = Offset(-u.y, u.x); val turn = (atan2(u.y, u.x) * 180 / PI).toFloat(); var s = 14 * d; var k = 0
    while (s < l * t) { val c = a + u * s + h * ((if (k % 2 == 0) 6f else -6f) * d); rotate(turn, c) { drawOval(Color(0xFF5B2A4A), c - Offset(6.5f * d, 3.2f * d), Size(10 * d, 6.4f * d)); for (j in -1..1) drawCircle(Color(0xFF5B2A4A), 1.5f * d, c + Offset(6.2f * d, j * 2.7f * d)) }; s += 15 * d; k++ } }
/** Words in a box, in as many lines as they need, smaller only when there is no other way. */
internal fun DrawScope.wrapIn(set: GeoSetter, text: String, box: Rect, size: Float, color: Color) { val d = 1.dp.toPx(); var z = size
    while (true) { val style = sans(z.sp, color, FontWeight.Bold); val room = box.width - 14 * d; val lines = ArrayList<String>(); for (w in text.replace(" = ", "\u00A0=\u00A0").split(" ")) if (lines.isNotEmpty() && set.set(lines.last() + " " + w, style).w <= room) lines[lines.lastIndex] = lines.last() + " " + w else lines += w
        val h = z * 1.22f * density * fontScale; val wide = lines.maxOf { set.set(it, style).w }; if (z <= 11f || lines.size * h <= box.height - 6 * d && wide <= room) { val y = box.center.y - h * (lines.size - 1) / 2; lines.forEachIndexed { i, l -> val b = set.set(l, style); b.draw(this, Offset(box.center.x - b.w / 2, y + i * h - b.h / 2)) }; return }; z -= 1f } }
