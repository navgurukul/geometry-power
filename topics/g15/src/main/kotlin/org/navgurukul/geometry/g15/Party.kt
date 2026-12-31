package org.navgurukul.geometry.g15

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Drag
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Confetti
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.EllaMood
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.wakes

// The game: "The guest with no reflection". Some of the figures in the hall are guests, some are only their twins in a glass nobody can see, and one has no twin at all.

/** What the learner has set in one hall. */
internal class Plan(val hall: Hall) { private val free = STARTS.maxBy { (p, q) -> hall.people.minOf { min(it far p, it far q) }.coerceAtMost(1.6) }; var a by mutableStateOf(free.first); var b by mutableStateOf(free.second); var hung by mutableStateOf(false); val ghosts = mutableStateListOf<Int>(); var nobody by mutableStateOf(false); val threads = mutableStateListOf<Pair<Int, Int>>(); var clue by mutableStateOf(false)
    val glass get() = Glass(a, b - a); val ready get() = hung && (ghosts.isNotEmpty() || nobody)
    val rightGlass get() = hung && glass.same(hall.glass, 0.05); val right get() = rightGlass && ghosts.toSet() == hall.ghosts
    /** Ties two together; each has room for one thread. The same two again: the thread comes off. */
    fun tie(i: Int, j: Int) { val had = threads.any { setOf(it.first, it.second) == setOf(i, j) }; threads.removeAll { it.first == i || it.second == i || it.first == j || it.second == j }; if (!had) threads += min(i, j) to max(i, j) }
    fun mark(i: Int) { nobody = false; if (i in ghosts) ghosts.remove(i) else { if (hall.level != 6) ghosts.clear(); ghosts += i } }
    fun move(first: Boolean, to: P): Boolean { val p = whole(to, 0.5).let { P(it.x.coerceIn(-Hall.EDGE, Hall.EDGE), it.y.coerceIn(-Hall.EDGE, Hall.EDGE)) }; if (p far (if (first) b else a) < 0.9 || p == if (first) a else b) return false; if (first) a = p else b = p; hung = true; return true }
    fun solve() { val h = Hall.hooks(hall.glass)!!; a = h.first; b = h.second; hung = true; ghosts.clear(); ghosts += hall.ghosts; nobody = hall.ghosts.isEmpty() } }

/** Where the glass may wait: along the lower, the upper or a side wall, clear of the people. */
private val STARTS = listOf(3.0, 2.0, 4.0, 1.5).flatMap { x -> listOf(-5.5, 5.5).map { P(-x, it) to P(x, it) } } + listOf(3.0, 2.0, 4.0).flatMap { y -> listOf(5.5, -5.5).map { P(it, -y) to P(it, y) } }

private enum class Act { DARK, LIGHT, SIDE, END, ELLA }
/** Chosen on the floor: a guest from 0 on, or a ring of the glass. */
private const val RING_A = -2; private const val RING_B = -3; private const val NOTHING = -1

@Composable internal fun HallAtNight(stage: Stage) { var night by remember { mutableIntStateOf(0) }; var level by remember { mutableIntStateOf((stage.level() * 6).roundToInt().coerceIn(1, 6)) }; var forElla by remember { mutableStateOf(false) }; val best = remember { arrayOf("") }
    val end = { stage.done(Keepsake("Halfway between a pair, 'square' to their thread: there hangs the glass.", "AA′ ⟂ mirror", best[0])) }
    if (forElla) SetForElla(stage) { end() } else key(night) { Night3(stage, level, { best[0] = it }, { all -> if (all) level = min(6, level + 1); night++ }, { forElla = true }, end) } }

