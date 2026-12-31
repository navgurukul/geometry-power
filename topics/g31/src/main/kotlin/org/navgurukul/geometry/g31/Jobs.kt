package org.navgurukul.geometry.g31

import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.name
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.round

// Way in 6. Three villages on open ground, and a flag for each job. "Fair" turns out to mean different places.

/** Two villages 8 km apart and a third 2 km off the middle, turned for this learner's eye. */
internal class Villages(stage: Stage) { val base = listOf(P(-4, 0), P(4, 0), P(0, 2)); val v = posed(stage, base); val ps = base.map(v.f); val siren = v.f(P(0, -3)); val middle = v.f(P(0, 0)); val span = spanOf(ps + siren, 1.5); val ways = listOf("Village A", "Village D", "Village M") }
private val RED = Airs.map.go; private val PEN = Airs.map.ink

@Composable internal fun BoxWithConstraintsScope.Country(v: Villages, step: Any?, flag: P?, held: Boolean = false, live: Boolean = true, onPut: (P) -> Unit = {}, onHeld: (Boolean) -> Unit = {}, goals: List<Pair<String, P>> = emptyList(), ways: Boolean = true, tags: () -> List<Tag> = { emptyList() }, under: DrawScope.(Plot) -> Unit = {}, over: DrawScope.(Plot) -> Unit = {}) { val pull = remember { Pull() }; val s = v.span
    Plane(s, "map", "A map with three villages, A, D and M", step, pad = 16, awake = rememberAwake(), onDown = { p -> if (flag != null && pull.take(p, flag, 1.3)) onHeld(true); live }, onMove = { p, _ -> if (pull.on) onPut(s.keep(p + pull.off)) }, onUp = { p, tapped -> onHeld(false); if (tapped && !pull.on) onPut(p); pull.on = false },
        spots = { plot -> if (live) for ((n, p) in goals) QuietSpot(n, plot.at(p)) { onPut(p) } }, tags = { v.ps.mapIndexed { i, p -> name(Turf.LETTERS[i], p, PEN, 20f) } + tags() }) { plot -> under(plot)
        if (flag != null && ways) v.ps.forEachIndexed { i, p -> side(plot, p, flag, DEEP[i], 3.dp, dash = true) }; v.ps.forEachIndexed { i, p -> village(plot.at(p), i); plot.ink.dot(plot.at(p), 19.dp.toPx()) }; over(plot); if (flag != null) { pinned(plot, flag, held = if (held) 1f else 0.25f) } } }
@Composable private fun Walks(v: Villages, p: P?, mark: List<Int> = emptyList(), fine: Int = 1) = Reach { v.ps.forEachIndexed { i, q -> Note(if (p == null) "– km" else "${num(p far q, fine)} km", i, on = i in mark, says = "${v.ways[i]} ${if (p == null) "not yet" else num(p far q) + " kilometres"}") } }

@Composable internal fun FairHow(stage: Stage) = if (stage.depth >= 4) NobodyBeats(stage) else TwoJobs(stage)

/** What is wrong with a place for a siren or a school, and a way to move that always makes it better. Several villages may be the last at once. */
internal fun unfair(job: Job, far: List<Double>): String { val (low, high) = ends(far); fun n(i: Int) = Turf.LETTERS[i]
    return if (job == Job.SIREN) (if (high.size == 1) "Village ${n(high[0])} hears it last. Move 'towards' it." else "Village ${n(low[0])} hears it first. Move 'away' from it.")
        else { val km = num(far.max()); when (high.size) { 1 -> "Village ${n(high[0])} walks $km km. Move 'towards' it."; 2 -> "Villages ${n(high[0])} and ${n(high[1])} walk $km km. Move 'between' them."; else -> "All three walk $km km. Move 'between' them." } } }

