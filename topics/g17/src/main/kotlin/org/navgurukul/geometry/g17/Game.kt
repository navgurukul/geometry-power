package org.navgurukul.geometry.g17

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Confetti
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.rememberNames
import kotlin.random.Random

// The Long Roof: a roof of triangles that share poles goes by bus. Place the last clamps so that no other roof can come back.

private enum class Play { SET, GONE, SHOW }
/** A strip turned so that it fills [size] well, but not always the same way. */
internal fun posed(s: Strip, rng: Random, wide: Double = 1.0): Strip { val c = centroid(s.pts); val all = (0 until 24).map { it * 15.0 + 4 }.map { d -> s.pts.map { spin(it, P.O, d) - spin(c, P.O, d) } }.sortedBy { ps -> val b = Span.of(ps); maxOf((b.hi.x - b.lo.x) / wide, b.hi.y - b.lo.y) }; return Strip(all.take(8).random(rng), s.tris) }
private fun board(stage: Stage, level: Int, not: Set<String>): Pair<String, Board> { val line = when { level >= 7 -> Boards.write(STRIPS.getValue(if (level == 7) 2 else 3).random(stage.rng), emptySet(), if (level == 7) 5 else 7); else -> BOARDS.getValue(level.coerceIn(1, 5)).filter { it !in not }.ifEmpty { BOARDS.getValue(level.coerceIn(1, 5)) }.random(stage.rng) }
    val b = Boards.read(line, level); return line to Board(posed(b.strip, stage.rng, 1.05), b.tight, b.spare, level) }

@Composable internal fun LongRoof(stage: Stage) { var level by remember { mutableIntStateOf((1 + stage.level() * 4.4).toInt().coerceIn(1, 5)) }; var won by remember { mutableIntStateOf(0) }; val used = remember { HashSet<String>() }; var n by remember { mutableIntStateOf(0) }; var best by remember { mutableStateOf("") }
    fun finish() = stage.done(Keepsake("A settled triangle hands its poles to its neighbours, so they need fewer clamps.", "3 clamps for 1 triangle, 5 for 2, 7 for 3", best))
    if (level == 6) { BareRing(stage, Hue.field, "The last roof has four bare poles, all tight. What is still missing?", if (won >= 2) "Keep this" else "Next roof") { best = "Four tight poles still lean. One corner or one cross pole holds them."; won++; if (won >= 3) finish() else { level = 7; n++ } }; return }
    androidx.compose.runtime.key(n) { RoofBoard(stage, remember { board(stage, level, used).also { used += it.first }.second }, won, { b -> best = "My last ${if (b.spare == 1) "clamp" else "${COUNT.getOrElse(b.spare) { "${b.spare}" }} clamps"} settled ${listed(b.strip.tris.indices.map { b.strip.names(it) })}. ${b.tight.size + b.spare} clamps in all." }, { won++; if (won >= 3) finish() else { level = (level + 1).coerceAtMost(8); n++ } }) { level = (level - 1).coerceAtLeast(1); n++ } } }