@Composable private fun Night3(stage: Stage, level: Int, onFound: (String) -> Unit, onMore: (Boolean) -> Unit, onElla: () -> Unit, onEnd: () -> Unit) { val t = Hue.hall; val rng = stage.rng; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake)
    val plans = remember { stage.asked(); listOf(max(1, level - 1), level, level).map { Plan(Hall.make(it, rng)) } }; var at by remember { mutableIntStateOf(0) }; val plan = plans[at]; val hall = plan.hall; var act by remember { mutableStateOf(Act.DARK) }; var chosen by remember { mutableIntStateOf(NOTHING) }; var pull by remember { mutableStateOf<P?>(null) }; val before = remember { mutableStateListOf<Boolean>() }; var mending by remember { mutableStateOf(false) }; var side by remember { mutableIntStateOf(0) }
    val light = rememberEase(0.0, stage.still); val wave = rememberEase(0.0, stage.still); var waving by remember { mutableIntStateOf(NOTHING) }; var guest by remember { mutableIntStateOf(NOTHING) }
    val lit = act != Act.DARK; val open = act == Act.DARK || mending && !plan.right
    fun go(i: Int) { at = i; chosen = NOTHING; mending = false; wave.set(0.0); waving = NOTHING; awake.stir() }
    fun lights() { for (p in plans) { val c = p.hall.couples.first(); val q = HangMirror(p.hall.people[c.first], p.hall.people[c.second], p.hall.tiles); val name = p.glass.let { g -> Glass(neat(g.at), g.run).name() }; stage.answered(q, if (p.rightGlass) q.answer else if (name == q.answer) "about $name" else name, p.rightGlass, hints = if (p.clue) 1 else 0, stage = 3); before += p.right }
        act = Act.LIGHT; go(0); light.go(1.0, 900) { if (plans[0].right) sounds.good() else sounds.thud() } }
    fun after() { plans[at].let { p -> if (p.right) onFound("${place(p.hall.people[p.hall.couples[0].first])} and ${place(p.hall.people[p.hall.couples[0].second])} were a pair: the glass was ${p.hall.glass.name()}.") }; if (at < 2) { go(at + 1); if (plans[at].right) sounds.good() } else { mending = false; chosen = NOTHING; act = if (hall.real != 0) Act.SIDE else Act.END } }
    val pairs = Hall.couples(hall.people, plan.glass).size; val alone = Hall.alone(hall.people, plan.glass); val won = before.count { it }
    val (task, under) = when (act) {
        Act.DARK -> (if (level == 1 && at == 0) "Some of these are only 'twins' in a hidden mirror. 'One' has no twin." else if (hall.level == 6) "Find the mirror. Tonight there may be 'two' ghosts, or none at all." else if (hall.level == 5) "No tiles tonight. Where is the 'mirror', and who has no twin?" else "Where is the unseen 'mirror', and who has 'no twin'?") to
            (if (chosen >= 0) "Tap a second one to tie them." else if (chosen < NOTHING) "Drag the ring, or tap where it should go." else if (plan.threads.isEmpty() && !plan.hung) "Drag a thread from one to another." else if (!plan.hung) "Now hang the glass by its two rings." else if (!plan.ready) (if (hall.level == 6) "Tap each one with no twin, if any." else "Tap the one with no twin.") else "")
        Act.LIGHT -> if (plan.right) "All of them have a twin in your glass${if (hall.ghosts.isEmpty()) "." else if (hall.ghosts.size == 1) ", but not the 'ghost'." else ", but not the two 'ghosts'."}" to (if (hall.ghosts.isEmpty()) "Nobody was a ghost." else if (hall.ghosts.size == 1) "Nobody stands where its twin would be." else "Nobody stands where their twins would be.") else (if (plan.rightGlass) "The glass is right. Look again: who stands 'alone'?" else "Your glass pairs ${if (pairs == 0) "nobody" else if (pairs == 1) "one couple" else "$pairs couples"}. ${alone.size} ${if (alone.size == 1) "stands" else "stand"} 'alone'.") to (if (mending) "With the lights on, you can mend it." else "")
        Act.SIDE -> if (side == 0) "One last thing: which side is the 'real' hall?" to "The other side is only in the glass." else (if (side == hall.real) "Yes: the ghost has 'no twin', so it stands on the real side." else "The 'other' side: the ghost has no twin, so it must be real.") to ""
        else -> (when (won) { 3 -> "Three halls, all found in the 'dark'."; 0 -> "Tonight the lights helped. Next time start from one pair: the glass hangs 'halfway'."; 1 -> "One hall found in the 'dark', the others with light."; else -> "Two halls found in the 'dark', one with light." }) to "" }
    Place(t, task, under, low = 122, pad = { when (act) {
        Act.DARK, Act.LIGHT -> { if (open) { if (chosen >= 0) Line { Card(t, if (chosen in plan.ghosts) "Not a ghost" else "This is the ghost") { plan.mark(chosen); buzz(); chosen = NOTHING } } else if (chosen < NOTHING) Nudges(t, "Ring") { d -> if (plan.move(chosen == RING_A, (if (chosen == RING_A) plan.a else plan.b) + d * 0.5)) buzz() }
                else Line { if (act == Act.DARK && !plan.clue) Card(t, "A clue", size = 16) { plan.clue = true; waving = rng.nextInt(hall.couples.size); awake.stir(); wave.set(0.0); wave.go(1.0, 2600, even = true) }; if (hall.level == 6) Card(t, "No ghost here", picked = plan.nobody, size = 16) { plan.nobody = !plan.nobody; plan.ghosts.clear() }; if (mending) Card(t, "Show me", size = 16) { plan.solve(); sounds.pop() } } }
            if (act == Act.DARK) Line { if (at > 0) Card(t, "Back") { go(at - 1) }; Go(t, if (at < 2) "Next hall" else "Lights!", if (at < 2) plan.ready else plans.all { it.ready }) { if (at < 2) go(at + 1) else lights() } }
            else if (plan.right) Go(t, "Next", light.v == 1.0) { after() } else if (!mending) Go(t, "Mend it") { mending = true } }
        Act.SIDE -> if (side == 0) Line { Card(t, "The gold side") { side = 1; if (hall.real == 1) sounds.good() else sounds.thud() }; Card(t, "The blue side") { side = -1; if (hall.real == -1) sounds.good() else sounds.thud() } } else Go(t, "Next") { act = Act.END }
        else -> { Go(t, "Another night") { onMore(won == 3) }; Line { Card(t, "Set a hall for Ella") { onElla() }; Card(t, "Stop here") { onEnd() } } } } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-5.9, -6.7), P(5.9, 6.1)), s, 3 * d) }; val art = remember(s, d, hall.tiles) { HallArt(plot, s, d, hall.tiles) }; val ps = hall.people
        val sides = remember(plot, hall, act) { if (act == Act.SIDE) half(plot, hall.glass, 1, 24.0) to half(plot, hall.glass, -1, 24.0) else null }
        fun who(o: Offset, r: Float) = ps.indices.filter { (plot.at(ps[it]) - o).getDistance() < r }.minByOrNull { (plot.at(ps[it]) - o).getDistance() }
        fun ring(o: Offset) = listOf(RING_A to plan.a, RING_B to plan.b).map { it.first to (plot.at(it.second) - o).getDistance() }.minBy { it.second }.takeIf { it.second < 27 * d }
        val hands = Modifier.strokes(Triple(at, act, mending), onDown = { o -> if (!open) false else { val r = ring(o); val w = who(o, 24 * d); guest = if (r != null && (w == null || r.second < (plot.at(ps[w]) - o).getDistance())) r.first else w ?: NOTHING; pull = null; true } },
            onMove = { o, _ -> if (guest < NOTHING) { chosen = guest; if (plan.move(guest == RING_A, plot.back(o))) buzz() } else if (guest >= 0) pull = plot.back(o) },
            onUp = { o, tapped -> val g = guest; if (tapped) { when { g < NOTHING -> chosen = if (chosen == g) NOTHING else g; g >= 0 -> if (chosen >= 0 && chosen != g) { plan.tie(chosen, g); sounds.pop(); chosen = NOTHING } else chosen = if (chosen == g) NOTHING else g; chosen < NOTHING -> { if (plan.move(chosen == RING_A, plot.back(o))) buzz(); chosen = NOTHING }; else -> chosen = NOTHING } } else if (g >= 0) { who(o, 30 * d)?.let { if (it != g) { plan.tie(g, it); sounds.pop() } }; chosen = NOTHING } else if (g < NOTHING) chosen = NOTHING; pull = null; guest = NOTHING }).wakes(awake)
        Scene("A palace hall from above, hall ${at + 1} of 3, with ${ps.size} figures", Seen(act.name + if (mending) "!" else "", plot::at, plan, at), hands) { plot.ink.clear(); art.floor(this, light.f)
            val g = plan.glass; sides?.let { (gold, blue) -> clipRect(art.box.left, art.box.top, art.box.right, art.box.bottom) { drawPath(gold, Color(0x59F5D27A)); drawPath(blue, Color(0x598FE3F5)) } }
            for ((i, j) in plan.threads) if (!lit || !plan.right) { val m = mid(ps[i], ps[j]); side(plot, ps[i], ps[j], Hue.warm.copy(alpha = 0.9f), 2.dp); dot(plot, m, Color.White, 4.dp) }
            if (guest >= 0) pull?.let { side(plot, ps[guest], it, Hue.warm, 2.dp, dash = true) }
            if (lit && plan.hung) for ((i, j) in Hall.couples(ps, g)) { val m = mid(ps[i], ps[j]); side(plot, ps[i], m, Hue.good.copy(alpha = light.f), 2.5.dp); side(plot, m, ps[j], Hue.good.copy(alpha = light.f), 2.5.dp, dash = true) }
            if (plan.hung || open) { if (plan.hung) clipRect(art.box.left, art.box.top, art.box.right, art.box.bottom) { drawLine(Hue.silver.copy(alpha = if (lit) 0.28f else 0.14f), plot.at(g.on(-20.0)), plot.at(g.on(20.0)), 13 * d); drawLine(Hue.silver.copy(alpha = if (lit) 0.9f else 0.55f), plot.at(g.on(-20.0)), plot.at(g.on(20.0)), 1.6f * d) }; mirror(plot, plan.a, plan.b, P.O, alpha = 0f); side(plot, plan.a, plan.b, Hue.silver, 5.dp)
                if (open) for ((r, p) in listOf(RING_A to plan.a, RING_B to plan.b)) { val c = plot.at(p); if (chosen == r || !plan.hung) halo(c, 19 * d, Color.White, if (chosen == r) 1f else breath.value); drawCircle(Color(0xFF0B2F2A), 11 * d, c); drawCircle(Color.White, 11 * d, c, style = Stroke(3.5f * d)); plot.ink.dot(c, 13 * d) } }
            val tags = ArrayList<Tag>()
            for ((i, p) in ps.withIndex()) { val c = plot.at(p); val ghost = i in plan.ghosts; val gone = lit && plan.right && ghost; val w = waving >= 0 && wave.v > 0 && (wave.v < 1 || stage.still) && hall.couples[waving].let { it.first == i || it.second == i }; val lift = if (w) (abs(sin(wave.f * 12f)) * 6 * d).let { if (stage.still) 5 * d else it } else 0f
                if (w) halo(c, 22 * d, Color.White, 1f); if (chosen == i) { drawCircle(Color.White, 19 * d, c, style = Stroke(3 * d)) }; if (lit && plan.hung && !plan.right && i in alone) drawCircle(Hue.miss, 18 * d, c, style = Stroke(2.5f * d, pathEffect = DASH.on(d))); put(FIGURE, c - Offset(0f, lift), 34 * d, alpha = if (gone) 0.45f else 1f); plot.ink.dot(c, 15 * d)
                if (ghost) { drawCircle(Color.White, 20 * d, c, style = Stroke(2 * d, pathEffect = DASH.on(d))); tags += near("ghost", p, inward(p, 90.0), Color.White, 16f, "ghost$i") } }
            if (lit && plan.right) for (i in hall.ghosts) { val q = hall.glass.twin(ps[i]); ghostRing(plot.at(q), 14 * d, Hue.miss); plot.ink.dot(plot.at(q), 15 * d); tags += near("nobody", q, inward(q, -90.0), Hue.miss, 15f, "none$i") }
            art.lamps(this, at, if (lit) plans.map { it.right } else plans.map { it.ready }); names(plot, names, tags, Color(0xFF0F3A34)) }
        if (open) Box(Modifier.fillMaxSize()) { for ((i, p) in ps.withIndex()) QuietSpot("Figure at ${place(p)}", plot.at(p), 40.dp) { if (chosen >= 0 && chosen != i) { plan.tie(chosen, i); chosen = NOTHING } else chosen = if (chosen == i) NOTHING else i }; QuietSpot("First ring of the glass, at ${place(plan.a)}", plot.at(plan.a), 40.dp) { chosen = if (chosen == RING_A) NOTHING else RING_A }; QuietSpot("Second ring of the glass, at ${place(plan.b)}", plot.at(plan.b), 40.dp) { chosen = if (chosen == RING_B) NOTHING else RING_B } }
        if (act == Act.END && won == 3) Confetti(won) } }

