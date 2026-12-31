package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.StrokeCap
import org.navgurukul.geometry.core.geo.Corner
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz

// Lay your own stones. An empty clay floor, four stones, two places. Which floors carry the top?

internal class Yard(val cast: Cast, val top: Int, val stones: List<Int>) { val m = cast.model; val floors = pick(stones, 2).map { it.toSet() }; val good = floors.filter { m.stands(maskOf(it), top) }
    /** The bracket that a floor holds with, for the notes. */ fun by(f: Set<Int>) = m.prove(maskOf(f), m.twins)?.lastOrNull()?.br
    /** "Does the top stand on these two?", as a question. Whoever says yes to a floor that falls took a bracket that holds nothing, or went by the look. */
    fun ask(f: Set<Int>): Certain { val g = f.sorted(); val on = f + m.seen; return Certain(cast, g, g + top, 0.15, if (m.rules.any { it.out == m.twins && !it.br.holds && on.containsAll(it.legs) }) Bug.REASON else Bug.LOOKS) }
    /** Every floor can be judged, three or four stand, no stone does it alone, and both a stand and a fall have something to show. */
    val fair get() = floors.all { m.known(maskOf(it), top) } && good.size in 3..4 && good.all { by(it) != null } && stones.none { m.stands(bit(it), top) }
    companion object { fun of(stage: Stage): Yard { val rng = stage.rng; if (stage.depth <= 3) { val m = Model.KITE; return Yard(Cast.of(m, stage.pose(), rng, plain = true), m.id("∠ABC = ∠ADC"), listOf("AB = AD", "CB = CD", "∠BAC = ∠DAC", "∠ACB = ∠ACD").map { m.id(it) }) }
        val m = listOf(Model.LEAN, Model.BOW, Model.POSTS).random(rng); val c = Cast.of(m, stage.pose(), rng); return yards(m).random(rng).let { Yard(c, it.first, it.second.shuffled(rng)) } }
        fun yards(m: Model): List<Pair<Int, List<Int>>> { val c = Cast(m, m.points) { it }; return m.stones.flatMap { top -> pick(m.stones - top, 4).map { top to it } }.filter { Yard(c, it.first, it.second).fair } } } }