/** Depth 2: a siren, then a school. Depth 3: a school, then a shop. Each job is found by moving the flag, and compared with the last one. */
@Composable private fun TwoJobs(stage: Stage) { val v = remember { Villages(stage) }; val deep = stage.depth >= 3; val jobs = remember { if (deep) listOf(Job.LONGEST, Job.TOTAL) else listOf(Job.SIREN, Job.LONGEST) }; var n by remember { mutableIntStateOf(0) }; var step by remember { mutableIntStateOf(0) } // 0 move the flag, 1 what it was, 2 the bet about the next job
    var flag by remember { mutableStateOf<P?>(null) }; var held by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; val old = remember { mutableStateOf<Pair<P, Job>?>(null) }; var bet by remember { mutableStateOf("") }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val job = jobs[n]; val wave = rememberRun(if (step == 1 && job == Job.SIREN) 1 else null, stage.still, 1600)
    val goal = when (job) { Job.SIREN -> v.siren; Job.LONGEST -> v.middle; else -> v.ps[2] }; val catch = if (job == Job.SIREN) 0.45 else 0.3
    fun cost(p: P) = when (job) { Job.TOTAL -> Make.total(p, v.ps); else -> Make.longest(p, v.ps) }
        fun put(p: P) { val near = (p far goal) < catch; if (near && flag?.near(goal, 1e-9) != true) buzz(); flag = if (near) goal else p; note = "" }
    fun check() { val p = flag ?: return; val far = v.ps.map { it far p }; if (p.near(goal, 1e-9)) { sound.good(); step = 1; note = "" } else { sound.thud(); note = if (job == Job.TOTAL) "All walks together: ${num(cost(p), 2)} km. It can be 'less'." else unfair(job, far) } }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, "which-job", stage.world, if (deep) 0.6 else 0.4) }) { stage.done(if (deep) Keepsake("The best place depends on what you count: the longest walk, or all walks together.", "4 km longest, 8.94 km in all", "Your school stood halfway along the long side, and your shop in the third village.") else Keepsake("First say fair to what. The place fair to all corners can still be far for everyone.", "5, 5, 5 or 4, 4, 2", "Your siren stood 5 km from each village. Your school was never more than 4 km away.")) }; return }
    val ask = when (job) { Job.SIREN -> "Tap where a siren would reach all three villages at the 'same moment'."; Job.LONGEST -> "Tap where a school would make the 'longest' of three walks shortest."; else -> "Tap where a shop would make all three walks 'together' shortest." }
    Place(Airs.map, when (step) { 0 -> note.ifEmpty { ask }; 1 -> when (job) { Job.SIREN -> "5 km from 'each'. No other place is fair to all three."; Job.LONGEST -> if (deep) "4 km at most, from 'halfway' along the long side." else "4 km at most. The siren's place would make everybody walk 5."; else -> "In the third village itself: ${num(cost(goal), 2)} km for all. The school's place needs 10." }
        else -> if (deep) "Now a shop, with short walks 'together'. Is the same place best?" else "Now a school: nobody should walk far. Is the same place best?" },
        when (step) { 0 -> if (note.isNotEmpty()) "" else if (job == Job.SIREN) "Sound goes every way at one speed." else "Open ground, straight walks."; 1 -> when (job) { Job.SIREN -> "It is fair, and it lies 'outside' the three."; Job.LONGEST -> if (deep) "Not equal, yet nobody has a longer walk." else "So fair is not the same as short."; else -> if (bet == "yes") "So one place is not best for every job." else "The place fair to all corners would need 15." }; else -> "" },
        high = 170, pad = { if (step < 2) Walks(v, flag, if (job == Job.LONGEST && flag != null) ends(v.ps.map { it far flag!! }).second else emptyList(), if (job == Job.TOTAL) 2 else 1)
            when (step) { 0 -> { Reach { Nudge("Flag") { d -> put(v.span.keep((flag ?: v.middle) + d * 0.5)) }; if (job != Job.SIREN) Note(if (flag == null) (if (job == Job.LONGEST) "longest –" else "in all –") else if (job == Job.LONGEST) "longest ${num(cost(flag!!))}" else "in all ${num(cost(flag!!), 2)}", on = true) }; Go("Put it here", flag != null) { check() } }; 1 -> Go(if (n == 0) "Another job" else "Now you") { if (n == 0) { old.value = goal to job; step = 2 } else step = 3 }; else -> Reach { Pick("Yes, the same place") { bet = "yes"; n = 1; step = 0; note = "" }; Pick("No, a better one") { bet = "no"; n = 1; step = 0; note = "" } } } }, back = { country() }) {
        Country(v, step * 10 + n, flag, held, step == 0, ::put, { held = it }, listOf("The middle of the long side" to v.middle, "Beyond the long side" to v.siren, "Beside village M" to v.ps[2]).filter { step == 0 }, ways = step < 2, tags = { buildList { old.value?.let { (p, j) -> if (n == 1 && !(flag?.near(p, 0.4) ?: false)) add(near(if (j == Job.SIREN) "siren" else "school", p, 0.0, PEN, 16f)) }; if (step == 1) for ((i, p) in v.ps.withIndex()) if (!p.near(goal, 0.2)) add(onSide(num(p far goal, if (job == Job.TOTAL) 2 else 1), p, goal, color = DEEP[i], key = "w$i")) } },
            under = { plot -> if (step == 1 && job == Job.SIREN) { for (k in 0..2) { val r = 5.0 * (wave.value - k * 0.14); if (r > 0) drawCircle(RED.copy(alpha = 0.55f - k * 0.16f), plot.px(r), plot.at(goal), style = Stroke((4 - k).dp.toPx())) } }; if (step == 1 && job == Job.LONGEST) ring(plot, Circle(goal, 4.0), RED.copy(alpha = 0.7f), 2.5.dp, dash = true) },
            over = { plot -> old.value?.let { (p, _) -> if (n == 1) { val c = plot.at(p); flag(c, Color(0xFF6B3FA0)); plot.ink.dot(c, 5.dp.toPx()); plot.ink.dot(c + Offset(10.dp.toPx(), -24.dp.toPx()), 13.dp.toPx()) } } }) } }