/** Where a word goes beside someone: [first], unless it would run over the edge of the floor. */
private fun inward(p: P, first: Double) = if (p.x > 4.2) 180.0 else if (p.x < -4.2) 0.0 else if (p.y > 4.2) -90.0 else if (p.y < -4.2) 90.0 else first

/** Someone in a round robe and turban, straight from above: the same from every side, so that nothing but the place can give a twin away. */
internal val FIGURE = Thing(Bit("M-42 0A42 42 0 1 0 42 0A42 42 0 1 0 -42 0Z", 0xFFB23A48), Bit("M-34 0A34 34 0 1 0 34 0A34 34 0 1 0 -34 0Z", 0xFF8E2836, 3f), Bit("M-26 0A26 26 0 1 0 26 0A26 26 0 1 0 -26 0Z", 0xFFF8EFD8), Bit("M-17 0A17 17 0 1 0 17 0A17 17 0 1 0 -17 0Z", 0xFFE0C98F, 4f), Bit("M-7 0A7 7 0 1 0 7 0A7 7 0 1 0 -7 0Z", 0xFFF0B429))

/** The floor, its border and the three lamps, made once. */
private class HallArt(private val plot: Plot, s: Size, private val d: Float, private val tiles: Boolean) { val box = Rect(plot.at(P(-5.5, 5.5)), plot.at(P(5.5, -5.5))); private val one = Path().apply { for (x in -5..5) for (y in -5..5) if ((x + y) % 2 == 0) { val o = plot.at(P(x - 0.5, y + 0.5)); addRect(Rect(o, Size(plot.px(1.0), plot.px(1.0)))) } }
    private val glow = Brush.radialGradient(listOf(Color(0x80FFE3A0), Color(0x26FFE3A0), Color(0x00FFE3A0)), box.center, box.width * 0.75f); private val dusk = Brush.radialGradient(listOf(Color(0x00000000), Color(0x66000000)), box.center, box.width * 0.78f); private val rim = Stroke(3 * d); private val row = plot.at(P(0.0, -6.2))
    private val petals = Path().apply { for (k in 0..10) for (e in 0..3) { val v = k - 5.0; val p = plot.at(when (e) { 0 -> P(v, 5.75); 1 -> P(v, -5.75); 2 -> P(5.75, v); else -> P(-5.75, v) }); addOval(Rect(p - Offset(2.2f * d, 2.2f * d), Size(4.4f * d, 4.4f * d))) } }
    fun floor(s: DrawScope, light: Float) = with(s) { val e = 0.5f * plot.scale; drawRoundRect(Color(0xFF5B2130), box.topLeft - Offset(e * 0.95f, e * 0.95f), Size(box.width + 1.9f * e, box.height + 1.9f * e), CornerRadius(5 * d)); drawPath(petals, Color(0xFFF5D27A)); drawRect(Color(0xFF1F6A5E), box.topLeft, box.size); if (tiles) drawPath(one, Color(0xFF2A8172)); drawRect(dusk, box.topLeft, box.size, 1f - light); drawRect(glow, box.topLeft, box.size, 0.35f + 0.65f * light); drawRect(Color(0xFFF5D27A), box.topLeft, box.size, style = rim) }
    /** One lamp for each hall: a ring round the one on show, lit when it is ready or right. */
    fun lamps(s: DrawScope, at: Int, on: List<Boolean>) = with(s) { for (i in 0..2) { val c = row + Offset((i - 1) * 30 * d, 0f); if (on[i]) drawCircle(Color(0x66FFE3A0), 11 * d, c); drawCircle(if (on[i]) Color(0xFFFFD873) else Color(0xFF2F5A52), 6.5f * d, c); if (i == at) drawCircle(Color.White, 10 * d, c, style = Stroke(2 * d)) } } }

