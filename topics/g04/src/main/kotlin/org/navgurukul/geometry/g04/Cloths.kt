package org.navgurukul.geometry.g04

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.sin
import kotlin.random.Random

private object Snow { val night = Brush.verticalGradient(listOf(Color(0xFF0B1524), Color(0xFF1B3248), Color(0xFF3F6580))); val ice = Color(0xFF17324A); val iceLow = Color(0xFF0C2033); val bank = Color(0xFFDCEAF3); val bankLow = Color(0xFF9DB9CC); val cloth = listOf(Color(0xFFFFF1DC), Color(0xFFFFD0DA), Color(0xFFCDEFE0), Color(0xFFD3E4FF)); val lantern = Color(0xFFFFB648) }
/** Neighbours never wear the same colour and shape, not even the last and the first. */
internal fun lampFor(i: Int, n: Int) = Lamp.entries[if (n % 4 == 1 && i == n - 1) 1 else i % 4]

/** Cut Before You See. A dark pond, a plan that is not to size, and just enough lanterns. Every other cover must be cut before the lamps come on. */
@Composable
internal fun CutBeforeYouSee(stage: Stage) { var level by remember { mutableIntStateOf(Boards.level(stage.level())) }; var round by remember { mutableIntStateOf(0) }
    key(round) { val b = remember { Boards.make(level, stage.rng) }; if (level > Boards.TOP) ForElla(stage, b, { round++ }) { stage.done(keep(b.pond)) } else Cover(stage, b, round == 0, { won -> if (won) level = (level + 1).coerceAtMost(Boards.TOP + 1); round++ }) { stage.done(keep(b.pond)) } } }

