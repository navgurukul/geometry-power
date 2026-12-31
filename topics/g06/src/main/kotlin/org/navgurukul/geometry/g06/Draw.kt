package org.navgurukul.geometry.g06

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.simple
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.EllaSays
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.Stage
import kotlin.math.abs

/** The three corners in what was drawn, whichever way it is easiest to see them. Null when it is something else. */
internal fun three(d: Drawn?): List<P>? = (d as? Drawn.Poly)?.takeIf { it.closed && it.ps.size == 3 && corners(it.ps).min() > 1.5 }?.ps
/** Nearly the same triangle, sitting nearly the same way. Size is no difference. */
internal fun much(a: List<P>, b: List<P>): Boolean { val x = corners(a).sorted(); val y = corners(b).sorted(); if (x.indices.any { abs(x[it] - y[it]) > 9 }) return false; val ways = { q: List<P> -> q.indices.map { (q[(it + 1) % 3] - q[it]).dir % 180 } }; val u = ways(a); val v = ways(b); return u.all { s -> v.any { t -> abs(s - t).let { minOf(it, 180 - it) } < 14 } } && (has(Habit.UP, a) == has(Habit.UP, b)) }
/** What to say of ink in which no three corners can be read. */
private fun unread(d: Drawn) = when { d is Drawn.Poly && !d.closed -> "Bring the end 'home' to where you began."; d is Drawn.Poly && simple(d.ps) -> "The tape says ${d.ps.size} sides: ${article(d.ps.size.coerceIn(3, 12))}. Make it 'three'."; d is Drawn.Round -> "Round and lovely, but the tape finds no corner. Give it 'three'."; else -> "I cannot find three corners in that. Draw it bigger, and slower." }
private val Habit.order: Wish? get() = when (this) { Habit.LEVEL -> Wish.NO_LEVEL; Habit.UP -> Wish.POINT_DOWN; else -> null }

/** Draw a triangle. Now one that is not like it. And again: soon a habit shows. */
@Composable internal fun DrawThree(stage: Stage) { val flags = remember { mutableStateListOf<List<P>>() }; var said by remember { mutableStateOf("Draw 'any' triangle on the slate.") }; var wipe by remember { mutableIntStateOf(0) }; var taps by remember { mutableStateOf(false) }; var misses by remember { mutableIntStateOf(0) }; var ask by remember { mutableStateOf<Habit?>(null) }; val sound = LocalSounds.current; var over by remember { mutableStateOf(false) }; var ink by remember { mutableStateOf<Drawn?>(null) }
    fun hang(q: List<P>) { val twin = flags.indexOfFirst { much(it, q) }
        if (twin >= 0 && misses < 2 && ask == null) { misses++; said = "That is flag ${twin + 1} again, or nearly. Make it 'more' different."; return }
        // Judged as it is reported: a side 7 degrees off level is not level, here or there.
        val h = ask; if (h != null) { val kept = h.order?.let { !DrawToOrder.keeps(it, q) } ?: has(h, q); h.order?.let { w -> val p = DrawToOrder(3, w); val right = DrawToOrder.keeps(w, q); stage.answered(p, p.said(q), correct = right, look = Look.of(q), stage = 2) }
            if (kept && misses < 2) { misses++; if (h.order != null) misses = 2; said = h.not(); return } }
        misses = 0; flags += q; sound.good(); wipe++; ink = null
        said = when { flags.size == 1 -> "That is one. Now draw one as 'different' as you can."; flags.size == 2 -> "Another, different from 'both'."; flags.size == 3 -> { val k = habit(flags); ask = k; stage.asked(); "${k.say} ${k.wish}" }; else -> { over = true; "Four flags, four tapes: all the 'same'." } } }
    fun look(d: Drawn?) { val was = ink; ink = d; val q = three(d); if (d == null && was != null) said = when (flags.size) { 0 -> "Draw 'any' triangle on the slate."; 1 -> "Draw one as 'different' as you can."; 2 -> "Draw one different from 'both'."; else -> ask!!.let { "${it.say} ${it.wish}" } }
        if (q != null) said = if (flags.isEmpty()) "Three corners, and home again. Hang it up?" else "Is this one 'different' enough?"
        else if (d != null) said = unread(d) }
    Table(said, pad = { if (over) MainButton("Keep my flags", { val q = flags.minBy { corners(it).min() }; stage.done(Keepsake("All these are triangles. What never changed is the 'edge': closed, straight, 3 sides.", "closed + straight + 3 sides", "Your thinnest: " + degrees(q) + ".")) })
        else { MainButton("Hang it up", { three(ink)?.let { hang(it) } }, enabled = three(ink) != null); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton(if (taps) "Draw with a finger" else "Tap three corners instead", { taps = !taps; ink = null }); if (taps && ink != null) QuietButton("Rub out", { wipe++; ink = null }) } } }) {
        if (over) Measured(flags) else Bunting(flags, slots = 4, tall = 84)
        if (over) WordsOf(Edge(flags.last()).tape(), "triangle")
        else Slate(Modifier.fillMaxWidth().tall(330), wipe, taps) { look(it) } } }
