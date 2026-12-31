package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val NIGHT = Brush.verticalGradient(listOf(Color(0xFF1B2C3D), Color(0xFF2E4A5C), Color(0xFF4A5F66))); private val FOG = Color(0xFF253B4E); private val FOGLIGHT = Color(0xFF4C6A80)
private val SEEN = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)) // the sky behind shows through
private val CREAM = Color(0xFFFFF4DE); private val GOLD = Color(0xFFFFD27A)

/** What a player has done to a board so far. */
internal data class Hands(val sent: Set<Char> = emptySet(), val turned: Map<Char, Int> = emptyMap(), val lights: Set<Pair<Char, Place>> = emptySet(), val last: Char? = null) {
    fun tap(c: Char) = copy(sent = if (c in sent) sent - c else sent + c, last = c)
    /** Only one track can be turned: another one swings back. */
    fun turn(c: Char, by: Int): Hands { val n = ((turned[c] ?: 0) + by).coerceIn(-20, 20); return copy(turned = if (n == 0) emptyMap() else mapOf(c to n), last = c) }
}

/** How far out the name of a track stands (below 0: on its right), and how much further out than it has to each of its lamps hangs. */
internal class Seat(val name: Float, val more: Float, val more2: Float)

/** Where everything of a board is drawn. [b] is the way the first road runs. */
internal class Ground(val board: Board, val b: Double, val size: Size, val u: Float, /** How much larger than usual the letters are. */ val big: Float = 1f, /** Look for the best seats, not only for good ones. */ patient: Boolean = true) { private fun put(p: P) = spin(p, P.O, b - 90)
    val feet = board.tracks.associate { it.name[0] to put(board.foot(it)) }; val second = if (board.plus != null) put(board.second) to b - board.plus else null; private val all = feet.values + listOfNotNull(second?.first)
    private val shut = View.of(all, size, 1f).let { v -> val s = org.navgurukul.geometry.kit.geo.Span.of(all); View(v.mid, min(min((size.width - 150 * u) / max(s.w, 1.0), (size.height - 118 * u) / max(s.h, 1.0)).toFloat(), 84 * u / 40)) }
    fun way(k: Track, h: Hands) = b + k.t + (h.turned[k.name[0]] ?: 0)
    fun far(clash: Clash?): View = if (clash != null) { val p = put(clash.at); View.of(all + p + (p + (p - feet.getValue(clash.a.name[0])) * 0.12), size, 52 * u).let { if (it.k > near.k * 0.85f) View((near.mid + p) / 2.0, near.k * 0.85f) else it } } else View(near.mid, near.k * 0.30f)
    fun real(c: Clash) = put(c.at)
    /** Where the thread of a lamp begins, in the middle of its corner. */
    fun thread(at: Offset, road: Double, t: Double, p: Place) = at + ray(road + p.middle(t)) * (24 * u)
    /** Where the lamp of a corner hangs: beside its track, inside the corner, [more] further out than it has to. */
    fun lamp(at: Offset, road: Double, t: Double, p: Place, more: Float = 0f): Offset { val way = road + t + if (p.left) 0.0 else 180.0; val d = ray(way); val m = ray(road + p.middle(t)); val n = Offset(d.y, -d.x).let { if (it dot m > 0) it else -it }; val deg = p.by(t); val along = if (deg < 90) max(52f, ((19 * cos(deg * RAD) + 24) / sin(deg * RAD)).toFloat()) else 50f; return at + d * ((along + more) * u) + n * (19 * u) }
    /** The board as large as it can be drawn with every name and lamp in the picture and clear of the rest. The number is how badly that went. */
    private val laid: Triple<View, Map<Char, Seat>, Float> = run { var best = lay(shut, board.tracks); if (board.level != 5) for (k in if (patient) listOf(1f, 0.93f, 0.86f, 0.8f, 0.74f, 0.68f, 0.62f, 0.55f) else listOf(0.8f)) for (order in listOf(board.tracks.reversed(), board.tracks)) { if (best.third < 3f) break; val x = lay(View(shut.mid, shut.k * k), order); if (x.third < best.third - 1f) best = x }; best }
    val near: View get() = laid.first
    /** How far the board is from being easy to read: below 3 nothing is in the way of anything. */
    val tangle: Float get() = laid.third
    /** One way to seat a track: [things] are its name and then its lamps, [roots] where their threads begin, [own] what it costs whatever the others do. */
    private class Try(val seat: Seat, val things: List<Offset>, val roots: List<Offset>, var own: Float = 0f)
    /** A seat for the name and the lamps of every track, so that nothing covers anything. */
    private fun lay(view: View, order: List<Track>): Triple<View, Map<Char, Seat>, Float> { val plot = view.plot(size); val none = Hands(); val feetAt = feet.mapValues { plot.at(it.value) }; val secondAt = second?.let { plot.at(it.first) }; val first = feetAt.getValue('A')
        fun wide(name: Boolean): Float = if (name) 18f else 27f * big
        fun high(name: Boolean): Float = if (name) 18f else 18f * big
        /** By how many dp two things stand in each other's way: names are round, plates are wider than high. */
        fun crowd(a: Offset, disc: Boolean, o: Offset, round: Boolean): Float { val x = (wide(disc) + wide(round)) * u - abs(a.x - o.x); val y = (high(disc) + high(round)) * u - abs(a.y - o.y); return if (x <= 0 || y <= 0) 0f else min(x, y) / u }
        fun turn(a: Offset, c: Offset, p: Offset) = (c.x - a.x) * (p.y - a.y) - (c.y - a.y) * (p.x - a.x)
        fun cut(a: Offset, c: Offset, p: Offset, q: Offset) = turn(a, c, p) * turn(a, c, q) < 0 && turn(p, q, a) * turn(p, q, c) < 0
        /** Does the thread from [a] to [c] run behind the name or the number at [o]? */
        fun under(a: Offset, c: Offset, o: Offset, name: Boolean): Boolean { if (max(a.x, c.x) < o.x - 40 * big * u || min(a.x, c.x) > o.x + 40 * big * u || max(a.y, c.y) < o.y - 30 * big * u || min(a.y, c.y) > o.y + 30 * big * u) return false; for (i in 0..12) { val p = a + (c - a) * (i / 12f); if (abs(p.x - o.x) < (wide(name) - 1) * u && abs(p.y - o.y) < (high(name) - 1) * u) return true }; return false }
        /** What must not be, for one track: out of the picture, one on another, a thread behind its own name. */
        fun alone(k: Try): Float { var sum = 0f
            for ((i, a) in k.things.withIndex()) { val x = wide(i == 0) * u; val y = high(i == 0) * u; if (a.x < x || a.x > size.width - x || a.y < y || a.y > size.height - y) sum += 60f; for (j in 0 until i) sum += 4 * crowd(a, false, k.things[j], j == 0); if (i > 0) for (j in k.things.indices) if (j != i && under(k.roots[i - 1], a, k.things[j], j == 0)) sum += 40f }
            return sum }
        /** The same for two tracks: one on another, threads that cross, a thread behind something of the other. */
        fun between(k: Try, o: Try): Float { var sum = 0f
            for (j in k.things.indices) for (i in o.things.indices) { val y = k.things[j]; val x = o.things[i]; sum += 6 * crowd(y, j == 0, x, i == 0); if (i > 0 && j > 0 && cut(o.roots[i - 1], x, k.roots[j - 1], y)) sum += 50f; if (i > 0 && under(o.roots[i - 1], x, y, j == 0)) sum += 40f; if (j > 0 && under(k.roots[j - 1], y, x, i == 0)) sum += 40f }
            return sum }
        val names = (if (board.level == 5) listOf(112f) else listOf(52f, 62f, 74f, 88f, 104f)).flatMap { listOf(it, -it) }; val outs = listOf(0f, 14f, 28f, 42f, 56f)
        val tries = board.tracks.associate { k -> val c = feetAt.getValue(k.name[0]); val road = if (k.second) b - board.plus!! else b; val w = way(k, none); val seats = names.flatMap { d -> if (k.lamp2 == null) outs.map { Seat(d, it, 0f) } else outs.take(3).flatMap { m -> outs.take(4).map { Seat(d, m, it) } } }
            val roots = listOfNotNull(thread(c, road, w - road, k.lamp), k.lamp2?.let { thread(secondAt!!, second!!.second, w - second.second, it) })
            k.name[0] to seats.map { s -> val t = Try(s, listOfNotNull(c + ray(w) * (s.name * u), lamp(c, road, w - road, k.lamp, s.more), k.lamp2?.let { lamp(secondAt!!, second!!.second, w - second.second, it, s.more2) }), roots)
                t.own = alone(t) + abs(s.name) * 0.02f + (s.more + s.more2) * 0.1f + (if (s.name > 0 == k.lamp.left) 3f else 0f)
                for (a in t.things) { val n = ray(b + 90); t.own += max(0f, 27 * u - abs((a - first) dot n)) / u; if (secondAt != null) { val m = ray(second!!.second + 90); t.own += max(0f, 27 * u - abs((a - secondAt) dot m)) / u } }
                for (o in board.tracks) if (o !== k) { val n = ray(way(o, none) + 90); t.own += max(0f, 21 * u - abs((t.things[0] - feetAt.getValue(o.name[0])) dot n)) / u * 0.6f }
                t } }
        val out = HashMap<Char, Try>()
        for (go in 0 until 6) { var same = true; for (k in order) { val me = k.name[0]; val s = tries.getValue(me).minBy { t -> var sum = t.own; for ((o, x) in out) if (o != me) sum += between(t, x); sum }; if (out.put(me, s) !== s) same = false }; if (same) break }
        val all = out.values.toList(); var bad = 0f; for (i in all.indices) { bad += alone(all[i]); for (j in 0 until i) bad += between(all[i], all[j]) }
        return Triple(view, out.mapValues { it.value.seat }, bad) }
    fun more2(k: Track) = laid.second.getValue(k.name[0]).more2
    fun more(k: Track) = laid.second.getValue(k.name[0]).more
    fun disc(k: Track, h: Hands, plot: org.navgurukul.geometry.kit.geo.Plot = near.plot(size)) = plot.at(feet.getValue(k.name[0])) + ray(way(k, h)) * (laid.second.getValue(k.name[0]).name * u) }

