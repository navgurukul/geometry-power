package org.navgurukul.geometry.g37

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Congruent
import org.navgurukul.geometry.core.geo.Dot
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Parallel
import org.navgurukul.geometry.core.geo.Part
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.SquareOn
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberNames
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The set: stones on the floor, planks above them, iron brackets that say what they need, and a sack that finds out.

internal fun needOf(f: Fact) = when (f) { is SameLength -> Need.SIDE; is SameAngle -> Need.CORNER; is SquareOn -> Need.SQUARE; is Congruent -> Need.TWINS; is Parallel -> Need.LINES; else -> Need.SIDE }
/** A stone "AD ⟂ BC" also says that two corners are equal, so it may stand where a corner is asked for. The fact it is there, or null when it does not go in. */
internal fun Model.goes(fact: Int, into: Need): Int? { val n = needOf(facts[fact]); return if (n == into) fact else if (n == Need.SQUARE && into == Need.CORNER) id("∠ADB = ∠ADC").takeIf { it >= 0 } else null }

/** What becomes of a set when the sack lands on it. */
internal enum class Fate { HOLDS, PAINT, LOOP, SLIPS, EMPTY }
internal enum class Under { NOTHING, PAINT, TWINS }

@Stable internal class Rig(val cast: Cast, stones: List<Int>, val top: Int) {
    val mid = cast.model.twins
    var stones by mutableStateOf(stones)
    /** Read off the picture: seen by anyone. */ var raised by mutableStateOf(emptyList<Int>())
    var br by mutableStateOf<Br?>(null); private set
    var legs by mutableStateOf(emptyList<Int?>()); private set
    /** What the top plank stands on. */ var under by mutableStateOf(Under.NOTHING)
    /** Something to say about the last thing the finger did. */ var note by mutableStateOf("")
    var ps by mutableStateOf(cast.even)
    val floor get() = stones + raised
    fun mount(b: Br?, with: List<Int?>? = null) { br = b; legs = with ?: List(b?.needs?.size ?: 0) { null }; note = "" }
    fun lay(s: List<Int>) { stones = s; legs = legs.map { l -> l.takeIf { it == null || it in floor || it == top } } }
    /** Stands [fact] in socket [i]; says why when it does not go in. */
    fun plug(i: Int, fact: Int): Boolean { val b = br ?: return false; val f = cast.model.goes(fact, b.needs[i])
        if (f == null) { note = "This socket takes a '${b.needs[i].word}', and ${cast.said[fact]} is not one."; return false }
        val at = legs.indexOf(fact); if (at == i) return false; legs = legs.mapIndexed { k, l -> if (k == i) fact else if (k == at) null else l }; note = ""; return true }
    fun pullOut(i: Int) { legs = legs.mapIndexed { k, l -> if (k == i) null else l }; note = "" }
    val full get() = br != null && legs.isNotEmpty() && legs.none { it == null }
    /** The rule this bracket and these legs make, or null. */
    val joint: Rule? get() { val b = br ?: return null; if (!full) return null; val l = legs.mapIndexed { i, f -> cast.model.goes(f!!, b.needs[i]) ?: return null }; return cast.model.rule(mid, b, l) ?: (if (b == Br.ASA) cast.model.rule(mid, Br.AAS, l) else if (b == Br.AAS) cast.model.rule(mid, Br.ASA, l) else null) }
    val fate: Fate get() = when { under == Under.PAINT -> Fate.PAINT; under == Under.NOTHING -> Fate.EMPTY; !full -> Fate.EMPTY; joint?.br?.holds != true -> Fate.SLIPS; top in legs.filterNotNull() -> Fate.LOOP; else -> Fate.HOLDS }
    /** The whole argument in signs. */
    val line: String get() = legs.filterNotNull().joinToString(", ") { cast.said[it] } + ", so ${cast.said[mid]} (${br?.code})"
}