@Composable internal fun OpenFloor(stage: Stage) { val yard = remember { Yard.of(stage) }; val m = yard.m; val c = yard.cast; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val d = px(); val goal = c.said[yard.top]
    var laid by remember { mutableStateOf(emptyList<Int>()) }; var tried by remember { mutableStateOf(emptyMap<Set<Int>, Boolean>()) }; var bet by remember { mutableStateOf<Boolean?>(null) }; var held by remember { mutableStateOf<Int?>(null) }; var tip by remember { mutableStateOf(Offset.Zero) }; val shake = rememberRun(stage.still); var to by remember { mutableStateOf<List<P>?>(null) }; val key = laid.toSet(); val known = tried[key]; val over = tried.size == yard.floors.size
    val pool = remember { yard.floors.mapNotNull { f -> m.bend(maskOf(f), yard.top)?.let { c.at(it.ps) } } }
    val even = remember { c.fig() }
    fun put(f: Int) { if (shake.busy || bet != null) return; laid = if (f in laid) laid - f else if (laid.size < 2) laid + f else return; sounds.thud(); buzz(); shake.set(0f); to = null }
    fun test(say: Boolean) { bet = say; val ok = key in yard.good; val q = yard.ask(key); stage.answered(q, q.say(if (say) q.facts else q.given), ok == say, guess = 0.5, look = q.look, stage = 3); to = if (ok) null else c.at(m.bend(maskOf(laid), yard.top)!!.ps); shake.go(1300) { tried = tried + (key to ok); if (ok) sounds.good() else sounds.note(220.0) } }
    LaunchedEffect(laid.size == 2 && known == null) { if (laid.size == 2) stage.asked() }
    fun clear() { laid = emptyList(); bet = null; to = null; shake.set(0f) }
    val say = when { bet != null && shake.busy -> if (bet == true) "You say it stands." else "You say it falls."; bet != null && known == true -> "It stands: ${yard.by(key)!!.plain}. The other stones were not needed."
        bet != null -> why(yard, laid); over -> "${words(yard.good.size)} of the six floors stand. In the others, the pieces do not fix the triangle."; laid.size == 2 && known != null -> "You know this floor already. Lift a stone and try another."; laid.size == 2 -> "Does '$goal' stand on these two? The figure will be shaken."; tried.isEmpty() -> "Hold up '$goal' with only 'two' stones. Drag two of these onto the floor."; else -> "Six floors can be laid. Find every one that stands." }
    Place(say, Air.CLAY, high = 74, pad = { when { bet != null -> Go("Clear the floor", enabled = !shake.busy) { clear() }; over -> Go("Go on") { end(stage, yard) }; laid.size == 2 && known == null -> Reach { Soft("It stands", Air.CLAY) { test(true) }; Soft("It falls", Air.CLAY) { test(false) } }; else -> Go("That is all of them", enabled = tried.count { it.value } == yard.good.size && laid.isEmpty()) { end(stage, yard) } } }) { val size = constraints.box()
        val note = Rect(size.width - 112 * d, 4 * d, size.width - 8 * d, 4 * d + size.height * 0.42f); val card = Rect(10 * d, 4 * d, note.left - 8 * d, note.bottom); val plot = remember(size) { Plot.fit(Span.of(c.even + pool.flatten()), card.size, 25 * d).let { Plot(it.rect.translate(card.topLeft), it.bounds) } }
        val plankAt = Rect(Offset(size.width / 2 - 95 * d, card.bottom + 12 * d), Size(190 * d, 36 * d)); val yTray = size.height - 118 * d; val sw = (size.width - 34 * d) / 2; val tray = remember(size) { List(4) { i -> Rect(Offset(12 * d + (i % 2) * (sw + 10 * d), yTray + (i / 2) * 58 * d), Size(sw, 48 * d)) } }
        val floor = Rect(12 * d, plankAt.bottom + 14 * d, size.width - 12 * d, yTray - 12 * d); val pw = minOf(118 * d, (floor.width - 100 * d) / 2 - 8 * d); val ph = minOf(48 * d, floor.height - 14 * d); val places = List(2) { i -> Rect(Offset(if (i == 0) floor.left + 8 * d else floor.right - 8 * d - pw, floor.center.y - ph / 2), Size(pw, ph)) }; val own = Rect(Offset(floor.center.x - 42 * d, floor.center.y - ph / 2), Size(84 * d, ph))
        fun home(f: Int) = if (f in laid) places[laid.indexOf(f)] else tray[yard.stones.indexOf(f)]
        val t = shake.v; val wob = if (bet != null && shake.busy && to == null) (kotlin.math.sin(t * 22) * (1 - t)) else 0f; val now = to?.let { x -> if (t == 1f) x else c.even.zip(x) { a, b -> a + (b - a) * t.toDouble() } } ?: if (wob == 0f) c.even else { val o = org.navgurukul.geometry.core.geo.centroid(c.even); c.even.map { org.navgurukul.geometry.core.geo.spin(it, o, wob * 7.0) } }; val fig = remember(now) { Drawn2(c, now) }; val bad = to != null && t == 1f
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "An empty clay floor with two places. On it: ${laid.joinToString(", ") { c.facts[it].spoken() }.ifEmpty { "nothing" }}. The plank says ${c.facts[yard.top].spoken()}."; shows(Seen("yard${laid.size}$bet", yard) { o -> if (o is Int) home(o).center else places[(o as String).toInt()].center }) }
            .fingerFor(bet, onDown = { o -> held = yard.stones.firstOrNull { home(it).inflate(4 * d).contains(o) }; tip = o; held != null && bet == null }, onMove = { o, _ -> tip = o }, onUp = { o, tapped -> val f = held; held = null; if (f != null) { val on = floor.inflate(12 * d).contains(o); if (tapped || on != (f in laid)) put(f) } })) {
            // Clay tiles underfoot.
            for (k in 0..(size.height / (34 * d)).toInt()) { val y = k * 34 * d; drawLine(Color(0x1F7A2B10), Offset(0f, y), Offset(size.width, y), 1.4f * d); for (j in 0..6) drawLine(Color(0x1F7A2B10), Offset((j * 62 + (k % 2) * 31) * d, y), Offset((j * 62 + (k % 2) * 31) * d, y + 34 * d), 1.4f * d) }
            drawRoundRect(Color(0x33501808), card.topLeft + Offset(2 * d, 4 * d), card.size, CornerRadius(8 * d)); drawRoundRect(Color(0xFFFFF7EE), card.topLeft, card.size, CornerRadius(8 * d)); plot.ink.clear()
            val lit = held?.let { c.facts[it].parts() } ?: emptyList(); figureOn(plot, names, fig, laid, lit, if (bad) c.facts[yard.top].parts() else emptyList(), hidden = shake.busy, paper = Color(0xFFFFF7EE), fill = Color(0x59E8825A), letters = 17f)
            ledger(this, names.set, note, yard, tried, even)
            drawRoundRect(Color(0xFFB65F3C), floor.topLeft, floor.size, CornerRadius(12 * d)); drawRoundRect(Color(0xFFC97450), floor.topLeft + Offset(4 * d, 4 * d), Size(floor.width - 8 * d, floor.height - 8 * d), CornerRadius(10 * d))
            for ((i, p) in places.withIndex()) if (i >= laid.size || laid[i] == held) drawRoundRect(Color(0xFFFFE9DC), p.topLeft, p.size, CornerRadius(7 * d), style = Stroke(2.4f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * d, 6 * d))))
            val fell = bad; val drop = if (fell) 10 * d else 0f; for (i in laid.indices) if (laid[i] != held && laid.size == 2) post(Offset(places[i].center.x, places[i].top + 6 * d), Offset(size.width / 2 + (if (i == 0) -52 else 52) * d, plankAt.bottom + drop), 10f); if (laid.size == 2) post(Offset(own.center.x, own.top + 6 * d), Offset(size.width / 2, plankAt.bottom + drop), 10f)
            plank(names.set, plankAt.translate(Offset(0f, drop + wob * 3 * d)), goal, tilt = if (fell) 9f else 0f, size = 18f); stone(names.set, own, c.said[m.seen], true, size = 14f)
            for (f in yard.stones) if (f != held) stone(names.set, home(f), c.said[f], size = if (f in laid) 16f else 18f)
            held?.let { f -> val b = home(f); stone(names.set, Rect(tip - Offset(b.width / 2, b.height / 2), b.size), c.said[f], lit = true) } }
        if (bet == null) for (f in yard.stones) QuietSpot("Stone ${c.said[f]}" + if (f in laid) ", on the floor" else "", home(f).center) { put(f) } } }