/** A board and the way its road runs, drawn again a few times if its lamps would stand in each other's way on a small phone. */
internal fun readable(big: Float, make: () -> Pair<Board, Double>): Pair<Board, Double> { var best = make(); var least = Float.MAX_VALUE; var next = best
    for (i in 0 until 10) { val bad = Ground(next.first, next.second, Size(360f, 430f), 1f, big, patient = false).tangle; if (bad < least) { least = bad; best = next }; if (bad < 3f) break; next = make() }
    return best }

/** What a test may want to know about a board. */
internal class BoardSeen(val board: Board, val ground: Ground, val hands: Hands)

/** The tracks in the dark, each with its lamp. A tap chooses a track. */
@Composable
internal fun Land(board: Board, b: Double, hands: Hands, sun: () -> Float, z: () -> Float, go: () -> Float, clash: Clash?, won: Boolean, locked: Boolean, still: Boolean, u: Float, size: Size, onTap: (Char) -> Unit, onLight: (Char, Place) -> Unit) { val big = LocalDensity.current.fontScale.coerceIn(1f, 1.4f); val g = remember(board, b, size, big) { Ground(board, b, size, u, big) }; val set = rememberGeo(); val awake = rememberAwake(); val t = rememberFrames(!still, awake); val dark = board.level == 5; val left = board.tracks.size - hands.lights.size
    fun spots(at: Offset, k: Track) = Place.entries.map { it to at + ray(g.b + it.middle(k.t.toDouble())) * (34 * u) }
    Box(Modifier.fillMaxSize().testTag("board").wakes(awake).semantics { shows(BoardSeen(board, g, hands)) }.finger({ !locked }, onUp = { at, tapped -> if (tapped) { val plot = g.near.plot(size); val near = board.tracks.minBy { k -> val c = plot.at(g.feet.getValue(k.name[0])); val d = ray(g.way(k, hands)); abs((at - c) dot Offset(d.y, -d.x)) + max(0f, abs((at - c) dot d) - 110 * u) }; val c = plot.at(g.feet.getValue(near.name[0]))
        if (dark && left > 0 && (at - c).getDistance() < 58 * u) spots(c, near).minBy { (it.second - at).getDistance() }.let { onLight(near.name[0], it.first) } else if ((at - c).getDistance() < 175 * u) onTap(near.name[0]) } })) {
        Canvas(Modifier.fillMaxSize()) { val v = View.fly(g.near, g.far(clash), z()); val plot = v.plot(size); val thin = 1 - 0.45f * z()
            for (k in board.tracks) { val c = plot.at(g.feet.getValue(k.name[0])); val on = k.name[0] in hands.sent; lane(Skin.TRACKS, c, g.way(k, hands), u, thin = thin, lit = if (on) 0.9f * (1 - 0.5f * z()) else 0f, alpha = if (z() > 0.45f && !on) 0.45f else 1f) }
            crossing(Skin.TRACKS, plot.at(g.feet.getValue('A')), b, u, thin); g.second?.let { (p, d) -> crossing(Skin.TRACKS, plot.at(p), d, u, thin) } }
        Mist({ 1 - sun() }, { t.value }, color = FOG, shade = FOGLIGHT) { val plot = View.fly(g.near, g.far(clash), z()).plot(size); (g.feet.values + listOfNotNull(g.second?.first)).map { Clear(plot.at(it), 96 * u * (1 + 2 * z())) } }
        Canvas(Modifier.fillMaxSize()) { val v = View.fly(g.near, g.far(clash), z()); val plot = v.plot(size); val near = (1 - 2.2f * z()).coerceIn(0f, 1f); val apart = v.k * 40
            if (won && go() > 0.9f) for (k in board.tracks) if (k.name[0] in hands.sent) { val foot = g.feet.getValue(k.name[0]); val way = g.way(k, hands); val a = g.feet.getValue('A') // always where the track crosses the first road
                org.navgurukul.geometry.core.geo.meet(foot, foot + P.polar(1.0, way), a, a + P.polar(1.0, b))?.let { fan(plot.at(it), b, way0(k, hands).toDouble(), 36 * u, 0, u) } }
            for (k in board.tracks) { val c = plot.at(g.feet.getValue(k.name[0])); val name = k.name[0]; val on = name in hands.sent; val way = g.way(k, hands)
                if (near > 0 && on) for (s in 0..1) cart(c + ray(way + 180 * s) * (30 * u), way + 180 * s, u, Dawn.two, near) }
            // All the corners and threads first, then the numbers and names, so that no thread runs over a number.
            for (over in 0..1) for (k in board.tracks) { val c = plot.at(g.feet.getValue(k.name[0])); val name = k.name[0]; val on = name in hands.sent; val way = g.way(k, hands)
                if (near > 0) { val lit = if (dark) hands.lights.filter { it.first == name }.map { it.second } else listOf(k.lamp)
                    if (over == 0 && dark && left > 0 && !locked) for ((p, at) in spots(c, k)) if (name to p !in hands.lights) drawCircle(GOLD.copy(alpha = 0.75f * near), 4.2f * u, at)
                    for (p in lit) { val road = if (k.second) b - board.plus!! else b; hang(set, g, c, road, way - road, p, "${corner(p, board.onItsRoad(k))}°" + (hands.turned[name]?.let { if (it > 0) " ↺$it°" else " ↻${-it}°" } ?: ""), u, near, g.more(k), over == 1) }
                    if (k.lamp2 != null) hang(set, g, plot.at(g.second!!.first), g.second.second, way - g.second.second, k.lamp2, "${board.shown2(k)}°", u, near, g.more2(k), over == 1) }; if (over == 0) continue
                val at = if (near > 0) g.disc(k, hands, plot) else c + ray(way) * 0.0
                if (near > 0) { drawCircle(Color.Black.copy(alpha = 0.25f * near), 16 * u, at + Offset(0f, 2 * u)); drawCircle((if (on) GOLD else Color(0xFFDCE8F0)).copy(alpha = near), 15 * u, at); if (on) drawCircle(CREAM.copy(alpha = near), 18.5f * u, at, style = Stroke(2.2f * u)); plateless(set, k.name, at, 20f, Dawn.ink.copy(alpha = near)) }
                else if (apart > 24 * u || clash != null && (k === clash.a || k === clash.b)) { val e = if (apart > 24 * u) c else c + ray(b) * (if (k === board.tracks.first { it === clash!!.a || it === clash.b }) -15 * u else 15 * u); drawCircle(Dawn.ink, 12.5f * u, e); drawCircle(if (on) GOLD else Color(0xFFDCE8F0), 11 * u, e); plateless(set, k.name, e, 15f) } }
            if (z() > 0.02f) { val s = go(); for (k in board.tracks) if (k.name[0] in hands.sent) { val foot = g.feet.getValue(k.name[0]); val way = g.way(k, hands); for (side in 0..1) { val d = way + 180 * side; val hit = clash?.takeIf { it.a === k || it.b === k }?.let { g.real(it) }?.takeIf { (it - foot) dot P.polar(1.0, d) > 0 }; val end = if (hit != null) (hit far foot) else plot.steps(size.width); cart(plot.at(foot + P.polar(end * s, d)), d, u, Dawn.two, ramp(s, 0f, 0.05f)) } }
                if (clash != null && s > 0.97f) { val c = plot.at(g.real(clash)); drawCircle(Dawn.gap, 24 * u, c, style = Stroke(3 * u)); for (i in 0 until 8) { val d = ray(i * 45.0 + 22); drawLine(Dawn.gap, c + d * (27 * u), c + d * (35 * u), 2.6f * u, StrokeCap.Round) }; plate(set, "${clash.deg}°", c + Offset(0f, (if (c.y > size.height / 2) -52 else 52) * u), 20f, Dawn.gap, Color.Transparent, Color.White) }
 } }
        if (!locked) for (k in board.tracks) { QuietSpot("Track ${k.name}" + if (dark) "" else ", ${board.shown(k)} degrees", g.disc(k, hands)) { onTap(k.name[0]) }
            if (dark && left > 0) for ((p, at) in spots(g.near.plot(size).at(g.feet.getValue(k.name[0])), k)) if (k.name[0] to p !in hands.lights) QuietSpot("Light ${k.name}, ${if (p.ahead) "above" else "below"} ${if (p.left) "left" else "right"}", at, 24.dp) { onLight(k.name[0], p) } } } }
