package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.gapToPiece
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// A rubber band round some pegs. Pull one side over another peg, and one more three-cornered piece is inside it: 180° more, every time.

/** Pegs in a rough ring, and a band round some of them. No screens. */
internal object Pegs {
    const val N = 9
    /** Pegs where nobody gets stuck: whatever was hooked before, up to seven corners there is a next one. Always ends. */
    fun make(rng: Random): List<P> { repeat(200) { val turn = rng.nextDouble() * 360; val ps = List(N) { P.polar(98 + 30 * rng.nextDouble(), turn + it * 40 + 14 * (rng.nextDouble() - 0.5)) }; if (easy(ps)) return ps }; return List(N) { P.polar(112.0, it * 40 + 7.0) } }
    private fun easy(pegs: List<P>): Boolean { val ps = listOf(0, 3, 6).map { pegs[it] }; if (signedArea(ps) < 0 || sideFor(pegs, listOf(0, 3, 6), 1) == null) return false; var row = setOf(listOf(0, 3, 6))
        for (n in 4..7) { val now = HashSet<List<Int>>(); for (b in row) { val next = pegs.indices.mapNotNull { p -> if (p in b) null else sideFor(pegs, b, p)?.let { hook(pegs, b, it, p) } }; if (next.isEmpty()) return false; now += next }; row = now }; return true }
    /** The band with peg [p] taken in between its corners [side] and the next; null when it would cross itself, catch another peg or lie too close. */
    fun hook(pegs: List<P>, band: List<Int>, side: Int, p: Int): List<Int>? { if (p in band) return null; val a = band[side]; val b = band[(side + 1) % band.size]; val t = listOf(pegs[a], pegs[p], pegs[b])
        if (signedArea(t) < 250 || pegs.indices.any { it != a && it != b && it != p && holds(t, pegs[it]) }) return null
        val now = band.toMutableList().also { it.add(side + 1, p) }; val ps = now.map { pegs[it] }; return now.takeIf { simple(ps) && corners(ps).all { c -> c in 14.0..346.0 } } }
    /** The side of the band that peg [p] can go to, nearest first. */
    fun sideFor(pegs: List<P>, band: List<Int>, p: Int): Int? = band.indices.filter { hook(pegs, band, it, p) != null }.minByOrNull { gapToPiece(pegs[p], pegs[band[it]], pegs[band[(it + 1) % band.size]]) }
}
private val PINK = Color(0xFFE5177B); private val PINK_DARK = Color(0xFF8E0A49)
private enum class Peg { MAKE, MADE, WATCH, SHOWN, FINISH, FIVE, FIVE_DONE, DO, SEVEN, SEVEN_DONE, ASK }

