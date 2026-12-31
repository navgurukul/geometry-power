package org.navgurukul.geometry.g35

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.area
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.ceil
import kotlin.math.min

/** The squares of side 1/[n] that lie wholly inside the fish, by their corner nearest the tail and belly. */
internal class Netted(val n: Int, ps: List<P> = Flat.FISH) { val cells: List<P>; val bare: Double
    init { val s = 1.0 / n; val ox = ps.minOf { it.x }; val oy = ps.minOf { it.y }; val out = ArrayList<P>(); for (j in 0..ceil((ps.maxOf { it.y } - oy) * n).toInt()) for (i in 0..ceil((ps.maxOf { it.x } - ox) * n).toInt()) { val a = P(ox + i * s, oy + j * s); if (inside(ps, a, s)) out += a }; cells = out; bare = 1 - out.size * s * s / area(ps) }
    private fun inside(ps: List<P>, a: P, s: Double) = (0..4).all { t -> val v = s * t / 4; holds(ps, a + P(v, 0.0)) && holds(ps, a + P(v, s)) && holds(ps, a + P(0.0, v)) && holds(ps, a + P(s, v)) } }

/** Why it is so for a fish as well: three reasons, and what follows from them. */
internal object Why { /** [worth]: how many small squares a big one is, "9" or "k × k". */
    fun said(worth: String) = listOf("The same number of squares fits in both.", "Each big square is $worth small ones.", "Smaller squares leave less and less bare.", "So the big fish has $worth times the cover.")
    /** Whether [next] may follow what has been [said]. No reason leans on another, so they may come in any order; the end needs all three. */
    fun may(said: List<Int>, next: Int) = next !in said && (next < 3 || said.size == 3) }

private enum class Net { FILL, HOLDS, HALVE, ORDER, CUBES, CUBED, WORDS }