/** Where everything stands, in pixels. */
internal class Lay(val size: Size, d: Float, val storeys: Int, val floor: List<Int>, sockets: Int, share: Float) { private val w = size.width; private val h = size.height
    val wall = Rect(14 * d, 3 * d, w - 14 * d, h * share); val ground = h - 40 * d; val stoneTop = h - 54 * d
    val top = Rect(Offset(40 * d, wall.bottom + 12 * d), Size(w - 80 * d, 34 * d)); val hook = Offset(w / 2, top.bottom + 13 * d)
    private val rest = stoneTop - hook.y - 13 * d; val mid = Rect(Offset(w / 2 - 122 * d, hook.y + 13 * d + max(20 * d, rest * 0.2f)), Size(244 * d, 36 * d))
    val sockets = List(sockets) { i -> Offset(w / 2 + (i - (sockets - 1) / 2f) * 78 * d, mid.bottom + 14 * d) }
    private val gap = 7 * d; private val sw = min(124 * d, (w - 16 * d - gap * (floor.size - 1)) / max(1, floor.size))
    val stones = floor.indices.map { i -> Rect(Offset(w / 2 + (i - (floor.size - 1) / 2f) * (sw + gap) - sw / 2, stoneTop), Size(sw, 47 * d)) }
    fun stone(f: Int) = floor.indexOf(f).takeIf { it >= 0 }?.let { stones[it] }
    val sackX = w - 60 * d }

/**
 * The set on screen. Pull a post up from a stone (or tap the stone, then the socket). [tapWall] hears a tap on a side or on the crossing; [grips] are corners to pull on the wall, told to [onPull].
 * [lean] moves the picture from [Rig.ps] to [to].
 */
