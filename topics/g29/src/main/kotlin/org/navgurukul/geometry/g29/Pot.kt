package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// Way 4. A round pot in a three-sided iron stand. The two pieces at a corner must match, and mending one corner breaks the next: until all three do.

private enum class O { BEADS, DROP, CHAIN, PAIR, CHOOSE }

@Composable
internal fun PotWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.pot(stage.rng, stage.depth <= 2, true) }; AskView(stage, q) { stage.done(Keep.pot(stage.depth)) } } else Kitchen(stage) { ask = true } }

@Composable
private fun Kitchen(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still; val deep = stage.depth >= 3
    val steps = remember { if (deep) listOf(O.CHAIN, O.PAIR, O.CHOOSE) else listOf(O.BEADS, O.DROP) }; var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]
    val st = remember { val (x, y, z) = listOf(listOf(12, 14, 16), listOf(12, 14, 16), listOf(12, 13, 15), listOf(11, 14, 15)).random(stage.rng).shuffled(stage.rng); Stand((x + y).toDouble(), (y + z).toDouble(), (z + x).toDouble()) }
    val look = remember { stage.pose() }; val turn = remember { val lean = look.lean(stage.rng, st.ps); if (look.tilt < 0.15 && look.upsideDown < 0.5) (stage.rng.nextInt(3) * 120 + 8).toDouble() else lean }
    // Each bead is kept by its way from the first corner of its bar: A on AB, B on BC, C on CA.
    val bars = remember { listOf(st.ab, st.bc, st.ca) }; val truth = remember { listOf(st.pa, st.pb, st.pc) }; var at by remember { mutableStateOf(bars.map { it / 2 }) }; var held by remember { mutableIntStateOf(-1) }; var moves by remember { mutableIntStateOf(0) }
    var x by remember { mutableDoubleStateOf(4.0 + stage.rng.nextInt(3)) }; var tried by remember { mutableStateOf(listOf<Pair<Int, Int>>()) }; var signs by remember { mutableStateOf(listOf(0, 0, 0)) }; var note by remember { mutableStateOf<String?>(null) }
    val fits = List(3) { i -> abs(at[i] - (bars[(i + 2) % 3] - at[(i + 2) % 3])) < 0.01 }; val all = fits.all { it }; val back = st.back(x); val closed = abs(back - x) < 0.01; val need = listOf(1, -1, 1)
    val drop by rememberRun((all || closed && step != O.CHAIN).takeIf { it && step != O.BEADS || it && step == O.BEADS }, still, 900); val time by rememberFrames(!still, awake) { }
    val ended = when (step) { O.BEADS -> all; O.DROP -> true; O.CHAIN -> tried.size >= 3; O.PAIR -> closed; O.CHOOSE -> signs == need }
    fun put(i: Int, v: Double) { if (all) return; val w = v.roundToInt().toDouble().coerceIn(1.0, bars[i] - 1); if (w != at[i]) { at = at.toMutableList().also { it[i] = w }; moves++; note = null; val now = List(3) { j -> abs(at[j] - (bars[(j + 2) % 3] - at[(j + 2) % 3])) < 0.01 }; if (now.all { it }) { buzz(); sound.good() } else if (now[i] || now[(i + 1) % 3]) sound.pop() } }
    fun send(v: Double) { val w = v.roundToInt().toDouble().coerceIn(max(1.0, st.ab - st.bc + 1), min(st.ab - 1, st.ab + st.ca - st.bc - 1)); if (w != x) { x = w; if (step == O.PAIR && abs(st.back(w) - w) < 0.01) { buzz(); sound.good() } } }
    fun keepTry() { val p = x.roundToInt() to st.back(x).roundToInt(); if (p !in tried && tried.size < 4) { tried = tried + p; sound.pop() } }
    fun next() { note = null; if (nth == steps.lastIndex) onDone() else { nth++
        // Whoever left the bead on the right place by chance still has to find it.
        if (steps[nth] == O.PAIR && closed) x -= 4 } }
    val worst = fits.indexOfFirst { !it }; val total = (st.ab + st.ca - st.bc).roundToInt()
    val words = note ?: when (step) {
        O.BEADS -> if (moves == 0) "A round pot needs 'equal' pieces at each corner. 'Slide' the beads." else if (!all) (if (fits.count { it } > 0) "Corner ${"ABC"[fits.indexOf(true)]} matches. Now look at ${"ABC"[worst]}: ${nice(at[worst])} and ${nice(bars[(worst + 2) % 3] - at[(worst + 2) % 3])}." else "At a corner, both ways to the pot are 'equally long'. Mend one corner.") else "All three 'match'! Now the pot can go in."
        O.DROP -> "In it goes. Not one of the three places is the 'middle' of its bar."
        O.CHAIN -> if (tried.isEmpty()) "Equal pieces swing round. 'Move' the bead at A: what comes 'back' to A?" else if (!ended) "Out ${tried.last().first}, back ${tried.last().second}. Try 'another' place." else "Add each pair: always 'the same', $total."
        O.PAIR -> if (!closed) "Out and back make $total together. Put the bead where both are 'equal'." else "${nice(x)} out, ${nice(x)} back. The ring closes, and the pot 'fits'."
        O.CHOOSE -> if (!ended) "Now without trying: add or take each bar, then halve, to get ${nice(st.pa)}." else "The two bars at A, 'less' the one across. Then half." }
    val total2 = signs.zip(bars).sumOf { it.first * it.second }
    Place(words, { Cement() }, high = 134, pad = { when (step) {
        O.BEADS -> { if (!all) Reach { for (i in 0..2) { val a = "ABC"[i]; val b = "ABC"[(i + 1) % 3]; Pick("$a$b", on = held == i, says = "Choose the bead on bar $a$b") { held = i } }; if (held >= 0) { Pick("−", says = "Move this bead 1 back") { put(held, kotlin.math.ceil(at[held]) - 1) }; Pick("+", says = "Move this bead 1 on") { put(held, kotlin.math.floor(at[held]) + 1) } } }; Go("Put the pot in", ended) { next() } }
        O.DROP -> { Reach { Sum("${nice(st.pa)} + ${nice(st.pb)} = ${nice(st.ab)}", 17, true); Sum("${nice(st.pb)} + ${nice(st.pc)} = ${nice(st.bc)}", 17, true); Sum("${nice(st.pc)} + ${nice(st.pa)} = ${nice(st.ca)}", 17, true) }; Go("Go on") { next() } }
        O.CHAIN -> { Reach { if (!ended) { Pick("−", says = "Move the bead 1 back") { send(x - 1); keepTry() }; Pick("+", says = "Move the bead 1 on") { send(x + 1); keepTry() } }; for ((a, b) in tried.takeLast(3)) Sum("$a + $b" + if (ended) " = $total" else "", 17, ended) }; Go("Go on", ended) { next() } }
        O.PAIR -> { if (!closed) Reach { Pick("−", says = "Move the bead 1 back") { send(x - 1) }; Pick("+", says = "Move the bead 1 on") { send(x + 1) } } else Reach { Sum("$total ÷ 2 = ${nice(st.pa)}", 19, true) }; Go("Go on", ended) { next() } }
        O.CHOOSE -> { Reach { for (i in listOf(0, 2, 1)) Pick((if (signs[i] == 0) "? " else if (signs[i] > 0) "+ " else "− ") + nice(bars[i]), on = signs[i] != 0, says = "Bar ${"ABC"[i]}${"ABC"[(i + 1) % 3]}, ${nice(bars[i])}: ${if (signs[i] == 0) "not used yet" else if (signs[i] > 0) "added" else "taken away"}") { if (signs != need) { signs = signs.toMutableList().also { it[i] = if (it[i] == 1) -1 else 1 }; note = null; if (signs == need) sound.good() else { sound.pop(); if (0 !in signs) note = "That gives ${nice(signs.zip(bars).sumOf { it.first * it.second } / 2)}, 'not' ${nice(st.pa)}. Tap a bar to change its sign." } } }; if (0 !in signs) Sum("half: ${nice(total2 / 2)}", 17, ended) }; Go("Go on", ended) { next() } } } }) {
        val size = constraints.box(); val d = k.d; val v = remember(size) { View.fit(st.ps, size, 42 * d, turn) }; val bead = { i: Int -> val a = st.ps[i]; val b = st.ps[(i + 1) % 3]; v.at(a + (b - a).unit * at[i]) }; val chain = v.at((st.b - st.a).unit * x)
        Canvas(Modifier.fillMaxSize().testTag("stand").wakes(awake).semantics { contentDescription = "An iron stand from above. Bar AB is ${nice(st.ab)}, BC ${nice(st.bc)}, CA ${nice(st.ca)} centimetres. " + if (deep) "The bead is ${nice(x)} from A; what comes back is ${nice(back)}" else (0..2).joinToString { "On ${"ABC"[it]}${"ABC"[(it + 1) % 3]} the bead is ${nice(at[it])} from ${"ABC"[it]}" } }
            .fingerFor(step, onDown = { q -> if (step == O.BEADS && !all) { val i = (0..2).minBy { (bead(it) - q).getDistance() }; if (near(bead(i), q, 52 * d)) { held = i; true } else false } else (step == O.CHAIN && !ended || step == O.PAIR && !closed) && near(chain, q, 60 * d) },
                onMove = { q, _ -> val i = if (step == O.BEADS) held else 0; if (i >= 0) { val a = st.ps[i]; val b = st.ps[(i + 1) % 3]; val w = (v.back(q) - a) dot (b - a).unit; if (step == O.BEADS) put(i, w) else send(w) } }, onUp = { _, _ -> if (step == O.CHAIN) keepTry() })) {
            val t = time; val quiet = still || awake.asleep; val full = step == O.DROP || step == O.PAIR && closed || step == O.CHOOSE
            stand(k, v, st); val c = v.at(st.o); if (full || all) pot(k, c, v.px(st.r), if (step == O.CHOOSE) 1f else drop)
            val labels = ArrayList<Triple<String, Offset, Color>>(6)
            fun piece(i: Int, j: Int, len: Double, good: Boolean?, label: Boolean = true) { val a = st.ps[i]; val b = st.ps[j]; val u = (b - a).unit; val m = v.at(a + u * (len / 2)); val side = v.at(st.o); val n = (m - v.at(a + u * (len / 2) + (st.o - (a + u * (((st.o - a) dot u)))))).let { it / max(1f, it.getDistance()) }; val color = if (good == null) Hue.pathDark else if (good) Hue.squareDark else Color(0xFFA33A00); rod(k, v.at(a), v.at(a + u * len), if (good == null) Hue.path else if (good) Hue.square else Color(0xFFE0772A), 5f); if (label && side != m) labels += Triple(nice(len), m + n * (22 * d), color) }
            if (!deep) { for (i in 0..2) { val p = (i + 2) % 3; val good = fits[i]; piece(i, (i + 1) % 3, at[i], good); piece(i, p, bars[p] - at[p], good); val y = st.ps[i]; val from = v.at(y); if (good) { val r = v.px(at[i]); between(k, from, v.at(st.ps[(i + 1) % 3]), v.at(st.ps[p]), Hue.square, r / d, wash = 0.10f) } }
                for (i in 0..2) { val q = bead(i); if (!all && step == O.BEADS) knob(k, q, held == i, t, quiet, Hue.path) else { drawCircle(Color.White, 8 * d, q); drawCircle(Hue.square, 6 * d, q) } } }
            else { // One bead, and what its piece becomes: round B, round C, and back round A.
                val y = st.ab - x; val z = st.bc - y; val w = st.ca - z; val done = closed && step != O.CHAIN; piece(0, 1, x, done.takeIf { it }); piece(1, 0, y, true); piece(1, 2, y, true); piece(2, 1, z, true, false); piece(2, 0, z, true); piece(0, 2, w, done.takeIf { it })
                between(k, v.at(st.b), v.at(st.a), v.at(st.c), Hue.square, v.px(y) / d, wash = 0.08f); between(k, v.at(st.c), v.at(st.b), v.at(st.a), Hue.square, v.px(z) / d, wash = 0.08f); if (done) between(k, v.at(st.a), v.at(st.b), v.at(st.c), Hue.square, v.px(x) / d, wash = 0.10f) else { between(k, v.at(st.a), v.at(st.b), v.at(st.c), Hue.path, v.px(w) / d, wash = 0.05f) }
                if (done) { val q = v.at(st.c + (st.b - st.c).unit * z); drawCircle(Color.White, 8 * d, q); drawCircle(Hue.square, 6 * d, q) }; val e = v.at((st.c - st.a).unit * w); drawCircle(Color.White, 8 * d, e); drawCircle(if (done) Hue.square else Hue.path, 6 * d, e); if (step == O.CHAIN && !ended || step == O.PAIR && !closed) knob(k, chain, false, t, quiet, Hue.path) else { drawCircle(Color.White, 8 * d, chain); drawCircle(if (done) Hue.square else Hue.path, 6 * d, chain) } }
            for ((s, p, c1) in labels) tag(k, s, p, c1, 17f)
            for (i in 0..2) { val p = v.at(st.ps[i]); val n = (p - c) / (p - c).getDistance(); tag(k, "${"ABC"[i]}", p + n * (17 * d), Hue.ink, 17f, Color(0xFFEAF7F5)) } } } }