/** Even a fish, which no square fits: the same number of squares in both, and each big one worth so many small ones. */
@Composable internal fun FishWay(stage: Stage) { val light = Light.WATER; val k = if (stage.depth >= 4) rat(5, 2) else 3.r; val kd = k.toDouble(); val dp = dp(1); val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val art = remember(dp) { Draw35(dp) }
    val nets = remember { listOf(10, 20, 40, 80).map { n -> lazy { Netted(n) } } }; var level by remember { mutableIntStateOf(0) }; val net = nets[level].value; val why = remember { Why.said(if (stage.depth >= 4) "k × k" else num(Grow.cover(k))) }
    // The finest nets take a slow phone a moment: they are counted behind the scenes while the first is laid.
    LaunchedEffect(Unit) { withContext(Dispatchers.Default) { nets.forEach { it.value } } }
     val laid = remember { mutableStateListOf<Int>() }; var step by remember { mutableStateOf(Net.FILL) }; var typed by remember { mutableStateOf("") }; var ok by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }; val order = remember { mutableStateListOf<Int>() }; var early by remember { mutableStateOf<Int?>(null) }; val show = remember { listOf(1, 3, 0, 2).let { if (stage.rng.nextBoolean()) it.reversed() else it } }; var slips by remember { mutableIntStateOf(0) }; val split = rememberEase(1.0, stage.still)
    val quest = remember { if (stage.depth >= 4) Make.like("how-much-taller", stage.rng, stage.world) { !(it as HowMuchTaller).k.isInt } else Make.without(Bug.BOXES, stage.rng, stage.world) }; LaunchedEffect(Unit) { stage.asked() }
    fun onto(s: Net) { step = s; typed = ""; stage.asked() }
    if (step == Net.WORDS) { WordsOnly(stage, quest, light) { stage.done(Keepsake("Any shape: the 'same number' of squares fits in both, and each big one is k × k small ones. With cubes, k × k × k.", "k², k³", "A fish ${num(k)} times as long: ${num(Grow.cover(k))} times the cover, ${num(Grow.fill(k))} times the filling")) }; return }
    fun lay(i: Int) { if (i in laid) return; laid += i; if (laid.size % 3 == 1) buzz(); if (laid.size == net.cells.size) { sounds.good(); onto(Net.HOLDS) } }
    fun halve() { if (level >= 3 || split.busy) return; level++; sounds.pop(); if (level < 3) { split.set(0.0); split.go(1.0, 600) } }
    /** The first try at the order, either way: what follows is one of four, so luck is a quarter. */
    fun tell(right: Boolean) = stage.answered(Plain("how-much-cover", 0.6, "the end last"), if (right) "the end last" else "the end too early", right, guess = 0.25, stage = 4)
    val sq = num(Grow.cover(k)); val cu = num(Grow.fill(k)); val bare = Math.round(net.bare * 100).toInt()
    val say = when (step) {
        Net.FILL -> if (laid.isEmpty()) "The big fish is '${num(k)} times' as long, and so are its squares. 'Rub' them on." else "'${laid.size}' in the small one, and '${laid.size}' in the big one. Go on."
        Net.HOLDS -> "The 'same number' in both! How many small ones is a big square worth?"
        Net.HALVE -> if (level == 0) (if (ok) "Yes, '$sq'. But look: the edges are bare. 'Halve' the squares." else "${num(k)} along, ${num(k)} up: '$sq'. But the edges are bare. 'Halve' the squares.") else if (level < 3) "'${net.cells.size}' in each, and less is bare. Halve them 'again'." else "Only '$bare in 100' is bare now, in both. It gets as small as you like."
        Net.ORDER -> if (early != null) "That is where we 'end up'. Which reasons must come before it?" else if (order.isEmpty()) "Why does it hold for a fish? Tap the reasons, and 'last' what follows from them." else if (order.size < 3) "And what 'else' do we know?" else if (order.size == 3) "So 'what follows'?" else "That holds for 'any shape': nothing in it was about fish."
        Net.CUBES -> "A real fish is solid. In 'cubes', how many small ones is a big one worth?"
        else -> if (ok) "Yes, '$cu': ${num(k)} × ${num(k)} × ${num(k)}. So the big fish is $cu times as heavy." else "${num(k)} along, ${num(k)} back and ${num(k)} up: '$cu', not $said. So it is $cu times as heavy." }
    Place(say, light, high = when (step) { Net.HOLDS, Net.CUBES -> 224; Net.ORDER -> 284; else -> 76 }, pad = { when (step) {
        Net.FILL -> Pick("Lay some", light) { val more = net.cells.indices.filter { it !in laid }.take(6); for (i in more) lay(i) }
        Net.HOLDS -> { Line(typed, light, after = "small squares"); Keys(typed, { typed = it }, light, 6, parts = !k.isInt); Go("Check", light, isRight(typed, Grow.cover(k)) != null) { ok = isRight(typed, Grow.cover(k)) == true; stage.answered(Plain("how-much-cover", if (k.isInt) 0.35 else 0.55, sq, mapOf(Bug.DOUBLE to num(k), Bug.COUNT to num(k * 2.r))), if (ok) sq else asWritten(typed), ok, stage = 3); if (ok) sounds.good(); onto(Net.HALVE) } }
        Net.HALVE -> if (level < 3) Pick("Halve the squares", light, enabled = !split.busy) { halve() } else Go("So why is it true?", light, !split.busy) { onto(Net.ORDER) }
        Net.ORDER -> if (order.size == 4) Go("And a real fish?", light) { onto(Net.CUBES) } else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { for (r in show) { val at = order.indexOf(r); Slab({ if (at < 0) { if (Why.may(order, r)) { order += r; early = null; sounds.pop(); if (order.size == 4) { sounds.good(); if (slips == 0) tell(true) } } else { early = r; if (slips++ == 0) tell(false); sounds.thud() } } }, if (at >= 0) light.go else light.quiet, Modifier.fillMaxWidth(), enabled = at < 0) {
            Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { if (at >= 0) T("${at + 1}", display(21.sp, light.goInk)); T(why[r], sans(16.sp, if (at >= 0) light.goInk else light.quietInk)) } } } }
        Net.CUBES -> { Line(typed, light, after = "small cubes"); Keys(typed, { typed = it }, light, 6, parts = !k.isInt); Go("Check", light, isRight(typed, Grow.fill(k)) != null) { ok = isRight(typed, Grow.fill(k)) == true; said = asWritten(typed); stage.answered(Plain("how-much-clay", if (k.isInt) 0.35 else 0.6, cu, mapOf(Bug.DOUBLE to num(k), Bug.SQUARE to sq)), if (ok) cu else said, ok, stage = 3); if (ok) sounds.good(); onto(Net.CUBED) } }
        else -> Go("Now without a picture", light) { onto(Net.WORDS) } } }) { area ->
        val b = Flat.BOX; val u = min(area.width * 0.93f / (b.width * kd.toFloat()), (area.height - 34 * dp) / (b.height * (kd.toFloat() + 1.05f))); val small = Offset(area.width * 0.035f - b.left * u, 10 * dp - b.top * u); val low = 10 * dp + b.height * u; val big = Offset(area.width / 2 - b.center.x * kd.toFloat() * u, low + (area.height - low) / 2 - b.center.y * kd.toFloat() * u)
        /** The square under a finger, in whichever fish it is. */
        fun cell(o: Offset): Int? { for ((c, s) in listOf(small to u, big to u * kd.toFloat())) { val p = P((o.x - c.x) / s.toDouble(), (c.y - o.y) / s.toDouble()); val i = net.cells.indexOfFirst { p.x >= it.x && p.x < it.x + 1.0 / net.n && p.y >= it.y && p.y < it.y + 1.0 / net.n }; if (i >= 0) return i }; return null }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = if (step == Net.CUBES || step == Net.CUBED) "A small cube, and a big cube ${num(k)} times as wide" else "A small fish and one ${num(k)} times as long, with ${if (step == Net.FILL) laid.size else net.cells.size} squares in each"; shown = Seen(step.name, laid.size, listOf(small, big, Offset(u, 0f))) }.fingerFor(step, { o -> if (step == Net.FILL) { cell(o)?.let(::lay); true } else false }, { o, _ -> if (step == Net.FILL) cell(o)?.let(::lay) })) {
            with(art) { ripples(dp, light); if (step == Net.CUBES || step == Net.CUBED) { val s = min(size.width * 0.56f / kd.toFloat() / 1.4f, size.height * 0.80f / (kd.toFloat() * 1.35f)); block(Look3(-34.0, 24.0, Offset(size.width * 0.17f, size.height * 0.70f), s), Pull()); val see = Look3(-34.0, 24.0, Offset(size.width * 0.62f, size.height * 0.62f + 0.35f * s * kd.toFloat()), s); if (step == Net.CUBED) block(see, Pull.all(kd), Dye.LIME) else brush.box(this@Canvas, see, -kd.toFloat() / 2, -kd.toFloat() / 2, 0f, kd.toFloat(), kd.toFloat(), kd.toFloat(), Dye.LIME, 0.04f); return@with }
                for ((c, s) in listOf(small to u, big to u * kd.toFloat())) { fish(this@Canvas, c, s, dp); val n = net.n; val w = s / n; path.rewind(); for ((i, p) in net.cells.withIndex()) if (step != Net.FILL || i in laid) { val x = c.x + (p.x * s).toFloat(); val y = c.y - ((p.y + 1.0 / n) * s).toFloat(); val g = if (w > 9 * dp) 1f * dp else w * 0.10f; val m = w / 2 * (1 - 0.5f * (1 - split.v.toFloat())) - g; path.moveTo(x + w / 2 - m, y + w / 2 - m); path.lineTo(x + w / 2 + m, y + w / 2 - m); path.lineTo(x + w / 2 + m, y + w / 2 + m); path.lineTo(x + w / 2 - m, y + w / 2 + m); path.close() }; drawPath(path, Color(0xFFFFE08A)); eye(this@Canvas, c, s)
                    if (step == Net.HOLDS || step == Net.HALVE && level == 0) { val p = net.cells[net.cells.size / 2]; val x = c.x + (p.x * s).toFloat(); val y = c.y - ((p.y + 1.0 / n) * s).toFloat(); if (s == u || step == Net.HOLDS) drawRect(Color(0xFFB22A5B), Offset(x, y), Size(w, w)) else { val t = u / n; for (j in 0 until ceil(kd).toInt()) for (i in 0 until ceil(kd).toInt()) { val a = min(1.0, kd - i).toFloat(); val b = min(1.0, kd - j).toFloat(); drawRect(Color(0xFFB22A5B), Offset(x + i * t + dp, y + j * t + dp), Size(t * a - 1.6f * dp, t * b - 1.6f * dp)) } } } }
                val count = if (step == Net.FILL) laid.size else net.cells.size; val tx = (small.x + b.right * u + size.width) / 2; val fine = step == Net.HALVE || step == Net.ORDER; geo(set, "${big(count)} and ${big(count)}", Offset(tx, 10 * dp + b.height * u * (if (fine) 0.28f else 0.5f)), display((if (count > 999) 21 else 26).sp, light.ink)); if (fine) geo(set, "$bare in 100 bare", Offset(tx, 10 * dp + b.height * u * 0.28f + 27 * dp), sans(16.sp, light.ink)) } } } }
private fun DrawScope.ripples(dp: Float, light: Light) { for (i in 0..13) { val x = size.width * ((i * 43 % 100) / 100f); val y = size.height * ((i * 29 % 97) / 97f); drawArc(light.ink.copy(alpha = 0.07f), 200f, 140f, false, Offset(x, y), Size((40 + i % 4 * 14) * dp, 15 * dp), style = Stroke(2.4f * dp, cap = StrokeCap.Round)) } }
private fun Draw35.fish(d: DrawScope, c: Offset, s: Float, dp: Float) = with(d) { poly(Flat.FISH, c + Offset(0f, 4 * dp), s, Color(0x26000000)); poly(Flat.FISH, c, s, Color(0xFFFF8468), Color(0xFF7A1F3A), if (s > 200 * dp) 3f else 2.2f) }
private fun eye(d: DrawScope, c: Offset, s: Float) = with(d) { val e = Offset(c.x + 0.375f * s, c.y - 0.055f * s); drawCircle(Color(0xFFFFF7EA), 0.032f * s, e); drawCircle(Color(0xFF7A1F3A), 0.032f * s, e, style = Stroke(0.006f * s)); drawCircle(Color(0xFF2B1220), 0.017f * s, e + Offset(0.006f * s, 0f)) }