@Composable internal fun BoxScope.SetScene(size: Size, rig: Rig, beat: String, drop: Run, live: Boolean, storeys: Int = 2, share: Float = 0.4f, air: Air = Air.STUDIO, marks: List<Int> = rig.floor, loops: Boolean = false, lean: Run? = null, to: List<P>? = null, grips: String = "", glow: List<Part> = emptyList(), onPull: (Char, P) -> Unit = { _, _ -> }, tapStone: ((Int) -> Unit)? = null, tapWall: ((Part) -> Unit)? = null, more: List<List<P>> = emptyList(), sack: Boolean = true, onLeg: () -> Unit = {}) {
    val d = px(); val names = rememberNames(); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val cast = rig.cast; val floor = rig.floor; val br = rig.br
    val lay = remember(size, storeys, floor, br, share) { Lay(size, d, storeys, floor, br?.needs?.size ?: 0, share) }
    val plot = remember(size, lay.wall, cast, to, more) { Plot.fit(Span.of(cast.even + (to ?: emptyList()) + more.flatten()), Size(lay.wall.width - (if (sack) 62 else 8) * d, lay.wall.height), 33 * d).let { p -> Plot(p.rect.translate(lay.wall.topLeft + Offset(4 * d, 0f)), p.bounds) } }
    val t = lean?.v ?: 0f; val now = if (to == null || t == 0f) rig.ps else if (t == 1f) to else rig.ps.zip(to) { a, b -> a + (b - a) * t.toDouble() }; val fig = remember(cast, now) { Drawn2(cast, now) }
    var held by remember(beat) { mutableStateOf<Int?>(null) }; var tip by remember(beat) { mutableStateOf(Offset.Zero) }; var chosen by remember(beat) { mutableStateOf<Int?>(null) }; var mode by remember(beat) { mutableStateOf("") }; var grip by remember(beat) { mutableStateOf(' ') }
    LaunchedEffect(drop.busy) { if (drop.busy) { kotlinx.coroutines.delay(330); sounds.thud(); buzz() } }

    fun rect(f: Int): Rect = lay.stone(f) ?: if (f == rig.top) lay.top else lay.mid
    val ready = rig.full && rig.under == Under.NOTHING
    fun sources() = floor + (if (ready) listOf(rig.mid) else emptyList()) + (if (loops) listOf(rig.top) else emptyList())
    fun plug(i: Int, f: Int) { if (f != rig.mid && rig.plug(i, f)) { sounds.pop(); buzz(); chosen = null; onLeg() } }
    fun hang() { rig.under = Under.TWINS; rig.note = ""; sounds.pop(); buzz(); chosen = null; onLeg() }
    fun nearest(o: Offset): Int? = lay.sockets.indices.minByOrNull { (lay.sockets[it] - o).getDistance() }?.takeIf { (lay.sockets[it] - o).getDistance() < 46 * d }
    fun wallAt(o: Offset): Part? { val f = fig.fig; for (p in f.points) if (p !in cast.model.points.take(0) && (plot.at(f[p]) - o).getDistance() < 24 * d && cast.rows.size == 2 && cast.rows.all { it[1] == p[0] }) return Dot(p)
        return f.sides.minByOrNull { s -> gapTo(o, plot.at(f[s.a]), plot.at(f[s.b])) }?.takeIf { s -> gapTo(o, plot.at(f[s.a]), plot.at(f[s.b])) < 24 * d } }
    fun source(f: Int) { chosen = if (chosen == f) null else f; rig.note = "" }

    Studio(size, lay.wall, lay.ground, air)
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = scene(rig, storeys); shows(Seen(beat, rig) { o -> when (o) { is P -> plot.at(o); is Int -> rect(o).let { Offset(it.center.x, it.top + 6 * d) }; is String -> if (o == "top") lay.hook else lay.sockets[o.toInt()]; else -> Offset.Zero } }) }
        .fingerFor(beat, onDown = { o -> val g = grips.minByOrNull { (plot.at(fig.fig["$it"]) - o).getDistance() }?.takeIf { live && (plot.at(fig.fig["$it"]) - o).getDistance() < 40 * d }; val f = if (!live) null else sources().firstOrNull { rect(it).inflate(5 * d).contains(o) }
            mode = when { g != null -> { grip = g; "PULL" }; f != null -> { held = f; tip = o; "LEG" }; live && nearest(o) != null -> "SOCKET"; live && (lay.hook - o).getDistance() < 34 * d -> "HOOK"; live && tapWall != null && lay.wall.contains(o) -> "WALL"; else -> "" }; mode != "" },
            onMove = { o, _ -> if (mode == "PULL") onPull(grip, plot.back(o)) else if (mode == "LEG") tip = o },
            onUp = { o, tapped -> val f = held; held = null
                when (mode) { "LEG" -> if (f != null) { if (tapped) { if (tapStone != null && f in floor) tapStone(f) else source(f) } else if (f == rig.mid) { if ((lay.hook - o).getDistance() < 60 * d || o.y < lay.mid.top && lay.top.inflate(10 * d).contains(o)) hang() } else nearest(o)?.let { plug(it, f) } }
                    "SOCKET" -> if (tapped) nearest(o)?.let { i -> val c = chosen; if (c != null) plug(i, c) else if (i < rig.legs.size && rig.legs[i] != null) rig.pullOut(i) }
                    "HOOK" -> if (tapped && chosen == rig.mid) hang()
                    "WALL" -> if (tapped) wallAt(o)?.let { tapWall?.invoke(it) } }; mode = "" })) {
        plot.ink.clear(); val v = drop.v; val hit = part(v, 0f, 0.24f); val after = part(v, 0.24f, 1f); val fate = rig.fate; val falls = v > 0f && fate != Fate.HOLDS
        val moving = lean?.busy == true; val broken = to != null && t == 1f; val bad = if (broken && rig.top !in marks) cast.facts[rig.top].parts() else emptyList()
        val lit = chosen ?: held; val glows = glow + (if (lit != null && lit in floor) cast.facts[lit].parts() else emptyList())
        figureOn(plot, names, fig, marks, glows, bad, grips, hidden = moving, letters = 18f)
        // How far down things have come: they fall like anything else.
        val down = if (falls) min(1f, after * after * 5f) else 0f; val dip = if (!falls && v > 0.24f) (sin(after * 6 * PI) * exp(-5.0 * after)).toFloat() * 5 * d else 0f
        val two = storeys == 2; val low = lay.stoneTop - 22 * d; val topAt = if (falls) mix(lay.top.top, low - (if (two) 34 * d else 8 * d), down) else lay.top.top + dip; val midAt = if (falls && two) mix(lay.mid.top, low - 4 * d, down) else lay.mid.top + dip * 0.6f
        val turn = if (falls) (if (fate == Fate.LOOP) 2f else 7f) * down else 0f
        // Threads hold up whatever is not yet asked to stand by itself.
        if (v == 0f) { val c = Color(0x99FFF4E4); for (x in listOf(lay.top.left + 14 * d, lay.top.right - 14 * d)) drawLine(c, Offset(x, lay.wall.bottom), Offset(x, lay.top.top), 1.3f * d); if (two && rig.under != Under.TWINS) for (x in listOf(lay.mid.left + 12 * d, lay.mid.right - 12 * d)) drawLine(c, Offset(x, lay.top.bottom), Offset(x, lay.mid.top), 1.3f * d) }
        if (rig.under == Under.PAINT) paintedPost(Offset(size.width / 2, lay.ground), Offset(size.width / 2, lay.top.bottom), if (v == 0f) 0f else part(v, 0.2f, 0.5f))
        val slide = if (fate == Fate.SLIPS && v > 0f) part(after, 0f, 0.3f) * 70 * d else 0f
        if (two) { for ((i, f) in rig.legs.withIndex()) if (f != null) { val s = lay.sockets[i]; val high = Offset(s.x + slide, midAt + lay.mid.height + 14 * d)
                if (f == rig.top) { val e = Offset(size.width - 20 * d, (topAt + midAt) / 2 + 26 * d); val b = Offset(max(high.x + 30 * d, e.x - 18 * d), high.y + 34 * d); post(e, Offset(lay.top.right - 16 * d, topAt + lay.top.height), 11f); post(b, e, 11f); post(b, high, 11f) }
                else lay.stone(f)?.let { r -> val fallen = falls && down > 0.15f; if (!fallen) post(Offset(r.center.x, r.top + 4 * d), high) else post(Offset(r.center.x - 8 * d, r.top + 6 * d), Offset(r.center.x - 8 * d + 46 * d * down, r.top + 6 * d - mix(60f, 7f, down) * d)) } }
            if (rig.under == Under.TWINS) post(Offset(size.width / 2, midAt), Offset(size.width / 2, topAt + lay.top.height + 13 * d))
            val hot = if (lit != null || rig.legs.any { it != null }) 1f else 0.4f
            br?.needs?.forEachIndexed { i, n -> val s = lay.sockets[i]; val c = Offset(s.x + slide, midAt + lay.mid.height + 14 * d + slide * 0.3f); socket(c, n, i < rig.legs.size && rig.legs[i] != null, if (live && i < rig.legs.size && rig.legs[i] == null && v == 0f) hot else 0f) }
            if (br != null) drawRect(Hue.iron, Offset(lay.sockets.first().x - 26 * d + slide, midAt + lay.mid.height - 2 * d), Size(lay.sockets.last().x - lay.sockets.first().x + 52 * d, 5 * d))
            plank(names.set, lay.mid.translate(Offset(0f, midAt - lay.mid.top)), cast.said[rig.mid], -turn * 0.6f, lit == rig.mid)
            socket(Offset(lay.hook.x, topAt + lay.top.height + 13 * d), Need.TWINS, rig.under == Under.TWINS, if (live && ready) 1f else 0f, 50f) }
        plank(names.set, lay.top.translate(Offset(0f, topAt - lay.top.top)), cast.said[rig.top], turn, lit == rig.top)
        for ((i, f) in floor.withIndex()) stone(names.set, lay.stones[i], cast.said[f], f == cast.model.seen, f == lit)
        if (sack) { val x = lay.sackX; val home = lay.wall.top + 74 * d; val on = topAt + 2 * d; val y = if (v == 0f) home else if (v < 0.24f) mix(home, on, hit * hit) else if (falls) mix(lay.top.top, lay.stoneTop + 4 * d, down) else on
            if (v == 0f) drawLine(Color(0xFF6B4A22), Offset(x, 0f), Offset(x, home - 36 * d), 2.4f * d); sack(Offset(x, y), 19 * d, if (v < 0.24f) 0f else max(0f, 1f - after * 3)); dust(Offset(x, if (falls) lay.stoneTop else on), if (falls) part(after, 0.42f, 1f) else after) }
        val h = held; if (h != null && mode == "LEG") { val r = rect(h); val from = if (h == rig.top) Offset(r.right - 24 * d, r.bottom) else Offset(r.center.x, r.top + 4 * d); val snap = if (h == rig.mid) lay.hook.takeIf { (it - tip).getDistance() < 60 * d } else nearest(tip)?.let { lay.sockets[it] }; if ((tip - from).getDistance() > 12 * d) { post(from, snap ?: tip, lit = true); drawCircle(Hue.gold, 7 * d, snap ?: tip); if (snap != null) drawCircle(Hue.gold.copy(alpha = 0.4f), 26 * d, snap) } } }
    // The same for someone who cannot see or drag.
    if (live) { for ((i, f) in floor.withIndex()) QuietSpot("Stone ${cast.said[f]}" + if (f == chosen) ", chosen" else "", lay.stones[i].center) { if (tapStone != null) tapStone(f) else source(f) }
        if (storeys == 2) { br?.needs?.forEachIndexed { i, n -> val l = rig.legs.getOrNull(i); QuietSpot("Socket ${i + 1}, takes a ${n.word}" + if (l != null) ", holds ${cast.said[l]}" else "", lay.sockets[i]) { val c = chosen; if (c != null) plug(i, c) else if (l != null) rig.pullOut(i) } }
            if (ready) QuietSpot("Stand ${cast.said[rig.top]} on the matching triangles", lay.hook) { hang() }; if (loops) QuietSpot("Plank ${cast.said[rig.top]}" + if (chosen == rig.top) ", chosen" else "", lay.top.center) { source(rig.top) } }
        if (tapWall != null) { for (s in fig.fig.sides) QuietSpot("Side ${s.a}${s.b} in the picture", (plot.at(fig.fig[s.a]) + plot.at(fig.fig[s.b])) / 2f) { tapWall(s) }; if (cast.rows.size == 2) QuietSpot("The crossing in the picture", plot.at(fig.fig["${cast.rows[0][1]}"])) { tapWall(Dot("${cast.rows[0][1]}")) } }
        for (g in grips) QuietSpot("Corner $g, pull it", plot.at(fig.fig["$g"])) { onPull('!', P.O) } } }
private fun scene(rig: Rig, storeys: Int): String = "On the floor: ${rig.floor.joinToString(", ") { rig.cast.facts[it].spoken() }.ifEmpty { "nothing" }}. The top plank says ${rig.cast.facts[rig.top].spoken()}." + if (storeys < 2 || rig.br == null) "" else " Under the matching triangles is the bracket ${rig.br!!.plain}."
internal fun gapTo(p: Offset, a: Offset, b: Offset): Float { val u = b - a; val l = u.getDistanceSquared(); if (l < 1f) return (p - a).getDistance(); val t = (((p - a).x * u.x + (p - a).y * u.y) / l).coerceIn(0f, 1f); return (p - a - u * t).getDistance() }
/** Three stitches of light, to say "tap here". */
internal fun DrawScope.beckon(c: Offset, t: Float) { val r = (17 + 5 * sin(t * 4)).dp.toPx(); drawCircle(Hue.gold, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())); drawLine(Hue.gold, c - Offset(0f, r + 12.dp.toPx()), c - Offset(0f, r + 4.dp.toPx()), 3.dp.toPx(), StrokeCap.Round) }