/** Three iron bars, welded at the corners, with short legs. */
internal fun DrawScope.stand(k: Kit29, v: View, st: Stand) { val d = k.d; val c = v.at(st.o); for (i in 0..2) { val p = v.at(st.ps[i]); val n = (p - c) / (p - c).getDistance(); drawLine(Color.Black.copy(alpha = 0.22f), p + Offset(3 * d, 7 * d), p + n * (13 * d) + Offset(3 * d, 7 * d), 8 * d, StrokeCap.Round) }
    val p = k.path; p.rewind(); for ((i, q) in st.ps.withIndex()) { val s = v.at(q) + Offset(3 * d, 7 * d); if (i == 0) p.moveTo(s.x, s.y) else p.lineTo(s.x, s.y) }; p.close(); drawPath(p, Color.Black.copy(alpha = 0.22f), style = k.pen(9f)); p.rewind(); for ((i, q) in st.ps.withIndex()) { val s = v.at(q); if (i == 0) p.moveTo(s.x, s.y) else p.lineTo(s.x, s.y) }; p.close(); drawPath(p, Hue.iron, style = k.pen(8.5f)) }
/** A clay pot from above: its widest ring is what leans on the bars. [z] runs to 1 as it is put in. */
internal fun DrawScope.pot(k: Kit29, c: Offset, r: Float, z: Float) { val g = easy(z); val big = r * (1 + 0.35f * (1 - g)); val at = c - Offset(0f, 40 * k.d * (1 - g)); val a = (g * 2).coerceAtMost(1f); drawCircle(Color.Black.copy(alpha = 0.20f * a), big, at + Offset(2 * k.d, (6 + 26 * (1 - g)) * k.d)); drawCircle(Color(0xFFBF5B32).copy(alpha = a), big, at); drawCircle(Color(0xFFE08A58).copy(alpha = a), big * 0.985f, at, style = k.flat(2.4f)); drawCircle(Color(0xFFA94A25).copy(alpha = a), big * 0.72f, at, style = k.flat(3f)); drawCircle(Color(0xFFD67A4A).copy(alpha = a), big * 0.58f, at); drawCircle(Color(0xFF6E2C14).copy(alpha = a), big * 0.46f, at); drawArc(Color.White.copy(alpha = 0.35f * a), 190f, 70f, false, at - Offset(big * 0.86f, big * 0.86f), Size(big * 1.72f, big * 1.72f), style = k.pen(4f)) }

@Composable internal fun Cement() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().drawWithCache { val d = density; val g = 76 * d; onDrawBehind { drawRect(Color(0xFF8CCFC9)); var y = 0f; var j = 0; while (y < size.height) { var x = 0f; var i = 0; while (x < size.width) { if ((i + j) % 2 == 0) drawRect(Color(0xFF9BD8D2), Offset(x, y), Size(g, g)); val c = Offset(x + g / 2, y + g / 2); for (q in 0..3) drawCircle(Color.White.copy(alpha = 0.16f), 5 * d, c.toward(q * 90.0 + 45, 11 * d)); x += g; i++ }; y += g; j++ } } })
