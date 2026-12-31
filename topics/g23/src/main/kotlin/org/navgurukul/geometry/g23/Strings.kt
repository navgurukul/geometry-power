package org.navgurukul.geometry.g23

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz

import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.norm

// Which dots can it touch? A string five steps long swings about the lamp. The dots it meets are a surprise, and the elbow says why.

private enum class Str { BET, SWING, ALL, WHY, CLOSE, MISS, LAST }

@Composable internal fun FiveString(stage: Stage) { val t = Hue.blush; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val dots = remember { touched(25) }; val dirs = remember { dots.map { norm(it.p.dir) } }
    var beat by remember { mutableStateOf(Str.BET) }; var bet by remember { mutableStateOf("") }; var found by remember { mutableStateOf(setOf<S>()) }; var early by remember { mutableStateOf(false) }; var shown by remember { mutableStateOf<S?>(null) }; var seen by remember { mutableStateOf(setOf<S>()) }; var touches by remember { mutableStateOf<Boolean?>(null) }; val close = remember { listOf(S(5, 1), S(5, -1), S(-5, 1), S(-5, -1)).random(stage.rng) }
    val go = rememberEase(-25.0); var last by remember { mutableDoubleStateOf(-25.0) }; var low by remember { mutableDoubleStateOf(-25.0) }; var high by remember { mutableDoubleStateOf(-25.0) }
    if (beat == Str.LAST) { AskView(stage, remember { Make.far(stage.rng, true, true) }, "Done") { stage.done(Keepsake("The string is as long as the elbow says: across × across + up × up is the string times itself.", "a² + b² = 25", (seen.lastOrNull { !it.flat } ?: S(4, 3)).let { "$it: ${it.x * it.x} + ${it.y * it.y} = 25, so 5 steps" })) }; return }
    /** The end has moved to [now] degrees: every dot passed on the way has been touched. */
    fun moved(now: Double) { val a = minOf(last, now); val b = maxOf(last, now); for ((i, d) in dirs.withIndex()) { var k = d + 360 * floor((a - d) / 360); while (k <= b + 0.6) { if (k >= a - 0.6 && dots[i] !in found) { found = found + dots[i]; sounds.note(294.0 * Math.pow(2.0, found.size / 12.0)); buzz(); early = false }; k += 360 } }; last = now; low = minOf(low, now); high = maxOf(high, now); if (found.size == 12 && beat == Str.SWING) { beat = Str.ALL; sounds.good() } }
    fun turn(to: Double) { go.set(to); moved(to) }
    fun next() { val now = norm(go.v); val d = dirs.map { norm(it - now).let { k -> if (k < 0.7) k + 360 else k } }.min(); val to = go.v + d; go.go(to, 420) { moved(to) } }
    val say = when (beat) { Str.BET -> "A string '5 steps' long swings about the lamp. How many dots can its end 'touch'?"
        Str.SWING -> if (early) "There are more. 'Swing on', all the way round." else if (found.isEmpty()) "Swing it round. It rings when the end meets a dot." else "'${found.size}' so far, the last one at ${found.last()}."
        Str.ALL -> "'12' dots${if (bet == "12") ", as you bet" else if (bet.isEmpty()) "" else ", not $bet"}. Four lie along the rows: what about the other eight?"
        Str.WHY -> shown?.let { "'${abs(it.x)} × ${abs(it.x)} + ${abs(it.y)} × ${abs(it.y)} = 25', and 5 × 5 is 25 too." } ?: "Tap a flower. The elbow shows why the string reaches it."
        Str.CLOSE -> "The end passes very close to '$close'. Does it touch that dot?"; else -> "'5 × 5 + 1 × 1 = 26', not 25. The dot is '√26 ≈ 5.1' steps away." }
    val under = when (beat) { Str.BET -> "Just bet: you will find out."; Str.ALL -> "${dots.filter { !it.flat && it.x > 0 && it.y > 0 }.joinToString("  ")} and their turns."; Str.WHY -> if (shown == null) "Try one that is not on a row." else (walk(shown!!) + ". " + if (seen.count { !it.flat } < 2) "Tap another slanting one." else "").trim(); Str.MISS -> if (touches == false) "You were right not to trust the eye." else "The eye says yes, the numbers say no."; else -> "" }
    Yard(t, say, under, pad = { when (beat) {
        Str.BET -> Line { for (c in listOf("4", "8", "12", "20")) Card(t, c, size = 22) { bet = c; beat = Str.SWING; sounds.pop() } }
        Str.SWING -> Line { Card(t, "Swing to the next dot", on = !go.busy, size = 17) { next() }; if (found.isNotEmpty()) Card(t, "That is all", size = 17) { early = true; sounds.thud() } }
        Str.ALL -> Go(t, "Why so many?") { beat = Str.WHY }
        Str.WHY -> if (seen.count { !it.flat } >= 2) Go(t, "A close one") { beat = Str.CLOSE; go.go(360.0 * Math.round(go.v / 360), 500) } else Line { for (d in listOf(S(4, 3), S(-3, 4), S(0, -5))) Card(t, "$d", picked = shown == d) { shown = d; seen = seen + d } }
        Str.CLOSE -> Line { Card(t, "It touches") { touches = true; beat = Str.MISS; sounds.thud() }; Card(t, "It misses") { touches = false; beat = Str.MISS; sounds.good() } }
        else -> Go(t, "One question") { beat = Str.LAST } } }) { area -> val plot = rememberFloor(area, 6.0)
        val hands = Modifier.finger(onDown = { o -> when (beat) { Str.SWING -> !go.busy; Str.WHY -> { val s = dots.minBy { plot.back(o) far it.p }; if (plot.back(o) far s.p < 1.0) { shown = s; seen = seen + s; sounds.pop() }; true }; else -> false } }, onMove = { o, by -> if (beat == Str.SWING) turn(go.v + plot.round(P.O, o, by)) })
        Floor(t, plot, "Dots round a lamp, with a string 5 steps long", Seen(beat.name, plot::at, go.v, found), lamp = true, axes = beat >= Str.WHY, hands = hands) { p -> val tags = ArrayList<Tag>(); val o = p.at(P.O); val r = p.px(5.0); val e = P(cos(Math.toRadians(go.v)), sin(Math.toRadians(go.v))) * 5.0
            if (high - low >= 360 || found.size == 12) drawCircle(t.line.copy(alpha = 0.35f), r, o, style = Stroke(2.dp.toPx())) else if (high > low) drawArc(t.line.copy(alpha = 0.35f), -high.toFloat(), (high - low).toFloat(), false, Offset(o.x - r, o.y - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(2.dp.toPx()))
            for (f in found) flower(p, f.p, false)
            when (beat) { Str.BET, Str.SWING, Str.ALL -> { string(p, P.O, e, t); if (beat == Str.SWING) cap(p, e, t, round = true) else drawCircle(t.line, 6.dp.toPx(), p.at(e)); if (beat == Str.BET) tags += near("5 steps", e / 2.0, go.v + 90, t.ink, 17f) }
                Str.WHY -> shown?.let { elbow(p, P.O, it.p, t); string(p, P.O, it.p, t); flower(p, it.p); tags += near("$it", it.p, it.p.dir, t.ink, 18f) }
                Str.CLOSE, Str.MISS -> { val d = close; if (beat == Str.MISS) elbow(p, P.O, d.p, t); string(p, P.O, d.p.unit * 5.0, t); if (beat == Str.MISS) { lens(p, d.p.unit * 5.0 - d.p.unit.left, d.p, d.p.unit * 5.0 + d.p.unit.left, Offset(size.width - 62.dp.toPx(), 62.dp.toPx()), t, 9f, 1f) } else ring(p, d.p, t.glow, 13.dp); tags += near("$d", d.p, if (d.x > 0) 60.0 else 120.0, t.ink, 17f) }; else -> {} }
            names(p, names, tags, t.paper()) } } }
/** A tight string of twisted red thread. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.string(p: org.navgurukul.geometry.kit.geo.Plot, a: P, b: P, t: Tone) { flour(p, a, b, t.line, wide = 3.dp, grains = false); thread(p, a, b, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.55f), 1.2.dp) }
