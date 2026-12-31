package org.navgurukul.geometry.g10

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Throw it straight across. A ring-toss stall: a ring hangs on each matching side, and belongs on the corner it faces. Watch one, finish one, do one alone.

/** A ring on its way: from side [from] (named by the corner it faces) towards corner [to], [t] of the way there; [back] when it has bounced. */
private class Flight(val from: Int, val to: Int, val start: Offset) { var t by androidx.compose.runtime.mutableFloatStateOf(0f); val right get() = from == to }

/** Which corner a throw goes for: the one it was let go on, else the one its direction points at best. */
internal fun aimed(start: Offset, end: Offset, corners: List<Offset>, reach: Float): Int? { corners.indices.minBy { (corners[it] - end).getDistance() }.let { if (near(corners[it], end, reach)) return it }; if ((end - start).getDistance() < reach * 0.3f) return null; return corners.indices.minBy { abs(turnBetween(end - start, corners[it] - start)) } }

@Composable
internal fun AcrossWay(stage: Stage) { var round by remember { mutableIntStateOf(0) }; val apexes = remember { listOf(40, 52, 100, 36, 70, 110, 28, 80).shuffled(stage.rng) }
    if (round < 3) Toss(stage, apexes[round], round) { round++ } else { val q = remember { Make.one(Fam.FILL, stage.rng).let { var x = it as FillCorner; while (!x.top || x.story != null) x = Make.one(Fam.FILL, stage.rng) as FillCorner; x } }; AskView(stage, q) { stage.done(Keep.across(q)) } } }