private fun way0(k: Track, h: Hands) = k.t + (h.turned[k.name[0]] ?: 0)

private fun DrawScope.hang(set: GeoSetter, g: Ground, c: Offset, road: Double, t: Double, p: Place, text: String, u: Float, alpha: Float, more: Float, number: Boolean) { val at = g.lamp(c, road, t, p, more); if (number) { plate(set, text, at, 18f, Color(0xFFFFEBB5), Color(0xFF8A5E14), Dawn.ink, alpha); return }; val mid = g.thread(c, road, t, p); drawArc(GOLD.copy(alpha = 0.55f * alpha), -(road + p.from(t)).toFloat(), -p.by(t).toFloat(), true, c - Offset(27 * u, 27 * u), Size(54 * u, 54 * u)); drawArc(GOLD.copy(alpha = alpha), -(road + p.from(t)).toFloat(), -p.by(t).toFloat(), false, c - Offset(27 * u, 27 * u), Size(54 * u, 54 * u), style = Stroke(2.2f * u))
    drawLine(GOLD.copy(alpha = 0.85f * alpha), mid, at, 2f * u, StrokeCap.Round); drawCircle(GOLD.copy(alpha = 0.16f * alpha), 34 * u, at); drawCircle(GOLD.copy(alpha = 0.14f * alpha), 25 * u, at) }