private enum class Phase { HANG, CUT, TWO, LIFT, SHOW }
@Composable
private fun Cover(stage: Stage, b: Board, first: Boolean, again: (Boolean) -> Unit, stop: () -> Unit) { val m = b.pond; val n = b.n; val sounds = LocalSounds.current; val set = rememberGeo(); val turn = remember { stage.turnFor(b.plan, 0) }; val awake = rememberAwake(); val t = rememberFrames(!stage.still, awake)
    var hung by remember { mutableStateOf(listOf<Int>()) }; val cut = remember { mutableStateMapOf<Int, Int>() }; var on by remember { mutableStateOf<Int?>(null) }; var typed by remember { mutableStateOf("") }; var phase by remember { mutableStateOf(Phase.HANG) }; var start by remember { mutableStateOf<Found?>(null) }; var helped by remember { mutableStateOf(false) }; var claims by remember { mutableIntStateOf(0) }; val show = remember { Animatable(0f) }; val sway = remember { Animatable(0f) }; val known = b.told + hung; val rest = (0 until n).filter { it !in known }; val all = rest.all { it in cut }; val ok = b.settled(hung)
    val two = remember(hung, phase) { if (phase == Phase.TWO || phase == Phase.SHOW && !ok) b.other(hung) else null }
    LaunchedEffect(phase) { if (phase == Phase.SHOW) { if (stage.still) show.snapTo(1f) else show.animateTo(1f, tween(3200, easing = LinearEasing)); if (rest.all { cut[it] == m.sizes[it] }) sounds.good() else sounds.thud() } else if (phase == Phase.TWO) { if (stage.still) sway.snapTo(1f) else repeat(3) { sway.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)); delay(350); sway.animateTo(0f, tween(1100, easing = FastOutSlowInEasing)); delay(350) } } else sway.snapTo(0f) }
    /** The corner that takes most steps from what the lanterns show: the one worth telling the app about. */
    fun hardest(): Int = rest.maxBy { m.chain(known, it)?.size ?: 0 }
    fun cantTell() { claims++; if (claims == 1) { val c = if (ok) hardest() else rest.first { !m.settles(known, it) }; stage.answered(Small("can-it-be-known", if (ok) 0.6 else 0.75, if (ok) "${m.sizes[c]}" else OPEN), OPEN, guess = 0.4, stage = 3) }; if (ok) { helped = true; start = m.finds(known).minByOrNull { it.from.size }; on = start?.at; sounds.thud() } else { phase = Phase.TWO; on = null; cut.clear(); sounds.good() } }
    fun lampsOn() { phase = Phase.SHOW; on = null; val c = if (ok) hardest() else rest.first { !m.settles(known, it) }; val v = "${cut[c]}"; if (!ok) { if (claims == 0) stage.answered(Small("can-it-be-known", 0.75, OPEN), v, stage = 3) } else { val fam = when (b.level) { 1 -> "all-four" to 0.15; 2 -> "three-through" to 0.55; 3 -> "half-rope" to 0.65; 4 -> "reason-chain" to 0.7; else -> "reason-chain" to 0.8 }; stage.answered(Small(fam.first, fam.second, "${m.sizes[c]}", slips(m, known, c).mapValues { "${it.value}" }), v, hints = if (helped) 1 else 0, look = lookOf(b.plan, turn, listOf(c)), stage = if (b.level >= 4) 4 else if (b.level >= 2) 3 else 2) } }
    fun tap(i: Int) { awake.stir(); when (phase) { Phase.HANG -> if (i in b.hooks && i !in hung) { hung = hung + i; sounds.note(520.0 + 60 * hung.size, 260, 0.2f); if (hung.size == b.lanterns) phase = Phase.CUT }; Phase.LIFT -> if (i in hung) { hung = hung - i; phase = Phase.HANG; sounds.pop() }; Phase.CUT -> if (i in rest) { on = i; typed = ""; sounds.note(330.0, 110, 0.15f) }; else -> Unit } }
    val won = phase == Phase.SHOW && rest.all { cut[it] == m.sizes[it] }; val bad = if (phase == Phase.SHOW) rest.firstOrNull { cut[it] != m.sizes[it] && m.settles(known, it) } ?: rest.firstOrNull { cut[it] != m.sizes[it] } else null; val over = show.value >= 1f; val left = b.lanterns - hung.size
    val say = when (phase) { Phase.HANG -> if (hung.isEmpty() && first) Told("Frost is coming, so every dark corner needs a cover that fits.", "Hang a lantern on a hook to read its corner.") else Told(if (left == 1) "One lantern left. Which hook tells you most?" else "$left lanterns to hang. Which hooks tell you most?")
        Phase.CUT -> if (start != null) start!!.let { f -> because(m, f, "rope").let { Told("It can be told, starting with the marked corner.", it.say) } } else if (all) Told("Every cover is cut. Check them, then light the lamps.") else if (on != null) Told("How wide must this cover be?") else Told(if (cut.isEmpty()) "Now cut a cover for each other corner. Tap one." else "Tap the next corner.")
        Phase.TWO -> Told("Right: both of these ponds show the same lanterns.", "One lantern must hang somewhere else."); Phase.LIFT -> Told("Tap a lantern to take it down."); Phase.SHOW -> if (!over) Told("The lamps come on.") else if (won && ok) Told("Every cover lies flat. The frost stays out.") else if (won) Told("They fit, by luck. Another pond would show these same lanterns.") else if (!ok) Told(meant(cut[bad!!]!!, m.sizes[bad]), "And your lanterns fit other ponds too.") else because(m, m.shortest(known, bad!!)!!.last(), "rope").let { Told(meant(cut[bad]!!, m.sizes[bad]), it.say, it.sum) } }
    Shore(say.say, Snow.night, Modifier.wakes(awake), more = say.more, lines = 3, foot = 166.dp, pad = { when (phase) {
        Phase.HANG -> Bar { repeat(left) { LanternIcon() } }; Phase.TWO -> Go("Move a lantern") { phase = Phase.LIFT }; Phase.LIFT -> Unit
        Phase.CUT -> { Bar { if (on != null) Slip(typed); if (!all && start == null) Card("It can't be told", size = 15f, onClick = ::cantTell); if (on != null) Go("Cut", (typed.toIntOrNull() ?: 0) in 1..359, wide = 88.dp) { cut[on!!] = typed.toInt(); if (start?.at == on) start = null; sounds.pop(); typed = ""; on = null } else if (all) Go("Lamps on", onClick = ::lampsOn) }; if (on != null) Digits(typed) { typed = it.trimStart('0') } }
        Phase.SHOW -> if (over) { say.sum?.let { Sum(it) }; Bar { Card("That's enough", onClick = stop); Go(if (won && ok) "Next pond" else "Another pond") { again(won && ok) } } } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 158f, d); val c = Offset(W / 2, H / 2)
        fun lines(): Lines { val s = show.value; val k = ramp(s, 0.05f, 0.45f); val o = two; return if (phase == Phase.TWO && o != null) Lines.of(c, 134 * u, u, m, turn, to = o.first, k = sway.value) else Lines.of(c, 134 * u, u, b.plan, turn, to = m, k = k) }
        val ice = remember(c, u) { Brush.verticalGradient(listOf(Snow.ice, Snow.iceLow), c.y - 134 * u, c.y + 134 * u) }; val miss = if (phase == Phase.SHOW) rest.filter { cut[it] != m.sizes[it] } else emptyList()
        Canvas(Modifier.fillMaxSize().testTag("pond").semantics { shows(b); contentDescription = "A dark pond with ${m.pairs.size} ropes right across and ${n - 2 * m.pairs.size} that stop at the post. " + (0 until n).joinToString { i -> "Corner ${i + 1}: " + if (i in known) "lantern, ${deg(m.sizes[i])}" else cut[i]?.let { "cover ${deg(it)}" } ?: if (i in b.hooks) "hook" else "dark" } }.finger({ close(it, c, 150 * u) }, onUp = { p, tap -> if (tap) lines().at(p)?.let(::tap) })) { val now = t.value; val l = lines(); val s = show.value
            bank(c, u, turn); drawCircle(ice, 134 * u, c); frost(c, u, now)
            val lay = ramp(s, 0.45f, 0.7f); val lit = ramp(s, 0.62f, 1f)
            // Covers that do not fit go down last, so that no neighbour hides where they gape or ruffle up.
            for (pass in 0..1) for (i in 0 until n) { if ((i in miss) != (pass == 1)) continue; val v = if (i in known) m.sizes[i] else cut[i]; val color = Snow.cloth[lampFor(i, n).ordinal]; if (phase == Phase.SHOW && v != null) { if (lay > 0) cloth(c, 104 * u, u, l.dir(i), l.open(i), v.toDouble(), color.copy(alpha = 0.9f), lay) } else if (cut[i] != null) wedge(c, 104 * u, l.dir(i), l.open(i), color.copy(alpha = 0.5f)); if (i in hung) wedge(c, 112 * u, l.dir(i), l.open(i), Snow.lantern.copy(alpha = 0.20f + 0.03f * sin(now * 3 + i))) }
            if (lay >= 1f) for (i in miss) wrong(c + ray(l.mid(i)) * (146 * u), u, Color(0xFFC2326B))
            start?.let { grounds(l, m, it.from.toSet() + it.at, 121f, Hue.gold) }
            on?.let { wedge(c, 112 * u, l.dir(it), l.open(it), Color(0x55FF9DBB)); arcLine(c, 112 * u, l.dir(it), l.open(it), Color(0xFFFF9DBB), 3 * u) }
            if (s > 0.62f) for (k in 0 until 36) { val a = turn + 5 + 10 * k; val r0 = 5 + 10 * k; val i = m.rays.indexOfLast { it <= r0 }; lamp(lampFor(i, n), c + ray(a) * (119 * u), u, (lit * 1.6f - k / 60f).coerceIn(0f, 1f), 1f, sin(now * 3 + k)) }
            lines(l, Skin.ROPE); if (s >= 1f && ok && bad != null) grounds(l, m, m.shortest(known, bad)!!.last().let { it.from.toSet() + it.at }, 108f, Hue.gold); for (i in b.told) squareMark(c, l.dir(i), l.dir(i) + l.open(i), 26 * u, Hue.gold, 3 * u)
            for (i in 0 until n) { val at = l.seat(set.box(if (i in b.told) "90°" else deg((if (i in hung) null else cut[i]) ?: m.sizes[i]), 19f, d), i); when { i in hung -> { if (phase != Phase.SHOW) hanger(at, u); tag(set, deg(m.sizes[i]), at, 19f, Hue.ink, Snow.lantern) }; i in b.told -> tag(set, "90°", at, 19f, Hue.ink, Hue.gold); cut[i] != null -> tag(set, deg(if (phase == Phase.SHOW && s > 0.7f) m.sizes[i] else cut[i]!!), at, 19f, Hue.ink, Color(0xEEFFFFFF)); phase == Phase.HANG && i in b.hooks -> lantern(at, u, false); phase == Phase.TWO && two?.second == i -> tag(set, "?", at, 21f, Hue.cream, Color(0xAAC2326B)) } } }
        if (phase != Phase.SHOW && phase != Phase.TWO) NotToSize(true)
        if (phase != Phase.SHOW && phase != Phase.TWO) Here { val l = lines(); for (i in 0 until n) { val what = when (phase) { Phase.HANG -> "Hook on corner".takeIf { i in b.hooks && i !in hung }; Phase.LIFT -> "Lantern on corner".takeIf { i in hung }; else -> "Dark corner".takeIf { i in rest } } ?: continue; QuietSpot("$what ${i + 1}" + (cut[i]?.let { ", cover ${deg(it)}" } ?: "") + if (i == on) ", chosen" else "", l.seat(set.box("90°", 19f, d), i), if (n > 6) 42.dp else 48.dp) { tap(i) } } } } }