/** [round] 0: Ella throws. 1: she throws one and you the other, and the first line of the sum stands there. 2: throw both arcs back, from corner to side. */
@Composable
private fun Toss(stage: Stage, apex: Int, round: Int, next: () -> Unit) { val ps = remember(round) { stage.sit(iso(apex.toDouble()), 0.5) }; val back = round == 2; var down by remember(round) { mutableStateOf(emptySet<Int>()) }; var fly by remember(round) { mutableStateOf<Flight?>(null) }; var held by remember(round) { mutableStateOf<Pair<Int, Offset>?>(null) }; var picked by remember(round) { mutableStateOf<Int?>(null) }; var note by remember(round) { mutableStateOf("") }; var typed by remember(round) { mutableStateOf("") }; var sum by remember(round) { mutableIntStateOf(0) }; var misses by remember(round) { mutableIntStateOf(0) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val base = (180 - apex) / 2; val all = down.size == 2; val goal = remember { arrayOf<List<Offset>>(emptyList(), emptyList()) }
    fun land(f: Flight) { fly = null; if (f.right) { down = down + f.from; note = ""; if (down.size == 2) misses = 0; buzz(); sounds.note(520.0 + 120 * down.size, 200, 0.22f) } else { sounds.thud(); misses++; val c = "ABC"[f.from]; val s = facing("ABC", f.from); note = if (misses > 2) (if (back) "Corner $c does not touch side $s. Throw it there." else "Side $s does not touch corner $c. Throw it there.") else if (back) "That side 'touches' this corner. Throw it 'straight across'." else if (f.to == 0) "The marked sides 'meet' at A. This side faces another corner." else "That corner 'touches' this side. Throw it 'straight across'." } }
    fun throwTo(from: Int, to: Int, start: Offset) { if (fly != null || from in down || all) return; picked = null; note = ""; awake.stir(); Flight(from, to, start).let { if (stage.still) land(it) else { fly = it; sounds.note(300.0, 120, 0.1f) } } }
    rememberFrames(!stage.still, awake) { dt -> fly?.let { it.t = min(1f, it.t + dt * 1.35f); if (it.t >= 1f) land(it) } }
    LaunchedEffect(round, down) { while (goal[0].isEmpty()) kotlinx.coroutines.delay(30); if (round == 0 && down.size < 2) { if (!stage.still) kotlinx.coroutines.delay(if (down.isEmpty()) 900 else 500); val i = 1 + down.size; throwTo(i, i, goal[0][i]) } else if (round == 1 && down.isEmpty()) throwTo(1, 1, goal[0][1]) }
    val rest = 180 - apex; val say = note.ifEmpty { when { back && all -> "Matching 'corners' send matching marks to their sides: AB = AC."; back -> "Now two corners match. Throw each mark 'straight across' to its side."; !all && round == 0 -> "Watch: each ring goes from its side 'straight across' the triangle."; !all -> "One is down. Throw the other ring 'straight across' to its corner."
        round == 0 && sum == 0 -> "Those two corners 'match'. The odd corner is $apex°: how big are they?"; round == 0 -> "The odd corner takes $apex° of 180°. The other two 'share' the rest."; sum == 0 -> "$rest° is left for the two that match. How big is 'each'?"; else -> "Yes: $base° and $base°. With the $apex° that makes 180°." } }
    Fair(say, ground = { Stall() }, pad = { if (all && !back && round == 0) { if (sum > 0) Line("180° − $apex° = $rest°"); if (sum > 1) Line("$rest° ÷ 2 = $base°"); if (sum < 2) Go(if (sum == 0) "Take away the odd one" else "Share the rest") { sum++; sounds.pop() } else Go("My turn", onClick = next) }
        else if (all && !back && sum == 0) { Line("180° − $apex° = $rest°"); Number(typed, { typed = it; note = "" }) { n -> if (n == base) { sum = 1; sounds.good() } else { sounds.thud(); typed = ""; misses++; note = if (misses > 2) "Cut $rest° into two equal parts. What is $rest ÷ 2?" else if (n == rest) "$rest° is for 'both' of them together. How big is each?" else "Two of $n° make ${2 * n}°. They must make $rest° together." } } }
        else if (all) { Line(if (back) "∠B = ∠C,  so  AB = AC" else "$rest° ÷ 2 = $base°"); Go(if (back) "Now all alone" else "Go on", onClick = next) } else Cue(if (round == 0) "Ella throws first" else if (picked != null) (if (back) "Now tap its side" else "Now tap its corner") else if (back) "Fling it, or tap corner, then side" else "Fling it, or tap side, then corner") }) {
        TossView(ps, apex, back, down, fly, held, picked, all, sum > 0, goal, awake, { held = it }, { picked = it }, ::throwTo) } }

@Composable
private fun BoxWithConstraintsScope.TossView(ps: List<P>, apex: Int, back: Boolean, down: Set<Int>, fly: Flight?, held: Pair<Int, Offset>?, picked: Int?, all: Boolean, told: Boolean, goal: Array<List<Offset>>, awake: org.navgurukul.geometry.kit.Awake, hold: (Pair<Int, Offset>?) -> Unit, pick: (Int?) -> Unit, throwTo: (Int, Int, Offset) -> Unit) { val d = LocalDensity.current.density; val names = rememberNames(); val room = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()); val pad = min(52 * d, room.minDimension * 0.17f)
    val rest = remember(ps, room) { Plot.fit(ps, room, pad) }; val o = remember(rest) { ps.map(rest::at) }; val mid = (o[0] + o[1] + o[2]) / 3f; val sides = remember(o) { (0..2).map { (o[(it + 1) % 3] + o[(it + 2) % 3]) / 2f } }; val inner = remember(o) { o.map { it + (mid - it).unit() * (24 * d) } }
    // Rings start on sides and belong on corners; thrown back, they start on corners and belong on sides.
    val from = if (back) inner else sides; val to = if (back) sides else inner; goal[0] = from; goal[1] = to; val live = !all && fly == null
    Canvas(Modifier.fillMaxSize().testTag("toss").wakes(awake).semantics { contentDescription = if (back) "Triangle ABC. Corners B and C match." else "Triangle ABC. Sides AB and AC match. Corner A is $apex degrees." + if (all) " Corners B and C match." else "" }.finger(
        onDown = { p -> if (!live) return@finger false; val i = (1..2).filter { it !in down }.minByOrNull { (from[it] - p).getDistance() }; if (i != null && near(from[i], p, 40 * d)) hold(i to p) else if (picked == null) hold(null); true },
        onMove = { p, _ -> held?.let { hold(it.first to p) } },
        onUp = { p, tapped -> val h = held; hold(null); if (tapped) { val i = (1..2).filter { it !in down }.minByOrNull { (from[it] - p).getDistance() }; val j = (0..2).minBy { (to[it] - p).getDistance() }; if (picked != null && near(to[j], p, 46 * d)) throwTo(picked, j, from[picked]) else if (i != null && near(from[i], p, 44 * d)) pick(i) } else if (h != null) aimed(from[h.first], p, to, 44 * d)?.let { throwTo(h.first, it, p) } })) { val u = density; val plot = Plot.fit(ps, size, pad); sign(o, u, EDGES[0]); for (i in 0..2) plot.block(ps[i], ps[(i + 1) % 3], 3 * u)
        for (i in 1..2) { val (x, y) = ends(ps, i); if (back || i in down) corner(plot, x, ps[i], y, Hue.same, 2, size = 38.dp) }; if (!back) corner(plot, ps[1], ps[0], ps[2], Hue.odd, 1, size = 30.dp)
        for (i in 1..2) { val (x, y) = ends(ps, i); if (!back || i in down) marks(plot, x, y) }
        for (i in 1..2) if (i !in down && fly?.from != i && held?.first != i) ring(from[i], u, if (picked == i) 1.25f else 1f, picked == i)
        held?.let { (i, p) -> drawLine(Hue.same.copy(alpha = 0.35f), from[i], p, 3 * u, StrokeCap.Round); ring(p, u, 1.2f, true) }
        fly?.let { f -> val goalAt = to[f.to]; val t = f.t; val p = if (f.right) mix(f.start, goalAt, ease(t)) else if (t < 0.55f) mix(f.start, goalAt, ease(t / 0.55f)) else mix(goalAt, from[f.from], ease((t - 0.55f) / 0.45f)); ring(p - Offset(0f, 26 * u * sin(3.1416f * if (f.right) t else (t * 1.8f % 1f))), u, 1f + 0.5f * sin(3.1416f * t), false) }
        val tags = arrayListOf<Tag>(name("A", ps[0]), name("B", ps[1], if (all || back) Hue.same else Hue.left), name("C", ps[2], if (all || back) Hue.same else Hue.right)); if (!back) tags += inCorner("$apex°", ps[1], ps[0], ps[2], color = Hue.ink, size = 18f, key = "a"); if (told) for (i in 1..2) { val (x, y) = ends(ps, i); tags += inCorner("${(180 - apex) / 2}°", x, ps[i], y, color = Hue.same, size = 18f, key = "n$i") }
        names(plot, names, tags, paper = Hue.cream) }
    if (live) { for (i in 1..2) if (i !in down) QuietSpot(if (back) "The mark on corner ${"ABC"[i]}" else "The ring on side ${facing("ABC", i)}", from[i], 44.dp) { pick(i) }; if (picked != null) for (j in 0..2) QuietSpot(if (back) "To side ${facing("ABC", j)}" else "To corner ${"ABC"[j]}", to[j], 44.dp) { throwTo(picked, j, from[picked]) } } }