@Composable private fun RoofBoard(stage: Stage, b: Board, won: Int, onWon: (Board) -> Unit, onNext: () -> Unit, onEasier: () -> Unit) { val t = Hue.field; val s = b.strip; val sounds = LocalSounds.current; val k = s.tris.size
    var mine by remember { mutableStateOf(emptyList<Bit>()) }; var sel by remember { mutableIntStateOf(if (k == 1) 0 else -1) }; var play by remember { mutableStateOf(Play.SET) }; var out by remember { mutableStateOf<Answer?>(null) }; var sends by remember { mutableIntStateOf(0) }; var full by remember { mutableStateOf(false) }; val go = rememberEase(0.0, stage.still); val show = rememberEase(0.0, stage.still)
    val left = b.spare - mine.size; val tight = b.tight + mine; val a = out
    fun put(bit: Bit) { if (play != Play.SET || bit in b.tight) return; full = false; if (bit in mine) mine = mine - bit else if (left == 0) { full = true; return } else mine = mine + bit; sounds.pop() }
    fun send() { val r = Roof.judge(s, tight, stage.rng); out = r; play = Play.GONE; sends++
        if (sends == 1) { // Only a first send says what the learner thinks.
            val st = if (r.home) mine.last().tri.let { it to Roof.known(s, tight, r.order.takeWhile { x -> x != it }, it) } else Roof.stuck(s, tight, r.order)
            if (st != null && st.second.size >= 2) { val q = HowMany(s.shape[st.first], st.second, false, s.names(st.first), Kit(Life.SHOP, "a roof", "ft")); stage.answered(q, "one", guess = if (k == 1) 0.6 else 0.12, look = Look.of(s.at(st.first), others = k - 1), stage = 3) } }
        show.set(0.0); go.set(0.0); go.go(1.0, 1700) { play = Play.SHOW; show.go(r.order.size + 1.0, 500 * (r.order.size + 1)) { if (r.home) { sounds.good(); onWon(b) } else sounds.thud() } } }
    val shown = play == Play.SHOW && !show.busy; val stuck = if (a != null && !a.home) Roof.stuck(s, tight, a.order) else null
    fun why(): String { val (i, know) = stuck ?: return ""; val c = builds(s.shape[i], know); return if (c == Count.TWO) { val corner = know.first { !it.pole }; "${corner.say(s.names(i))} faces the shorter pole, so ${s.names(i)} can be built in two ways." } else if (know.none { it.pole }) "${s.names(i)} has no settled pole, so it can be any size." else "${s.names(i)} has only ${COUNT[know.size.coerceAtMost(6)]} settled ${if (know.size == 1) "part" else "parts"}, so it can still bend." }
    val say = when (play) { Play.SET -> if (full) "All your clamps are placed. Take one off to move it." else if (left == 0) "Will only one roof keep all the tight parts? Then send it." else if (sends > 0) (if (k > 1) "What does each triangle get free from its neighbour?" else "Which part would hold it?") else if (b.level == 1 && won == 0) "Place your clamp so that no other roof can come back by bus." else if (b.tight.isEmpty()) "Nothing is tight yet: settle ${if (k == 2) "both triangles" else "all ${COUNT[k]} triangles"} with ${b.spare} clamps." else (if (k == 1) "Settle this triangle with" else "Settle ${if (k == 2) "both" else "all ${COUNT[k]}"} triangles of this roof with") + " ${if (b.spare == 1) "one more clamp" else "${COUNT[b.spare]} more clamps"}."
        Play.GONE -> "They know the tight parts. Any roof that keeps them may come back."; Play.SHOW -> if (!shown) (if (a!!.order.isEmpty()) "Nothing is settled at the start." else "${s.names(a.order[show.v.toInt().coerceIn(0, a.order.size - 1)])} is settled. It hands on its poles.") else if (a!!.home) (if (k == 1) "Only one frame keeps these three. It fits the cloth!" else "Every triangle is settled, so the roof fits. ${free(s, tight, a.order)}") else "Another roof came back, and every tight part is right!" }
    val under = if (play == Play.SET && left > 0 && !full) (if (sel < 0) "Tap a triangle to open it." else if (left == 1) "1 clamp left: tap the part it should hold." else "$left clamps left: tap the parts they should hold.") else if (shown && !a!!.home) why() else ""
    Place(t, say, under, 172, pad = { when (play) { Play.SET -> { if (sel >= 0) Tray(b, sel, mine, ::put)
            Go(t, "Send it", left == 0) { send() } }
        Play.GONE -> Unit
        Play.SHOW -> if (shown) { if (a!!.home) Go(t, if (won >= 2) "Keep this" else "Next roof") { onNext() } else { Go(t, "Move a clamp") { play = Play.SET; full = false }; if (sends >= 3) Card("Try another roof") { onEasier() } } } } }) { size -> RoofScene(size, b, mine, sel, play, a, show, go, shown, stuck?.first, ::put) { sel = it; sounds.pop() }; if (shown && a!!.home && won >= 2) Confetti(1) } }
/** "BCD needed no clamp of yours": which triangles were settled by their neighbours. */
private fun free(s: Strip, tight: Set<Bit>, order: List<Int>): String { val i = order.withIndex().filter { (n, t) -> n > 0 && Part.entries.count { it.pole && s.own(Bit(t, it)) !in tight } > 0 }.map { it.value }.lastOrNull() ?: return ""; val from = Part.entries.filter { p -> p.pole && s.own(Bit(i, p)).let { b -> b !in tight && s.homes(b).any { h -> h != i && order.indexOf(h) < order.indexOf(i) } } }; return if (from.isEmpty()) "" else "${s.names(i)} got ${listed(from.map { s.say(s.own(Bit(i, it))) })} from ${if (from.size > 1) "its neighbours" else "its neighbour"}." }