private fun Board.task(level: Int, h: Hands) = when (level) {
    5 -> if (h.lights.size < tracks.size) "The lamps are out: you can light only '${tracks.size - h.lights.size}' ${if (h.lights.isEmpty()) "" else "more "}${if (tracks.size - h.lights.size == 1) "corner" else "corners"}." to "Tap a dot at a crossing." else "Send as many carts as you can, but no two may 'ever' meet." to "Tap the tracks that go."
    6 -> "Turn 'one' track, as little as you can, and send a bigger fleet." to if (h.last == null) "The last track you tap can turn." else "Track ${h.last} can turn."
    7 -> "Two roads, and only track A shows a lamp at both. Send the biggest fleet." to null
    else -> "Send as many carts as you can, but no two may 'ever' meet." to "Tap the tracks: carts run both ways."
}
private fun words(ks: Collection<Char>) = ks.sorted().let { if (it.size == 1) "${it[0]}" else it.dropLast(1).joinToString(", ") + " and " + it.last() }

/** The game: before the mist lifts, choose the biggest fleet in which no two carts can ever meet. Only the first launch of a board says something about the player. */
@Composable
internal fun FleetGame(stage: Stage) { val top = if (stage.depth >= 3) Boards.MOST else if (stage.depth == 2) 6 else 4; var level by remember { mutableIntStateOf((1 + stage.level() * 6).roundToInt().coerceIn(1, top)) }; var round by remember { mutableIntStateOf(0) }; val big = LocalDensity.current.fontScale.coerceIn(1f, 1.4f)
    val (board, b) = remember(round) { readable(big) { Boards.make(level, stage.rng).let { it to stage.bearing(it.by('A').t.toDouble(), most = 20.0) + (it.plus ?: 0) / 2.0 } } }; var hands by remember(round) { mutableStateOf(Hands()) }; var out by remember(round) { mutableStateOf<Sent?>(null) }; var first by remember(round) { mutableStateOf(true) }; var clear by remember(round) { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var best by remember { mutableStateOf("") }
    val sun = rememberEase(0.0, stage.still, round); val z = rememberEase(0.0, stage.still, round); val go = rememberEase(0.0, stage.still, round); val sounds = LocalSounds.current; val buzz = rememberBuzz(); remember(round) { stage.asked(); 0 }
    val clash = remember(out, board) { if (out == Sent.CLASH) board.clash(hands.sent, hands.turned) else null }
    fun launch() { val r = board.judge(hands.sent, hands.turned); out = r; if (first) { first = false; clear = r == Sent.MOST; misses = if (clear) 0 else misses + 1; val look = lookOf(b, board.by('A').t.toDouble(), marked = false, others = board.tracks.size - 2)
            if (board.level == 6) { val (goal, _) = board.turnGoal!!; val turn = hands.turned.entries.firstOrNull(); val k = board.by(goal.first); val mate = board.by(board.turnGoal!!.second.min()); val q = TurnToFit(mate.lamp, mate.shown, k.lamp, k.shown, true); stage.answered(q, if (turn == null) "0" else if (turn.key == goal.first) q.say(turn.value) else "${turn.key} ${q.say(turn.value)}", look = look, stage = 3) }
            else { val q = WhichFleet(board, false); stage.answered(q, hands.sent.sorted().joinToString(""), r == Sent.MOST, look = look, stage = 3) } }
        if (r == Sent.MOST) { best = "${words(hands.sent)}: ${hands.sent.map { board.by(it) }.map { "${board.shown(it)}°" }.distinct().joinToString(" and ")}, and none ever met." }
        sun.walk(1.0, 1500); z.walk(1.0, 2300); go.walk(1.0, 2900) { if (r == Sent.CLASH) sounds.thud() else if (r == Sent.MOST) sounds.good(); if (r != Sent.CLASH) z.walk(0.5, 1100) } }
    fun back() { sun.walk(0.0, 700); z.walk(0.0, 800); go.set(0.0); out = null }
    /** On to other tracks: harder after a clean win, easier after two boards missed in a row. */
    fun fresh() { if (clear) level = min(top, level + 1) else if (misses >= 2) { level = max(1, level - 1); misses = 0 }; round++ }
    val done = out != null && !go.busy; val more = if (out == Sent.FEWER) (if (board.level == 6) board.turnGoal!!.second.size + 1 else board.fleets[0].size) - hands.sent.size else 0
    val say = if (out != null && !done) "The mist lifts." to null else when (out) { null -> board.task(board.level, hands)
        Sent.CLASH -> "${clash!!.a.name} and ${clash.b.name} meet '${metres(clash.out)}' out on the ${if (clash.left) "left" else "right"}, at '${clash.deg}°'." to "Every other pair must miss too."
        Sent.FEWER -> "Safe. But ${if (more == 1) "'one' more" else "'$more' more"} could go with them." to null
        Sent.WIDER -> "Safe. But another track needed a 'smaller' turn." to null
        else -> "The biggest fleet, and no two 'ever' meet." to if (board.plus != null) "On each road, every corner is the same." else "The same corner stands at every crossing." }
    val night = 1 - sun.f; val ink = lerp(Dawn.ink, CREAM, night)
    Box(Modifier.fillMaxSize()) { Canvas(Modifier.fillMaxSize()) { drawRect(NIGHT); drawRect(Dawn.ground, alpha = sun.f) }
        Vale(say.first, say.second, SEEN, ink, lerp(Dawn.glow, GOLD, night), foot = 62.dp, fog = { 1 - sun.f }, mist = FOG, pad = {
            if (out == null) { val c = hands.last; Row2 { if (board.level == 6 && c != null) Card("↺ 1°", says = "Turn track $c 1 degree left") { hands = hands.turn(c, 1); buzz() }; Go("Send them out", hands.sent.size >= 2 && (board.level != 5 || hands.lights.size == board.tracks.size), true) { launch() }; if (board.level == 6 && c != null) Card("1° ↻", says = "Turn track $c 1 degree right") { hands = hands.turn(c, -1); buzz() } } }
            else Row2 { if (out != Sent.MOST) Go("Mend it", done, small = true) { back() } else Go("New tracks", done) { fresh() }
                if (out != Sent.MOST) Card("New tracks", on = done) { fresh() }; Card("Stop here", on = done) { stage.done(Keepsake("Tracks 'never' meet when each one makes the 'same corner' with the road, in the same place. Equal numbers in other places can fool you.", "∠1 = ∠2 ⇔ a ∥ b", best)) } } }) { w, h -> val u = unit(h.value, 400f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }
            Land(board, b, hands, { sun.f }, { z.f }, { go.f }, clash, out == Sent.MOST, out != null || sun.busy, stage.still, u, size, { hands = hands.tap(it); sounds.pop(); buzz() }, { c, p -> hands = hands.copy(lights = hands.lights + (c to p)); sounds.note(660.0, 160); buzz() }) } } }

/** One board to judge, with or without its picture. */
@Composable
internal fun FleetView(stage: Stage, q: WhichFleet, onEnd: (Boolean) -> Unit) { val board = q.board; val big = LocalDensity.current.fontScale.coerceIn(1f, 1.4f); val b = remember(q) { readable(big) { board to stage.bearing(board.by('A').t.toDouble(), most = 20.0) }.second }; var hands by remember(q) { mutableStateOf(Hands()) }; var out by remember(q) { mutableStateOf<Sent?>(null) }; val sun = rememberEase(0.0, stage.still, q); val z = rememberEase(0.0, stage.still, q); val go = rememberEase(0.0, stage.still, q); val sounds = LocalSounds.current; remember(q) { stage.asked(); 0 }
    val clash = remember(out) { if (out == Sent.CLASH) board.clash(hands.sent) else null }; val names = words(board.fleets[0]); val all = if (board.fleets[0].size == 2) "Both" else "All"; val t = board.by(board.fleets[0].first()).t
    val say = when (out) { null -> "Choose the biggest group of tracks in which no two 'ever' meet." to if (q.notes) "You have only notes, one corner each." else "They all run on into the mist, both ways."
        Sent.CLASH -> "${clash!!.a.name} and ${clash.b.name} meet '${metres(clash.out)}' out, at '${clash.deg}°'." to "$names go together."; Sent.MOST -> "$names never meet." to "$all make '$t°' above the track on the left."; else -> "Those are safe, but $names can 'all' go." to "$all make '$t°' above the track on the left." }
    val night = if (q.notes && out == null) 0f else 1 - sun.f; val ink = lerp(Dawn.ink, CREAM, night)
    Box(Modifier.fillMaxSize()) { Canvas(Modifier.fillMaxSize()) { drawRect(NIGHT); drawRect(Dawn.ground, alpha = 1 - night) }
        Vale(say.first, say.second, SEEN, ink, lerp(Dawn.glow, GOLD, night), fog = if (q.notes && out == null) null else ({ 1 - sun.f }), mist = FOG, pad = {
            if (out == null) Go("These never meet", hands.sent.size >= 2, !q.notes) { val r = board.judge(hands.sent); out = r; stage.answered(q, hands.sent.sorted().joinToString(""), r == Sent.MOST, guess = 0.03, look = if (q.notes) null else lookOf(b, t.toDouble(), marked = false, others = board.tracks.size - 2), stage = 3); sun.walk(1.0, 1300); z.walk(1.0, 2000); go.walk(1.0, 2500) { if (r == Sent.MOST) sounds.good() else sounds.thud() } }
            else Go("Go on", !go.busy) { onEnd(out == Sent.MOST) } }) { w, h -> val u = unit(h.value, 400f); val size = with(LocalDensity.current) { Size(w.toPx(), h.toPx()) }
            if (q.notes && out == null) Notes(board, hands) { hands = hands.tap(it); sounds.pop() }
            else Land(board, b, hands, { sun.f }, { z.f }, { go.f }, clash, out == Sent.MOST, out != null, stage.still, u, size, { hands = hands.tap(it); sounds.pop() }, { _, _ -> }) } } }

/** Small cards, one for a track: which corner, and how wide. The drawing on them is only a sign, always the same. */
@Composable
private fun Notes(board: Board, hands: Hands, onTap: (Char) -> Unit) { val set = rememberGeo()
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { T("The little pictures are not to size.", sans(14.sp, Dawn.soft))
        board.tracks.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) { row.forEach { k -> val on = k.name[0] in hands.sent; Press({ onTap(k.name[0]) }, Modifier.size(156.dp, 96.dp).testTag("note").semantics { selected = on; contentDescription = "Track ${k.name}: ${if (k.lamp.ahead) "above" else "below"} it, ${if (k.lamp.left) "left" else "right"} of the road, ${k.shown} degrees" }, color = if (on) Color(0xFFFFE3A1) else Dawn.paper, border = if (on) Dawn.brassDark else Color(0x33203040), shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Canvas(Modifier.size(66.dp)) { val u = density; val c = Offset(size.width / 2, size.height / 2); fan(c, 90 + k.lamp.from(75.0), k.lamp.by(75.0), 24 * u, k.lamp.kind, u); drawLine(Dawn.road, c - ray(90.0) * (31 * u), c + ray(90.0) * (31 * u), 6 * u, StrokeCap.Round); drawLine(Dawn.rut, c - ray(165.0) * (31 * u), c + ray(165.0) * (31 * u), 4 * u, StrokeCap.Round) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { T(k.name, sans(17.sp, Dawn.soft, FontWeight.Bold)); T("${k.shown}°", display(26.sp, Dawn.ink)) } } } } } } } }