@Composable private fun LanternIcon() = Canvas(Modifier.size(44.dp).semantics { contentDescription = "A lantern to hang" }) { lantern(Offset(size.width / 2, size.height / 2), density, true) }

private fun DrawScope.lantern(at: Offset, u: Float, lit: Boolean) { val col = if (lit) Snow.lantern else Color(0xFFBFD3E0); if (lit) { drawCircle(col.copy(alpha = 0.18f), 24 * u, at); drawCircle(col.copy(alpha = 0.26f), 16 * u, at) }
    drawArc(col, 180f, 180f, false, at + Offset(-6 * u, -17 * u), Size(12 * u, 12 * u), style = Stroke(1.8f * u)); if (lit) { drawCircle(col, 9 * u, at); drawCircle(Color(0xFFFFF3CF), 4.6f * u, at); drawLine(Hue.wood, at + Offset(-6 * u, -8 * u), at + Offset(6 * u, -8 * u), 3 * u, StrokeCap.Round); drawLine(Hue.wood, at + Offset(-6 * u, 8 * u), at + Offset(6 * u, 8 * u), 3 * u, StrokeCap.Round) } else { drawCircle(Color(0x66081420), 11 * u, at); drawCircle(col, 11 * u, at, style = Stroke(1.8f * u)); drawLine(col, at - Offset(4.5f * u, 0f), at + Offset(4.5f * u, 0f), 2 * u, StrokeCap.Round); drawLine(col, at - Offset(0f, 4.5f * u), at + Offset(0f, 4.5f * u), 2 * u, StrokeCap.Round) } }