@Composable private fun Tray(b: Board, sel: Int, mine: List<Bit>, onTap: (Bit) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { val s = b.strip; for (row in listOf(listOf(Part.AB, Part.BC, Part.CA), listOf(Part.A, Part.B, Part.C))) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (p in row) { val bit = s.own(Bit(sel, p)); val fixed = bit in b.tight; val on = bit in mine; val name = s.say(bit); PartChip(p, fixed || on, name, s.shape[sel].show(p), Modifier.weight(1f), !fixed, (if (fixed) "$name is tight already" else if (on) "Take the clamp off $name" else "Clamp $name") + ", ${s.shape[sel].show(p)}", on) { onTap(bit) } } } }

@Composable private fun BoxScope.RoofScene(size: Size, b: Board, mine: List<Bit>, sel: Int, play: Play, a: Answer?, show: Ease, go: Ease, shown: Boolean, wrong: Int?, onClamp: (Bit) -> Unit, onPick: (Int) -> Unit) { val s = b.strip; val names = rememberNames(); val all = b.tight + mine; val u = with(LocalDensity.current) { 1.dp.toPx() }
    val rival = remember(a) { a?.rival?.let { r -> s.lay(r, a.order.firstOrNull() ?: 0) } }; val seen = play == Play.SHOW && rival != null; val plot = remember(size, b, seen) { Plot.fit(Span.of(if (seen) s.pts + rival!! else s.pts), size, 34 * u) }; val cloths = remember(plot) { s.tris.indices.map { t -> Cloth(s.at(t).map(plot::at), 8 * u, if (t % 2 == 0) Color(0xFFE0708A) else Color(0xFF4FA3B5)) } }; val thin = if (s.tris.size > 2) 7.dp else 8.dp
    Mown()
    Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A roof of ${COUNT[s.tris.size]} ${if (s.tris.size == 1) "triangle" else "triangles"}: ${s.tris.indices.joinToString { s.names(it) }}. Tight: ${all.joinToString { "${s.say(it)} ${s.shape[it.tri].show(it.part)}" }}."; shows(Seen(play.name, plot::at, b, a)) }
        // A pole or corner of the open triangle can be tapped where it stands.
        .finger({ sel >= 0 && play == Play.SET }, { _, _ -> }, { o, tapped -> if (tapped) Part.entries.map { it to plot.at(s.spot(s.pts, sel, it, plot.steps(15 * u))) }.minBy { (it.second - o).getDistance() }.let { (p, at) -> if ((at - o).getDistance() < 30 * u) onClamp(s.own(Bit(sel, p))) } })) { plot.ink.clear(); val done = if (play == Play.SHOW && a != null) a.order.take(show.v.toInt()) else emptyList(); val lost = seen && show.v > a!!.order.size + 0.4
        s.tris.indices.forEach { t -> cloths[t].draw(this, if (play == Play.SHOW) (if (t in done) 1f else 0.3f) else 0.62f) }
        if (sel >= 0 && play == Play.SET) path(plot, s.at(sel), Color(0xFFFFFBE8), 15.dp, closed = true)
        roof(plot, s, s.pts, all, mine, thin, if (lost) 0.25f else 1f, done)
        if (lost) { for (t in s.tris.indices) if (!a!!.rival!![t].same(s.shape[t], 0.05)) area(plot, s.tris[t].map { rival!![it] }, Color(0x66C23B12)); roof(plot, s, rival!!, all, mine, thin, 1f, emptyList(), Color(0xFF8A2A0C)) }
        val ink = Hue.field.ink; val tags = ArrayList<Tag>(); val at = if (lost) rival!! else s.pts; val mid = centroid(at); for (i in at.indices) tags += name("${Strip.LETTERS[i]}", at[i], ink, 19f, "n$i")
        fun put(bit: Bit, text: String, c: Color) { val v = s.tris[bit.tri]; val x = at[v[(bit.part.i + 1) % 3]]; val y = at[v[(bit.part.i + 2) % 3]]; val z = at[v[bit.part.i]]; if (bit.part.pole) tags += onSide(text, x, y, if (s.homes(bit).size > 1) null else z, c, 17f, "s$bit")
            // Where triangles meet, sizes of corners would crowd each other and seem to belong next door. So of two, only the open triangle shows them, and a bigger roof leaves them to its cards.
            else if (s.tris.size == 1) tags += cornerTag(plot, v.map { at[it] }, bit.part.i, text, c, c, 14f, "c$bit") else if (s.tris.size == 2 && bit.tri == (if (lost) wrong else sel)) cornerIn(plot, v.map { at[it] }, bit.part.i, text, c, 14f, "c$bit")?.let { tags += it } }
        for (bit in all) put(bit, s.shape[bit.tri].show(bit.part), ink); if (lost && wrong != null) for (p in Part.entries) { val bit = s.own(Bit(wrong, p)); if (p.pole && bit !in all && kotlin.math.abs(a!!.rival!![wrong][p] - s.shape[wrong][p]) > 0.05) put(bit, a.rival[wrong].show(p), Hue.bad) }
        names(plot, names, tags, Color(0xFFF4F9E4))
        if (play == Play.GONE) { val k = go.v.toFloat(); bus(Offset(this.size.width * (-0.25f + 1.5f * k), this.size.height * 0.55f), 1.7f * u, 1f) } }
    if (play == Play.SET) for (t in s.tris.indices) if (t == sel) QuietSpot("Triangle ${s.names(t)}, open", plot.at(centroid(s.at(t)))) { onPick(t) } else Spot("Triangle ${s.names(t)}", plot.at(centroid(s.at(t))), 56.dp) { onPick(t) } }