private fun Habit.not() = when (this) { Habit.LEVEL -> "This one has a 'level' side too. Tilt every side."; Habit.UP -> "This one points up too. Put the single corner at the 'bottom'."; Habit.EVEN -> "Its sides are still nearly alike. Make one 'very short'."; Habit.FAT -> "Still broad. Pull one corner 'far' away."; Habit.OPEN -> "Thinner still! Pull one corner 'further'." }

private val STRING = List(8) { if (it < 3) Shop.madder else Shop.marigold }
/** The other way round, for someone who comes back: three flags hang already, and Ella says "every". One drawing can prove her wrong, until she says the one thing that nobody can break. */
@Composable internal fun ProveWrong(stage: Stage) { val flags = remember { mutableStateListOf<List<P>>().also { it += Claim.hers(stage.rng) } }; var claim by remember { mutableStateOf(Claim.next(flags)) }; var laid by remember { mutableStateOf<List<P>?>(null) }; var told by remember { mutableStateOf("") }; val mine = remember { mutableStateListOf<Claim>() }; var tried by remember { mutableIntStateOf(0) }
    var ink by remember { mutableStateOf<Drawn?>(null) }; var wipe by remember { mutableIntStateOf(0) }; var taps by remember { mutableStateOf(false) }; var over by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val p = remember(claim) { Break(claim) }
    LaunchedEffect(claim) { stage.asked() }
    /** Only the first answer to each claim is told: later ones come after help. */
    fun tell(given: String, look: Look? = null) { if (tried++ == 0) stage.answered(p, given, guess = if (claim == Claim.EDGE) 0.5 else 0.2, look = look, stage = 3) }
    fun lay(q: List<P>, say: String) { laid = q; flags += q; told = say; ink = null; wipe++ }
    fun show(q: List<P>) { tell(p.said(q), Look.of(q)); if (claim.holds(q)) { told = claim.kept(q); ink = null; wipe++; sound.pop() } else { mine += claim; sound.good(); lay(q, claim.broken) } }
    fun nobody() { tell(Break.NOBODY); if (claim == Claim.EDGE) { over = true; sound.good() } else lay(Claim.breaker(claim, stage.rng).sized(200.0).ps, claim.shown) }
    fun next() { laid = null; told = ""; tried = 0; claim = Claim.next(flags) }
    val d = ink; val say = when { over -> "Nobody can. Those words are what a triangle 'is'."; d != null -> if (three(d) != null) "Does this one prove her wrong?" else unread(d); told.isNotEmpty() -> told; else -> "Prove her 'wrong' with one triangle. Or can nobody?" }
    Table(say, foot = { mainHigh() + 10.dp + quietHigh() }, pad = {
        if (over) MainButton("Keep my flags", { stage.done(Keepsake("One triangle proves an 'every' wrong. Nobody can break 'closed', 'straight' and '3 sides'.", "closed + straight + 3 sides", mine.lastOrNull()?.mine ?: "")) })
        else if (laid != null) MainButton("What else?", { next() })
        else { MainButton("Show her", { three(ink)?.let { show(it) } }, enabled = three(ink) != null)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { QuietButton("Nobody can", { nobody() }); if (taps && ink != null) QuietButton("Rub out", { wipe++; ink = null }) else QuietButton(if (taps) "Use a finger" else "Tap corners", { taps = !taps; ink = null; told = "" }) } } }) {
        if (over) { Measured(flags.takeLast(4)); WordsOf(Edge(flags.last()).tape(), "triangle") } else { Bunting(flags, slots = 5, tall = 72, colors = STRING); EllaSays(claim.say, Modifier.fillMaxWidth(), if (laid != null) EllaMood.CURIOUS else EllaMood.PROUD)
            val q = laid; if (q != null) Laid(Edge(q).let { e -> val c = e.middle; e.map { it - c } }, Modifier.fillMaxWidth().tall(290), Shop.marigold, "The triangle that proves her wrong") else Slate(Modifier.fillMaxWidth().tall(290), wipe, taps) { ink = it } } } }