/** The top of a lantern whose glass is its number: a handle, and light all round. */
private fun DrawScope.hanger(at: Offset, u: Float) { val top = at - Offset(0f, 13.sp.toPx()); drawCircle(Snow.lantern.copy(alpha = 0.16f), 30 * u, at); drawCircle(Snow.lantern.copy(alpha = 0.22f), 21 * u, at); drawArc(Snow.lantern, 180f, 180f, false, top + Offset(-6 * u, -6 * u), Size(12 * u, 12 * u), style = Stroke(2 * u)); drawLine(Hue.woodLight, top + Offset(-7 * u, 0f), top + Offset(7 * u, 0f), 3.4f * u, StrokeCap.Round) }
private val DRIFT = Random(3).let { g -> List(26) { Triple(g.nextDouble() * 360, 139f + 9 * g.nextFloat(), 8f + 8 * g.nextFloat()) } }
private fun DrawScope.bank(c: Offset, u: Float, turn: Double) { for ((a, r, s) in DRIFT) drawCircle(Snow.bankLow, s * u, c + ray(a + turn) * (r * u) + Offset(0f, 3 * u)); drawCircle(Snow.bankLow, 147 * u, c + Offset(0f, 3 * u)); for ((a, r, s) in DRIFT) drawCircle(Snow.bank, s * u, c + ray(a + turn) * (r * u)); drawCircle(Snow.bank, 146 * u, c); drawCircle(Color(0xFF8FB0C6), 136.5f * u, c) }
private val STARS = Random(8).let { g -> List(30) { Triple(g.nextDouble() * 360, 14f + 112 * kotlin.math.sqrt(g.nextFloat()), g.nextFloat()) } }
private fun DrawScope.frost(c: Offset, u: Float, t: Float) { for ((a, r, p) in STARS) { val at = c + ray(a) * (r * u); val s = (1.6f + 1.4f * p) * u; val col = Color.White.copy(alpha = 0.10f + 0.10f * (1 + sin(t * 1.3f + 7 * p)) / 2); for (k in 0..2) drawLine(col, at - ray(60.0 * k) * s * 1.7, at + ray(60.0 * k) * s * 1.7, 1.1f * u) } }