/** Where part [p] of triangle [t] is to be touched: the middle of a pole, or just inside a corner. */
private fun Strip.spot(at: List<P>, t: Int, p: Part, inside: Double): P { val v = tris[t]; val a = at[v[(p.i + 1) % 3]]; val b = at[v[(p.i + 2) % 3]]; val c = at[v[p.i]]; return if (p.pole) (a + b) / 2.0 else c + ((a - c).unit + (b - c).unit).unit * inside }
/** Every pole once, every tight corner, and the knuckles on top. A clamp of the learner's own is ringed. */
private fun DrawScope.roof(plot: Plot, s: Strip, at: List<P>, tight: Set<Bit>, mine: List<Bit>, w: androidx.compose.ui.unit.Dp, alpha: Float, done: List<Int>, steel: Color = Hue.steel) { for (bit in s.bits) if (!bit.part.pole && bit in tight) { val v = s.tris[bit.tri]; hinge(plot, at[v[(bit.part.i + 1) % 3]], at[v[bit.part.i]], at[v[(bit.part.i + 2) % 3]], true, w, steel, alpha, 24.dp) }
    for (bit in s.bits) if (bit.part.pole) { val v = s.tris[bit.tri]; val known = bit in tight || s.homes(bit).any { it in done }; pole(plot, at[v[(bit.part.i + 1) % 3]], at[v[(bit.part.i + 2) % 3]], known, w, steel, alpha, bit in tight) }
    for (i in at.indices) knob(plot, at[i], false, w, steel, alpha)
    for (bit in mine) { val v = s.tris[bit.tri]; val c = if (bit.part.pole) (at[v[(bit.part.i + 1) % 3]] + at[v[(bit.part.i + 2) % 3]]) / 2.0 else at[v[bit.part.i]] + ((at[v[(bit.part.i + 1) % 3]] - at[v[bit.part.i]]).unit + (at[v[(bit.part.i + 2) % 3]] - at[v[bit.part.i]]).unit).unit * plot.steps(16.dp.toPx()); drawCircle(Color(0xFFA3123F).copy(alpha = alpha), 11.dp.toPx(), plot.at(c), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())) } }
/** Mown stripes, clover, and a chalk line round the pitch. */
@Composable private fun Mown() = Box(Modifier.fillMaxSize().drawWithCache { val u = 1.dp.toPx(); val r = Random(8); val dots = List(46) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) }
    onDrawBehind { val w = 44 * u; var x = -size.height; var k = 0; while (x < size.width) { if (k % 2 == 0) drawLine(Color(0x1FFFFFFF), Offset(x, size.height + w), Offset(x + size.height + 2 * w, -w), w); x += w * 1.42f; k++ }; dots.forEachIndexed { i, o -> if (i % 3 == 0) { for (j in 0..2) drawCircle(Color(0xB3FFFFFF), 1.7f * u, o + Offset(((j - 1) * 3) * u, if (j == 1) -3 * u else 0f)); drawCircle(Color(0xFFF4C430), 1.2f * u, o + Offset(0f, -u)) } else drawLine(Color(0x5550802C), o, o + Offset(2 * u, -7 * u), 1.6f * u, StrokeCap.Round) } } })