/** The place both villages can still reach when nobody walks more than [r]. */
internal fun lens(a: P, d: P, r: Double): List<P> { val g = a far d; if (2 * r <= g + 1e-9) return emptyList(); val half = acos(g / 2 / r) * 180 / Math.PI; val u = (d - a).dir; return (0..24).map { a + P.polar(r, u - half + 2 * half * it / 24) } + (0..24).map { d + P.polar(r, u + 180 - half + 2 * half * it / 24) } }

/** Depth 4: why no school can do better than 4 km. */
@Composable private fun NobodyBeats(stage: Stage) { val v = remember { Villages(stage) }; val a = v.ps[0]; val d = v.ps[1]; var step by remember { mutableIntStateOf(0) }; var r by remember { mutableDoubleStateOf(6.0) }; var said by remember { mutableStateOf("") }; var picked by remember { mutableStateOf(listOf<String>()) }; val sound = LocalSounds.current; val buzz = rememberBuzz(); val left = lens(a, d, r); val pull = rememberRun(if (step == 2) 1 else null, stage.still, 900)
    fun set(x: Double) { val k = (round(x * 4) / 4).coerceIn(3.0, 6.0); if (k != r) { buzz(); r = k } }; val p = remember { along(v.middle, v.siren, 0.5) + (d - a).unit * 0.6 }
    if (step == 3) { Question(stage, remember { Make.of(stage.rng, "which-job", stage.world, 0.6) }) { stage.done(Keepsake("The way from A to D through any place is at least AD. So one of the two walks is at least half of AD.", "PA + PD ≥ AD = 8", "When nobody walked more than 4 km, only one place was left: halfway.")) }; return }
    Place(Airs.map, when (step) { 0 -> if (r > 4) "In the shaded part, A 'and' D walk ${num(r, 2)} km or less. Pull that 'down'." else if (r == 4.0) "At 4 km only 'one' place is left, halfway. Can it go lower still?" else "Below 4 km there is 'nothing' left. So 4 is the least."
        1 -> said.ifEmpty { "Why not less than 4? Tap 'two' facts that prove it for 'every' place P." }; else -> "From A by P to D is at least 8 km. So one of the two walks is at least '4'." },
        when (step) { 0 -> if (r <= 4) "And M is only 2 km from there." else "Open ground, straight walks."; 1 -> "P may be anywhere."; else -> "Both are 4 only when P is 'halfway'." }, high = 170,
        pad = { when (step) { 0 -> { Note("nobody walks more than ${num(r, 2)} km"); Reach { Pick("Shorter", enabled = r > 3) { set(r - 0.5) }; Pick("Longer", enabled = r < 6) { set(r + 0.5) }; Go("Why?", r < 4) { step = 1; sound.pop() } } }
            1 -> { Reach { for (f in FACTS) Pick(f, on = f in picked) { said = ""; picked = if (f in picked) picked - f else (picked + f).takeLast(2) } }; Go("These two", picked.size == 2) { if (picked.toSet() == setOf(FACTS[0], FACTS[2])) { sound.good(); step = 2 } else { sound.thud(); said = if (FACTS[1] in picked) "M is close by, and never walks far. Which facts speak of A 'and' D?" else "The siren is another job. Which facts speak of 'any' P?" } } }
            else -> { Reach { Note("PA + PD ≥ AD"); Note("AD = 8 km") }; Go("Now you") { step = 3 } } } }, back = { country() }) { var from by remember { mutableDoubleStateOf(0.0) }
        Plane(v.span, "map", "Two villages. A ring round each reaches ${num(r, 2)} kilometres", step, pad = 16, awake = rememberAwake(), onDown = { q -> from = r - minOf(q far a, q far d); step == 0 }, onMove = { q, _ -> set(minOf(q far a, q far d) + from) }, tags = { v.ps.mapIndexed { i, q -> name(Turf.LETTERS[i], q, PEN, 20f) } + if (step >= 1) listOf(name("P", if (step == 2) along(p, v.middle, pull.value.toDouble()) else p, RED, 20f)) + (if (step == 1) listOf(onSide("8 km", a, d, p, PEN, key = "ad")) else emptyList()) else emptyList() }) { plot ->
            if (step == 0) { for ((i, c) in listOf(a, d).withIndex()) { drawCircle(DEEP[i].copy(alpha = 0.07f), plot.px(r), plot.at(c)); drawCircle(DEEP[i], plot.px(r), plot.at(c), style = Stroke(3.dp.toPx())) }; if (left.isNotEmpty()) area(plot, left, Color(0xFFFFB454).copy(alpha = 0.6f)); if (abs(r - 4) < 1e-9) star(plot.at(mid(a, d)), 1.2f) }
            else { side(plot, a, d, PEN, 2.dp); val q = if (step == 2) along(p, v.middle, pull.value.toDouble()) else p; side(plot, a, q, DEEP[0], 4.dp); side(plot, q, d, DEEP[1], 4.dp); pin(plot.at(q)); plot.ink.dot(plot.at(q), 12.dp.toPx()) }
            v.ps.forEachIndexed { i, q -> village(plot.at(q), i); plot.ink.dot(plot.at(q), 19.dp.toPx()) } } } }
private val FACTS = listOf("AD = 8 km", "M is 2 km off", "PA + PD ≥ AD", "the siren: 5 km")