/** Ella trusts mirrors that hang level or upright. Can a hall be set that fools her? */
@Composable private fun SetForElla(stage: Stage, onEnd: () -> Unit) { val t = Hue.hall; val rng = stage.rng; val sounds = LocalSounds.current; val awake = rememberAwake(); val glass = remember { Glass(P(0, rng.nextInt(-1, 2)), P(1, if (rng.nextBoolean()) 1 else -1)) }; val guests = remember { mutableStateListOf<P>() }; var guess by remember { mutableStateOf<Glass?>(null) }; val all = guests + guests.map { glass.twin(it) }
    fun put(p0: P) { if (guess != null) return; val p = whole(p0); val q = glass.twin(p); val had = guests.firstOrNull { it.near(p, 0.1) || glass.twin(it).near(p, 0.1) }; if (had != null) { guests.remove(had); sounds.pop(); return }; if (guests.size >= 4 || abs(p.x) > 5 || abs(p.y) > 5 || abs(q.x) > 5 || abs(q.y) > 5 || p far q < 1.4 || all.any { it far p < 1.4 || it far q < 1.4 }) { sounds.thud(); return }; guests += p; sounds.note(330.0 + 60 * guests.size) }
    val flat = Hall.glasses(all).filter { !it.first.slant }.maxByOrNull { it.second }; val fooled = guess?.slant == false
    Place(t, if (guess == null) "Fool Ella: she tries 'level' and 'upright' mirrors first." else if (fooled) "Fooled! ${flat!!.second} couples match in her ${if (guess!!.level) "'level'" else "'upright'"} glass, so she stopped there." else "Level and upright failed her. She tried a 'slant', and found yours.", if (guess == null) "Tap a tile: its twin comes too." else "", pad = {
        if (guess == null) Go(t, "Let Ella look", guests.size >= 3) { guess = if ((flat?.second ?: 0) >= 2) flat!!.first else glass; sounds.pop() } else Line { Card(t, "Change it") { guess = null }; Go(t, "Done") { onEnd() } } }) { s ->
        val d = LocalDensity.current.density; val plot = remember(s) { Plot.fit(Span(P(-5.9, -6.7), P(5.9, 6.1)), s, 3 * d) }; val art = remember(s, d) { HallArt(plot, s, d, true) }
        Scene("An empty hall with a slanted glass", Seen("ELLA", plot::at, glass, guests.toList()), Modifier.finger(onDown = { true }, onUp = { o, tapped -> if (tapped) put(plot.back(o)) }).wakes(awake)) { plot.ink.clear(); art.floor(this, 0.6f); clipRect(art.box.left, art.box.top, art.box.right, art.box.bottom) { drawLine(Hue.silver, plot.at(glass.on(-20.0)), plot.at(glass.on(20.0)), 5 * d); guess?.let { g -> if (fooled) { drawLine(Hue.warm, plot.at(g.on(-20.0)), plot.at(g.on(20.0)), 5 * d); for ((i, j) in Hall.couples(all, g)) side(plot, all[i], all[j], Hue.warm, 2.5.dp) } } }
            for ((i, p) in all.withIndex()) put(FIGURE, plot.at(p), 34 * d, tint = if (i >= guests.size) Hue.twin else null) }
        if (guess != null) Ella(Modifier.align(Alignment.TopEnd).padding(8.dp).size(84.dp, 45.dp), if (fooled) EllaMood.CURIOUS else EllaMood.PROUD) } }