private fun DrawScope.ring(at: Offset, u: Float, k: Float, lit: Boolean) { val r = 13 * u * k; if (lit) drawCircle(Color(0x55FFD54A), r + 7 * u, at); drawCircle(Color.Black.copy(alpha = 0.16f), r, at + Offset(2 * u, 4 * u * k), style = Stroke(6 * u)); drawCircle(Color(0xFF6A1FB5), r, at, style = Stroke(7 * u)); drawCircle(Hue.same, r, at, style = Stroke(4.6f * u)); drawArc(Color(0xFFE3C4FF), 200f, 80f, false, at - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(1.6f * u, cap = StrokeCap.Round)) }

/** Striped awning over cream felt, drawn once. */
@Composable private fun Stall() = Canvas(Modifier.fillMaxSize()) { val u = density; drawRect(Hue.STALL); var y = 0f; while (y < size.height) { drawLine(Color(0x14B0662E), Offset(0f, y), Offset(size.width, y), 1 * u); y += 7 * u }; val n = max(6, (size.width / (44 * u)).toInt()); val w = size.width / n
    val h = 12 * u; for (i in 0 until n) { val c = if (i % 2 == 0) Color(0xFFDE5B49) else Color(0xFFFFFAF0); drawRect(c, Offset(i * w, 0f), Size(w + 1, h * 0.55f)); drawArc(c, 0f, 180f, true, Offset(i * w, h * 0.55f - h / 2), Size(w, h)) } }