@Composable
internal fun PegWay(stage: Stage) { val pegs = remember { Pegs.make(stage.rng) }; var band by remember { mutableStateOf(listOf(0, 3, 6)) }; val joined = remember { mutableStateListOf(listOf(0, 3, 6)) }; // Someone who has hooked pegs before is given the total, and finds the band.
    var beat by remember { mutableStateOf(if (stage.depth >= 3) Peg.MAKE else Peg.WATCH) }; val want = remember { listOf(720, 900).random(stage.rng) }; val past = remember { mutableStateListOf<List<Int>>() }; var ready by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var typed by remember { mutableStateOf("") }; var slip by remember { mutableStateOf(false) }; var held by remember { mutableIntStateOf(-1) }; var pull by remember { mutableStateOf<P?>(null) }; var shine by remember { mutableIntStateOf(1) }; var twang by remember { mutableFloatStateOf(1f) }; var show by remember { mutableFloatStateOf(-1f) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake()
    val far = remember { if (stage.depth >= 3) listOf(22, 27, 32).random(stage.rng) else 20 }
    if (beat == Peg.ASK) { val q = remember { if (stage.depth <= 1) Make.catching(Bug.ALWAYS, Fam.INSIDE, stage.rng, 0.15, stage.world) else InsideTotal(far, false, null, false, 0.0, Skin.TILE) }; AskView(stage, q) { stage.done(Keep.cuts("${band.size} pegs: ${band.size - 2} × 180° = ${insideTotal(band.size)}°")) }; return }
    fun hook(side: Int, p: Int): Boolean { val now = Pegs.hook(pegs, band, side, p) ?: return false; past += band; ready = false; joined += listOf(band[side], p, band[(side + 1) % band.size]); band = now; twang = 0f; awake.stir(); buzz(); sounds.note(262.0 * Math.pow(2.0, joined.size / 7.0), 320)
        beat = when { beat == Peg.MAKE -> beat; beat == Peg.WATCH -> Peg.SHOWN; beat == Peg.FINISH -> Peg.FIVE; band.size >= 7 -> Peg.SEVEN; else -> beat }; if (beat == Peg.SHOWN) shine = pegs.indices.first { it !in band && Pegs.sideFor(pegs, band, it) != null }; return true }
    val time = rememberFrames(!stage.still, awake) { dt -> if (twang < 1f) twang = min(1f, twang + dt * 1.6f); if (show >= 0f && beat == Peg.WATCH) { awake.stir(); show += dt / 1.3f; if (show >= 1f) { show = -1f; Pegs.sideFor(pegs, band, shine)?.let { hook(it, shine) } } } }
    val own = beat == Peg.DO || beat == Peg.MAKE; val free = own || beat == Peg.FINISH; val n = band.size; val target = if (beat == Peg.FIVE) 540 else 900
    fun may(p: Int) = p !in band && (own || p == shine)
    fun off() { if (past.isEmpty()) return; band = past.last(); past.removeAt(past.size - 1); joined.removeAt(joined.size - 1); ready = false; twang = 0f; awake.stir(); sounds.pop() }
    fun onPeg(p: Int) { if (free && may(p)) Pegs.sideFor(pegs, band, p)?.let { hook(it, p) } ?: sounds.thud() }
    val say = when (beat) { Peg.MAKE -> if (ready && misses < 2) "$n corners hold ${n - 2} ${if (n == 3) "piece" else "pieces"}: '${insideTotal(n)}°'. You want $want°." else if (misses >= 2) "Each piece is '180°'. How many pieces make $want°?" else "Make a band whose corners make '$want°'. Pull a side over any peg."; Peg.MADE -> "Yes: '${n - 2}' pieces, and always 'two' more corners."; Peg.WATCH -> "Three pegs, one piece: '180°'. Watch one side go over one peg more."; Peg.SHOWN -> "A whole new piece came in. The corners make '180°' more."; Peg.FINISH -> "Now you: pull this side of the band over the peg that 'shines'."; Peg.FIVE, Peg.SEVEN -> if (slip && misses >= 2) "${inWords(n - 2).replaceFirstChar { it.uppercase() }} pieces of 180°: what is ${n - 2} × 180°?" else if (slip) "Count the pieces. Each one makes '180°'." else "${inWords(n).replaceFirstChar { it.uppercase() }} corners now. What do they make 'together'?"
        Peg.FIVE_DONE -> "Yes. One corner more is always one 'piece' more."; Peg.DO -> if (n == 5) "Your turn. Pull any side over 'any' peg, twice." else "One more, wherever you like."; Peg.SEVEN_DONE -> "Yes. Always 'two' more corners than pieces."; else -> "" }
    Deck(say, Ground.TURF, pad = { when (beat) { Peg.MAKE -> Bar { Tab("Take one off", enabled = past.isNotEmpty()) { off() }; Go("It makes $want°", past.isNotEmpty() && !ready) { ready = true; if (insideTotal(n) == want) { sounds.good(); beat = Peg.MADE } else { sounds.thud(); misses++ } } }
        Peg.MADE -> { Sum("${n - 2} pieces × 180° = $want°"); Go("And $far corners?") { beat = Peg.ASK } } Peg.WATCH -> Go("Show me", show < 0f) { if (stage.still) Pegs.sideFor(pegs, band, shine)?.let { hook(it, shine) } else { show = 0f; awake.stir() } }; Peg.SHOWN -> { Sum("180° + 180° = 360°"); Go("Go on") { beat = Peg.FINISH } }; Peg.FINISH -> Sum("360° + ?"); Peg.DO -> Sum("${joined.size} pieces")
        Peg.FIVE, Peg.SEVEN -> Typing(typed, "°", { typed = it }) { if (it == target) { sounds.good(); slip = false; misses = 0; typed = ""; beat = if (beat == Peg.FIVE) Peg.FIVE_DONE else Peg.SEVEN_DONE } else { sounds.thud(); slip = true; misses++; typed = "" } }; Peg.FIVE_DONE -> { Sum("3 pieces × 180° = 540°"); Go("Go on") { beat = Peg.DO } }; Peg.SEVEN_DONE -> { Sum("5 pieces × 180° = 900°"); Go(if (stage.depth <= 1) "Go on" else "And $far corners?") { beat = Peg.ASK } }; else -> Unit } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = View(Offset(w / 2, h / 2), P.O, min(min(w, h) / 292f, 1.45f * d)); val set = rememberGeo()
            // The grass has a layer of its own: it is drawn once, however often the pegs shine.
            Canvas(Modifier.fillMaxSize().graphicsLayer { }) { val u = density; val g = Random(3); repeat(70) { val c = Offset(g.nextFloat() * size.width, g.nextFloat() * size.height); for (a in listOf(75.0, 92.0, 110.0)) drawLine(Color(0xFF4E9A3C).copy(alpha = 0.35f), c, c + ray(a) * (7 * u), 1.4f * u, StrokeCap.Round) } }
            Canvas(Modifier.fillMaxSize().graphicsLayer { }.testTag("pegs").wakes(awake).semantics { contentDescription = "A rubber band round $n pegs, with ${n - 2} pieces inside" }
                .finger(onDown = { o -> val p = v.back(o); val i = band.indices.minBy { gapToPiece(p, pegs[band[it]], pegs[band[(it + 1) % n]]) }; held = if (free && gapToPiece(p, pegs[band[i]], pegs[band[(i + 1) % n]]) * v.u < 34 * d) i else -1; pull = null; free },
                    onMove = { o, _ -> if (held >= 0) pull = v.back(o) }, onUp = { o, tapped -> val p = pegs.indices.minBy { (v.at(pegs[it]) - o).getDistance() }; if (near(v.at(pegs[p]), o, 36 * d)) { if (tapped || held < 0) { if (tapped) onPeg(p) } else if (may(p) && hook(held, p)) Unit else if (p !in band) sounds.thud() }; held = -1; pull = null })) { val u = density; val t = time.value
                for ((i, tri) in joined.withIndex()) { val p = pathOf(tri.map { v.at(pegs[it]) }); val new = i == joined.size - 1 && i > 0; drawPath(p, if (new) Hue.gold.copy(alpha = 0.55f + 0.3f * (1 - twang)) else Color.White.copy(alpha = if (i % 2 == 0) 0.55f else 0.38f)) }
                val pulled = if (show >= 0f) Pegs.sideFor(pegs, band, shine)?.let { it to mix(mid(pegs[band[it]], pegs[band[(it + 1) % n]]), pegs[shine], ease(show).toDouble()) } else pull?.takeIf { held in band.indices }?.let { held to it }
                pulled?.let { (i, p) -> drawPath(pathOf(listOf(v.at(pegs[band[i]]), v.at(p), v.at(pegs[band[(i + 1) % n]]))), Hue.gold.copy(alpha = 0.35f)) }
                for (tri in joined.drop(1)) drawLine(PINK_DARK.copy(alpha = 0.35f), v.at(pegs[tri[0]]), v.at(pegs[tri[2]]), 2 * u, StrokeCap.Round, dashes(u))
                for (i in band.indices) { val a = v.at(pegs[band[i]]); val b = v.at(pegs[band[(i + 1) % n]]); val path = Path().apply { moveTo(a.x, a.y); val pp = pulled?.takeIf { it.first == i }?.second; if (pp != null) { val m = v.at(pp); lineTo(m.x, m.y); lineTo(b.x, b.y) } else { val s = sin(twang * 46f) * exp(-twang * 5f) * 9 * u * (if (twang < 1f) 1f else 0f); val m = (a + b) / 2f; val nn = (b - a).let { Offset(-it.y, it.x) / it.getDistance() }; quadraticTo(m.x + nn.x * s, m.y + nn.y * s, b.x, b.y) } }
                    drawPath(path, Color(0x33000000), style = Stroke(7 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, PINK_DARK, style = Stroke(6.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); drawPath(path, PINK, style = Stroke(4.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                for ((i, p) in pegs.withIndex()) { val c = v.at(p); val lit = may(i) && (free || beat == Peg.WATCH) && (!own || Pegs.sideFor(pegs, band, i) != null); if (lit) { val r = (17 + if (stage.still) 0f else 3 * sin(t * 4)) * u; drawCircle(Color(0xFFFFF3A6).copy(alpha = if (i == shine && !own) 0.95f else 0.5f), r, c); drawCircle(Color(0xFF9A6A00), r, c, style = Stroke(1.6f * u, pathEffect = if (own) dashes(u, 4f, 4f) else null)) }
                    drawCircle(Color(0x44000000), 9.5f * u, c + Offset(2 * u, 4 * u)); drawCircle(Brush.radialGradient(listOf(Color(0xFFF1D2A0), Color(0xFFA86A2E)), c - Offset(3 * u, 3 * u), 13 * u), 9 * u, c); drawCircle(Color(0xFF5B3413), 9 * u, c, style = Stroke(1.4f * u)); drawCircle(Color(0xFF8A5423).copy(alpha = 0.5f), 4 * u, c, style = Stroke(1 * u)) }
                if (beat == Peg.FINISH && pulled == null) Pegs.sideFor(pegs, band, shine)?.let { val a = v.at(mid(pegs[band[it]], pegs[band[(it + 1) % n]])); val b = v.at(pegs[shine]); arrowTo(mix(a, b, 0.06f), mix(a, b, if (stage.still) 0.6f else 0.5f + 0.12f * sin(t * 4)), u, PINK_DARK) }
                // While a total is wanted the pieces keep their numbers to themselves, until the learner says that the band is ready.
                if (beat != Peg.MAKE || ready || misses >= 2) { val seats = seats(u, pegs.map(v::at)); for (tri in joined) { val c = tri.map { v.at(pegs[it]) }.reduce(Offset::plus) / 3f; val near = tri.map { v.at(pegs[it]) }.minBy { (it - c).getDistance() }; stamp(set, "180°", seats.take(c, Math.toDegrees(kotlin.math.atan2((near.y - c.y).toDouble(), (c.x - near.x).toDouble())), 0f), u, Ground.TURF.ink, size = 15f) } } }
            if (free) for (i in pegs.indices) if (may(i) && Pegs.sideFor(pegs, band, i) != null) QuietSpot("Hook the band on peg ${i + 1}", v.at(pegs[i])) { onPeg(i) } } } }