private fun end(stage: Stage, y: Yard) { val f = y.good.first(); stage.done(Keepsake("Often there is more than one road to the same certain thing. Each must fix the triangle.", signs(y.cast, f, y.m.prove(maskOf(f), y.top)!!), "I found ${y.good.size} floors out of six that carry ${y.cast.said[y.top]}.")) }
private fun words(n: Int) = listOf("None", "One", "Two", "Three", "Four", "Five", "Six")[n]
/** Why a floor of two stones is too little. */
private fun why(y: Yard, laid: List<Int>): String { val m = y.m; val x = laid.map { needOf(m.facts[it]) }; return if (Need.SIDE in x && Need.CORNER in x) "It leaned. The corner is not 'between' the two sides, so the third side can swing." else "It leaned. Both stones are still true, but '${y.cast.said[y.top]}' is not." }

/** Six small floors, each with its two stones lit in the figure, and its fate once it is known. */
private fun ledger(s: DrawScope, set: org.navgurukul.geometry.kit.geo.GeoSetter, box: Rect, y: Yard, tried: Map<Set<Int>, Boolean>, fig: Figure) = with(s) { val d = 1.dp.toPx(); drawRoundRect(Color(0x66FFF3E8), box.topLeft, box.size, CornerRadius(8 * d)); val h = box.height / 3; val w = box.width / 2
    for ((i, f) in y.floors.withIndex()) { val c = Offset(box.left + (i % 2 + 0.5f) * w, box.top + (i / 2 + 0.5f) * h); val fate = tried[f]; val b = Rect(c.x - w / 2 + 3 * d, c.y - h / 2 + 3 * d, c.x + w / 2 - 3 * d, c.y + h / 2 - 3 * d); drawRoundRect(if (fate == null) Color(0x40B65F3C) else Color(0xFFFFFBF6), b.topLeft, b.size, CornerRadius(6 * d))
        if (fate == null) write(set, "?", c, w, 18f, Color(0xFF8A3E20)) else { val code = if (fate) y.by(f)?.code else null; val room = Rect(b.left, b.top, b.right, b.bottom - 13 * d); val p = Plot.fit(y.cast.even, room.size, 7 * d).let { Plot(it.rect.translate(room.topLeft), it.bounds) }
            for (g in f) for (x in y.cast.facts[g].parts()) if (x is Corner) corner(p, fig[x.a], fig[x.v], fig[x.b], Color(0xFF7A1050), size = 11.dp) else if (x is Side) drawLine(Color(0xFFFFA62B), p.at(fig[x.a]), p.at(fig[x.b]), 6 * d, StrokeCap.Round)
            for (x in fig.sides) drawLine(Color(0xFF43160A), p.at(fig[x.a]), p.at(fig[x.b]), 1.5f * d, StrokeCap.Round); write(set, code ?: "falls", Offset(c.x, b.bottom - 8 * d), w, 13f, if (fate) Hue.good else Hue.bad); verdict(Offset(b.right - 5 * d, b.top + 5 * d), fate) } } }