/** Now the learner makes the pond: hide as many numbers as possible, and Ella must still find every one of them. */
@Composable
private fun ForElla(stage: Stage, b: Board, again: () -> Unit, stop: () -> Unit) { val m = b.pond; val n = b.n; val sounds = LocalSounds.current; val set = rememberGeo(); val turn = remember { stage.turnFor(b.pond, 0) }; var kept by remember { mutableStateOf((0 until n).toSet()) }; var given by remember { mutableStateOf(false) }; var heard by remember { mutableStateOf(false) }; var found by remember { mutableIntStateOf(0) }; val least = m.pairs.size + (n - 2 * m.pairs.size) - 1; val way = remember(given) { if (given) m.solve(kept) else emptyList() }; val ok = kept.size + way.size == n; val end = given && found >= way.size
    LaunchedEffect(given) { if (given) { // Told once, and only when something was at stake: with one number hidden, anybody would find it.
        if (!heard && (!ok || kept.size == least)) { heard = true; stage.answered(Small("can-it-be-known", 0.75, "enough"), if (ok) "enough" else OPEN, stage = 3) }; for (i in 1..way.size) { if (!stage.still) delay(700); found = i; sounds.pop() }; if (ok) sounds.good() else sounds.thud() } }
    val say = when { !given && kept.size == n -> Told("Hide as many numbers as you can, so that Ella can still find them all.", "Tap a corner to hide its number."); !given -> Told("Can Ella still find every corner from these ${kept.size}?"); !end -> way.getOrNull(found)?.let { because(m, it, "rope") } ?: Told("Ella looks for a way."); !ok -> Told("Ella is stuck. More than one pond shows these numbers."); kept.size == least -> Told("She found them all. Here nobody can do it with fewer."); else -> Told("She found them all. You could have hidden more.") }
    Shore(say.say, Snow.night, more = say.more, lines = 3, foot = 112.dp, pad = { if (!given) Go("Give it to Ella", kept.size < n) { given = true } else if (end) { Bar { Card("That's enough", onClick = stop); if (ok && kept.size == least) Go("Another pond", onClick = again) else Go("Change it") { given = false; found = 0 } } } }) { w, h ->
        val dens = LocalDensity.current; val d = dens.density; val W = with(dens) { w.toPx() }; val H = with(dens) { h.toPx() }; val u = fitU(W, H, 158f, d); val c = Offset(W / 2, H / 2); val l = Lines.of(c, 134 * u, u, m, turn); val ice = remember(c, u) { Brush.verticalGradient(listOf(Snow.ice, Snow.iceLow), c.y - 134 * u, c.y + 134 * u) }; fun tap(i: Int) { if (!given) { kept = if (i in kept) kept - i else kept + i; sounds.note(if (i in kept) 420.0 else 300.0, 130, 0.18f) } }; val done = way.take(found).map { it.at }.toSet()
        Canvas(Modifier.fillMaxSize().testTag("pond").semantics { shows(b); contentDescription = "Your pond. Numbers shown: " + kept.joinToString { deg(m.sizes[it]) } }.finger({ close(it, c, 150 * u) }, onUp = { p, tap -> if (tap) l.at(p)?.let(::tap) })) { bank(c, u, turn); drawCircle(ice, 134 * u, c); frost(c, u, 0f)
            for (i in 0 until n) { if (i in kept) wedge(c, 112 * u, l.dir(i), l.open(i), Snow.lantern.copy(alpha = 0.2f)); if (i in done) wedge(c, 104 * u, l.dir(i), l.open(i), Snow.cloth[lampFor(i, n).ordinal].copy(alpha = 0.55f)) }; lines(l, Skin.ROPE); if (given) way.getOrNull(found)?.let { grounds(l, m, it.from.toSet() + it.at, 121f, Hue.gold) }
            for (i in 0 until n) if (i in kept) number(l, i, set, deg(m.sizes[i]), 19f, Hue.ink, Snow.lantern) else number(l, i, set, if (i in done) deg(m.sizes[i]) else "?", 19f, if (i in done) Hue.ink else Hue.cream, if (i in done) Color(0xEEFFFFFF) else Color(0x8812152F)) }
        if (!given) Here { for (i in 0 until n) QuietSpot("Corner ${i + 1}, " + if (i in kept) deg(m.sizes[i]) else "hidden", l.seat(set.box("90°", 19f, d), i), if (n > 6) 42.dp else 48.dp) { tap(i) } } } }
