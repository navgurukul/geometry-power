package org.navgurukul.geometry.g26

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.SketchPad
import org.navgurukul.geometry.kit.geo.rememberGeo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// One question. A wrong answer is drawn as what it would mean; then the thing is taken apart and shows itself.

internal enum class Phase { ASK, OFF, WHY }

/** How a slice sits: the direction in which it starts, and how it looked. */
internal class Sat(val start: Float, val look: Look, val room: Float)
/** Turns a slice of [a] degrees the way the app wants this learner's eye to work. */
internal fun Stage.sit(a: Int): Sat { val want = pose(); val flat = listOf(P.O, P.polar(1.0, 0.0), P.polar(1.0, a.toDouble())); val now = want.pose(flat, rng); val turn = norm((now[1] - now[0]).dir).toFloat(); val small = if (want.small > 0.5) 0.6f else 1f
    return Sat(turn, Look.of(now).with("small", if (small < 1f) 0.6 else 0.0), small) }

@Composable
internal fun AskView(stage: Stage, q: Q, onDone: (Boolean) -> Unit) { LaunchedEffect(q) { stage.asked() }; if (q.task is Task.More) AskMore(stage, q, q.task, onDone) else AskNumber(stage, q, onDone) }

private fun u(q: Q) = q.unit.removeSuffix("²")
/** What the wrong number would mean, in the thing itself. */
private fun meant(q: Q, given: String): String { val g = pretty(given); val t = q.task; val it = q.noun?.bare ?: "round"
    return when (val bug = q.bug(given)) { null -> if (q.answer.contains('π') && read(given)?.let { v -> close(v, q.truth / PI * 3, 0.004) } == true) "'$g' takes π as 3. It is a little 'more' than that." else "You said '$g'. Let us take it apart and see."
        Bug.RIM -> when (t) { is Task.Ring -> "'$g' is thread: the outer 'rim' less the inner one. Thread covers nothing."; is Task.Back -> "Reaching '$g', it would 'cover' far more: about ${nice(PI * read(given)!!.let { v -> v * v }, 0)}."; else -> "'$g' is how far it is round the 'rim'. That thread fills nothing." }
        Bug.WIDTH -> "'$g' takes the whole 'width' for the reach. That round is 'four' times as big."
        Bug.DOUBLE -> if (t is Task.Ring) "'$g' shares it out by 'reach'. But the outer ropes are 'longer', so they hold more." else "It grew '$g times' along. It also grew '$g times' across."
        Bug.SQUARE -> if ((t as Task.Times).turn) "Only the 'turn' grew, not the reach. '$g' is too many." else "A 'rim' is thread. It grows in 'length' only."
        Bug.RING -> (t as Task.Ring).let { r -> "'$g' is a small round that 'reaches ${r.b - r.c}'. The ropes out here are 'longer' than that." }
        Bug.SWAP -> if ((t as Task.Slice).ask == Task.Ask.COVER) "'$g' is the length of its 'arc': thread, not what it covers." else "'$g' is what it 'covers'. We want to walk along its 'edge'."
        Bug.OTHER -> if (t is Task.Back) "'$g°' is the 'other' piece, the one left behind." else "'$g' belongs to the 'other' piece: ${360 - (t as Task.Slice).a}° of it."
        Bug.ARC -> "'$g' is only the 'arc'. Two straight sides are still to be walked."
        else -> "You said '$g'." } }
private fun because(q: Q, yes: Boolean): String { val a = pretty(q.answer); val s = if (yes) "Yes. " else ""
    return s + when (val t = q.task) { is Task.Round -> "Laid straight, it is a 'box' half the rim long and one 'radius' wide."; is Task.Ring -> "The whole round, less the 'hole'" + (if (t.off > 0) ". It does not matter where the hole sits." else ".")
        is Task.Times -> if (t.turn) "B is just '$a' slices like A, side by side." else if (t.rim) "Rim against rim: '$a times' as 'long'." else "A's straight box fits '$a times' into B's."
        is Task.Slice -> share(t.a).let { (x, y) -> "It is '$x/$y' of a full turn, so it has $x/$y of the ${if (t.ask == Task.Ask.COVER) "'cover'" else "'rim'"}" + if (t.ask == Task.Ask.WHOLE) ", and two straight sides." else "." }
        is Task.Back -> if (t.a == null) "Take the π away: 'reach × reach' is ${t.r * t.r}." else "Its share of the whole 'cover' is its share of the 'turn'."; else -> "" } }
internal fun sums(q: Q): List<String> { val a = q.answer; val n = u(q)
    return when (val t = q.task) { is Task.Round -> listOfNotNull(if (t.width) "${2 * t.r} ÷ 2 = 'reach ${t.r}'" else null, "π × ${t.r} × ${t.r} = '$a ${q.unit}'")
        is Task.Ring -> listOf("π × ${t.b}² = ${t.b * t.b}π", "π × ${t.c}² = ${t.c * t.c}π", "${t.b * t.b}π − ${t.c * t.c}π = '$a ${q.unit}'")
        is Task.Times -> if (!t.turn && !t.rim) listOf("${nice(t.k)} along × ${nice(t.k)} across = '$a times' the cover") else listOf("'$a times'")
        is Task.Slice -> { val (x, y) = share(t.a); val s = "$x/$y"; val whole = pi(2 * t.r).show(); val arc = pi(t.a * 2 * t.r, 360).show(); listOf("${t.a}/360 = $s") + when (t.ask) { Task.Ask.COVER -> listOf("$s of ${pi(t.r * t.r).show()} = '$a ${q.unit}'"); Task.Ask.ARC -> listOf("$s of $whole = '$a $n'"); else -> listOf("'arc': $s of $whole = $arc", "$arc + ${t.r} + ${t.r} = '$a $n'") } }
        is Task.Back -> if (t.a == null) listOf("${t.r * t.r}π = π × r × r", "${t.r} × ${t.r} = ${t.r * t.r}", "r = '${t.r} $n'") else { val (x, y) = share(t.a); listOf("whole: ${t.r * t.r}π", "${pi(t.a * t.r * t.r, 360).show()} of ${t.r * t.r}π = $x/$y", "$x/$y of 360° = '${t.a}°'") }
        else -> emptyList() } }

@Composable
private fun AskNumber(stage: Stage, q: Q, onDone: (Boolean) -> Unit) { var typed by remember(q) { mutableStateOf("") }; var given by remember(q) { mutableStateOf("") }; var phase by remember(q) { mutableStateOf(Phase.ASK) }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val yes = given == q.answer
    val a = when (val t = q.task) { is Task.Slice -> t.a; is Task.Back -> t.a; is Task.Times -> if (t.turn) t.a else null; else -> null }; val sat = remember(q) { if (a != null && q.drawn) stage.sit(a) else null }; val tip = remember(q) { stage.rng.nextFloat() * 360f }
    val say = when (phase) { Phase.ASK -> q.say; Phase.OFF -> meant(q, given); Phase.WHY -> because(q, yes) }; val under = if (phase == Phase.ASK && hints > 0) q.hints[min(hints, q.hints.size) - 1] else if (phase == Phase.ASK && !q.drawn) "'Sketch' it here, if you like." else ""
    Place(say, YARD, under = under, high = 236, lines = if (q.say.length > 82) 3 else 2, pad = { when (phase) {
        Phase.ASK -> Keys(typed, { typed = it }, q.unit, more = if (hints >= q.hints.size) null else ({ Pick("Hint") { hints++ } })) { x -> given = q.heard(x); val ok = given == q.answer; stage.answered(q, given, ok, hints, look = sat?.look, stage = q.stage); if (ok) sounds.good() else sounds.pop(); phase = if (ok) Phase.WHY else Phase.OFF }
        Phase.OFF -> Go("Show why") { phase = Phase.WHY }
        Phase.WHY -> { for (s in sums(q)) Sum(s); Go("Go on") { onDone(yes) } } } }) {
        if (phase == Phase.ASK && !q.drawn) SketchPad({}, Modifier.fillMaxSize().padding(horizontal = 10.dp), color = Hue.deep, tidy = false, says = "Paper to sketch on")
        else FigureScene(stage.still, q, sat ?: Sat(tip, Look.PLAIN, 1f), phase, if (phase == Phase.OFF) q.bug(given) else null) } }

// ---------------------------------------------------------------- how things look

private class Dress(val light: Tone, val dark: Tone, val line: Color)
private fun dress(s: Skin) = when (s) { Skin.FOOD -> Dress(Tone(Color(0xFFF5CF84), Color(0xFFBF8230)), Tone(Color(0xFFE5AE57), Color(0xFFA2661F)), Color(0xFF8A4F12)); Skin.WATER -> Dress(Tone(Color(0xFFB4DDEE), Color(0xFF5E9FBE)), Tone(Color(0xFF8AC4DE), Color(0xFF3F7E9F)), Color(0xFF1D5573)); Skin.GREEN -> Dress(Tone(Color(0xFFB9D98C), Color(0xFF7BA64B)), Tone(Color(0xFF97C267), Color(0xFF56803A)), Color(0xFF355B1C))
    Skin.STEEL -> Dress(Tone(Color(0xFFD9DEE4), Color(0xFF9AA5B1)), Tone(Color(0xFFBCC6D0), Color(0xFF7C8894)), Color(0xFF46525E)); Skin.CLOTH -> Dress(Tone(Color(0xFFF3B9BE), Color(0xFFC97781)), Tone(Color(0xFFE2959E), Color(0xFFAD5561)), Color(0xFF7E2C3A)); Skin.WOOD -> Dress(Tone(Color(0xFFDDB286), Color(0xFFA87848)), Tone(Color(0xFFC49463), Color(0xFF86582D)), Color(0xFF5D3917)); Skin.PAPER -> Dress(Tone(Color(0xFFFCF3D9), Color(0xFFCDB98A)), Tone(Color(0xFFF1E0B4), Color(0xFFB39C62)), Color(0xFF6B582A)) }
/** A round thing, a slice of it or a ring, in the colours of what it is. The rings in its skin are true circles about the middle. */
internal fun DrawScope.thing(p: Pens, c: Offset, lo: Float, hi: Float, start: Float, turn: Float, skin: Skin, alpha: Float = 1f) { val s = dress(skin); val d = p.d; val whole = turn >= 359.9f
    if (whole) { val m = (lo + hi) / 2; drawCircle(s.light.fill.copy(alpha = alpha), m, c, style = Stroke(hi - lo)) } else { p.a.wedge(c, lo, hi, start, turn); drawPath(p.a, s.light.fill.copy(alpha = alpha)) }
    fun arc(r: Float, w: Float, color: Color) { if (r > lo) { if (whole) drawCircle(color, r, c, style = Stroke(w)) else drawArc(color, -start, -turn, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(w)) } }
    val tint = s.dark.fill.copy(alpha = alpha); when (skin) { Skin.FOOD -> arc(hi - 5 * d, 9 * d, tint); Skin.WOOD -> for (i in 1..7) arc(hi * i / 7.6f, 2.2f * d, tint); Skin.WATER -> for (i in 1..3) arc(hi * i / 3.6f, 2 * d, tint); Skin.CLOTH -> arc(hi - 9 * d, 2 * d, tint); Skin.STEEL -> arc(hi - 5 * d, 7 * d, tint); Skin.PAPER -> arc(hi - 6 * d, 4 * d, tint); Skin.GREEN -> {} }
    if (skin == Skin.FOOD || skin == Skin.GREEN) for (i in 0 until 46) { val (k, t) = petal(i, 46); val r = hi * 0.93f * sqrt(k).toFloat(); val a = (t * 360).toFloat(); if (r < lo + 4 * d || !whole && norm((a - start).toDouble()) > turn - 4) continue; val at = c + way(a) * r; if (skin == Skin.FOOD) drawCircle(tint, (2 + i % 3) * d, at) else { drawLine(tint, at, at + Offset(-2 * d, -5 * d), 1.6f * d, StrokeCap.Round); drawLine(tint, at, at + Offset(2 * d, -5 * d), 1.6f * d, StrokeCap.Round) } }
    val line = s.line.copy(alpha = alpha); if (whole) { drawCircle(line, hi, c, style = Stroke(2.6f * d)); if (lo > 0) drawCircle(line, lo, c, style = Stroke(2.6f * d)) } else drawPath(p.a, line, style = Stroke(2.6f * d, join = ROUND_PEN)) }
internal fun tonesOf(skin: Skin): (Int) -> Tone { val s = dress(skin); return { if (it % 2 == 0) s.light else s.dark } }

// ---------------------------------------------------------------- the figure

private class Cam(val c: Offset, val u: Float)
private fun mix(a: Cam, b: Cam, k: Float) = Cam(mix(a.c, b.c, k), mix(a.u, b.u, k))
/** Fits a slice (reach 1, from [start] over [turn] degrees) into a w by h space; [r] is its reach. */
private fun fit(w: Float, h: Float, m: Float, start: Float, turn: Float, r: Float, room: Float): Cam { var x0 = 0f; var x1 = 0f; var y0 = 0f; var y1 = 0f; for (i in 0..48) { val z = way(start + turn * i / 48); x0 = min(x0, z.x); x1 = max(x1, z.x); y0 = min(y0, z.y); y1 = max(y1, z.y) }
    val k = min((w - 2 * m) / (x1 - x0), (h - 2 * m) / (y1 - y0)) * room; return Cam(Offset(w / 2 - (x0 + x1) / 2 * k, h / 2 - (y0 + y1) / 2 * k), k / r) }

@Composable
private fun BoxWithConstraintsScope.FigureScene(still: Boolean, q: Q, sat: Sat, phase: Phase, bug: String?) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val t = q.task; val skin = q.noun?.skin ?: Skin.PAPER; val leaves = remember(w, h) { palm(w, h, d) }
    val run by rememberRun(if (phase == Phase.WHY) "why" else null, still, 2400); val off by rememberRun(bug, still, 600); val ropes = remember(q) { (t as? Task.Round)?.let { Unrolled(0.0, it.r.toDouble(), 0.0, 360.0, 6) } }
    Canvas(Modifier.fillMaxSize().testTag("figure").semantics { contentDescription = spoken(q) }) { drawPath(leaves, SHADE); val pad = 38 * d
        when (t) {
            is Task.Round -> { val r = t.r.toFloat(); val big = fit(w, h, 26 * d, 0f, 360f, r, sat.room); val ru = min((w - 64 * d) / PI.toFloat(), (h - 62 * d) / 3.15f); val low = Cam(Offset(w / 2, 20 * d + ru), ru / r); val cam = if (bug == Bug.WIDTH) mix(big, Cam(big.c, big.u / 2), ease(off)) else mix(big, low, ease(part(run, 0f, 0.2f)))
                val box = Box2(Offset((w - PI.toFloat() * ru) / 2, 20 * d + 2 * ru + 18 * d), true)
                if (bug == Bug.WIDTH) { drawCircle(Hue.deep.copy(alpha = 0.14f * off), 2 * r * cam.u, cam.c); drawCircle(Hue.deep, 2 * r * cam.u, cam.c, style = Stroke(2.4f * d, pathEffect = pens.long)) }
                if (run < 0.24f) thing(pens, cam.c, 0f, r * cam.u, 0f, 360f, skin) else { drawCircle(Hue.ink.copy(alpha = 0.35f), r * cam.u, cam.c, style = Stroke(1.6f * d, pathEffect = pens.fine)); unroll(pens, ropes!!, cam.c, box, cam.u, part(run, 0.24f, 0.95f), tones = tonesOf(skin)) }
                if (bug == Bug.RIM) drawCircle(Hue.rim, r * cam.u, cam.c, style = Stroke((3 + 4 * off) * d))
                if (run < 0.24f) { val e = way(sat.start) * (r * cam.u); if (t.width) { drawLine(Hue.reach, cam.c - e, cam.c + e, 3 * d, StrokeCap.Round); plate(set, "${2 * t.r} ${u(q)}", cam.c + Offset(0f, if (abs(e.y) < abs(e.x)) -17 * d else 0f), Hue.reach, d, 18f) } else { drawLine(Hue.reach, cam.c, cam.c + e, 3 * d, StrokeCap.Round); drawCircle(Hue.reach, 4.5f * d, cam.c); plate(set, "${t.r} ${u(q)}", cam.c + e * 0.55f, Hue.reach, d, 18f) } }
                if (run > 0.95f) { val lo = box.corner; val lw = PI.toFloat() * ru; drawLine(Hue.rim, lo, lo + Offset(lw, 0f), 4 * d); drawLine(Hue.rim, lo + Offset(0f, ru), lo + Offset(lw, ru), 4 * d); plate(set, "half the rim: ${pi(t.r).show()}", lo + Offset(lw / 2, 0f), Hue.rim, d, 15f); plate(set, "${t.r}", lo + Offset(0f, ru / 2), Hue.reach, d, 17f) } }
            is Task.Slice, is Task.Back -> { val r = (if (t is Task.Slice) t.r else (t as Task.Back).r).toFloat(); val a = if (t is Task.Slice) t.a else (t as Task.Back).a; if (a == null) { whole(pens, set, q, sat, w, h, d, r, skin, phase) ; return@Canvas }
                val rest = phase == Phase.WHY || bug == Bug.OTHER; val k = if (phase == Phase.WHY) ease(part(run, 0f, 0.3f)) else if (bug == Bug.OTHER) ease(off) else 0f; val cam = mix(fit(w, h, pad, sat.start, a.toFloat(), r, sat.room), fit(w, h, pad, 0f, 360f, r, 1f), k); val c = cam.c; val hi = r * cam.u; val find = t is Task.Back
                if (rest) { drawCircle(Color.White.copy(alpha = 0.55f * k), hi, c); drawCircle(Hue.ink.copy(alpha = 0.45f * k), hi, c, style = Stroke(1.8f * d, pathEffect = pens.fine)) }
                if (bug == Bug.OTHER) { pens.b.wedge(c, 0f, hi, sat.start + a, 360f - a); drawPath(pens.b, Hue.deep.copy(alpha = 0.22f * k)); drawPath(pens.b, Hue.deep.copy(alpha = k), style = Stroke(2.4f * d, pathEffect = pens.long)) }
                thing(pens, c, 0f, hi, sat.start, a.toFloat(), skin)
                if (phase == Phase.WHY) { val g = gcd(a, 360); val n = 360 / g; for (i in 0 until n) if (part(run, 0.3f, 0.8f) * n >= i) { val z = way(sat.start + i * g); drawLine((if (i * g <= a) Hue.ink else Hue.ink.copy(alpha = 0.45f)), c, c + z * hi, 1.8f * d) } }
                val ask = (t as? Task.Slice)?.ask; val lit = phase == Phase.WHY || bug != null; val from = c - Offset(hi, hi); val box = Size(2 * hi, 2 * hi)
                if (ask != null && ask != Task.Ask.COVER || bug == Bug.SWAP) if (ask != Task.Ask.COVER && bug == Bug.SWAP) { pens.b.wedge(c, 0f, hi, sat.start, a.toFloat()); drawPath(pens.b, Hue.cover.copy(alpha = 0.35f * off)) } else drawArc(Hue.rim, -sat.start, -a.toFloat(), false, from, box, style = Stroke((if (lit) 7 else 5) * d, cap = StrokeCap.Round))
                if (ask == Task.Ask.WHOLE && bug == null || bug == Bug.ARC) { val e = if (bug == Bug.ARC) pens.fine else null; for (z in listOf(sat.start, sat.start + a)) drawLine(Hue.rim, c, c + way(z) * hi, 5 * d, StrokeCap.Round, e) }
                val mid = way(sat.start + a / 2f); val n = way(sat.start - 90f); plate(set, "${r.toInt()} ${u2(q)}", c + way(sat.start) * (hi * 0.55f) + n * (if (a > 330) 0f else 16 * d), Hue.reach, d, 17f)
                val word = if (find) (if (phase == Phase.WHY) "$a°" else "?°") else "$a°"; plate(set, word, c + mid * (if (a > 180) 26 * d else min(hi * 0.42f, 20 * d / sin(max(a / 2f, 12f) * PI / 180).toFloat())), Hue.deep, d, 16f)
                if (find) plate(set, "${pi(a * r.toInt() * r.toInt(), 360).show()} ${u2(q)}²", c + mid * (hi * 0.74f), Hue.cover, d, 16f) }
            is Task.Ring -> { val b = t.b.toFloat(); val cc = t.c.toFloat(); val cam = fit(w, h, 26 * d, 0f, 360f, b, sat.room); val hi = b * cam.u; val lo = cc * cam.u; val aside = way(sat.start) * ((b - cc) * t.off.toFloat() * cam.u * (1 - ease(part(run, 0f, 0.35f)))); val hole = cam.c + aside
                plateRound(pens, cam.c, hi, hole, lo, skin); if (phase == Phase.WHY) { val out = ease(part(run, 0.4f, 0.8f)); drawCircle(Color.White.copy(alpha = 0.7f * out), lo, hole); drawCircle(Hue.cover, lo, hole, style = Stroke(2.6f * d, pathEffect = pens.long)); plate(set, "− ${t.c * t.c}π", hole, Hue.cover, d, 17f); plate(set, "${t.b * t.b}π", cam.c + way(sat.start + 140f) * hi, Hue.cover, d, 17f) }
                if (bug == Bug.RING) { drawCircle(Hue.deep.copy(alpha = 0.2f * off), hi - lo, cam.c); drawCircle(Hue.deep, hi - lo, cam.c, style = Stroke(2.6f * d, pathEffect = pens.long)) }; if (bug == Bug.RIM) { drawCircle(Hue.rim, hi, cam.c, style = Stroke(6 * d)); drawCircle(Hue.rim, lo, hole, style = Stroke(6 * d)) }
                if (phase != Phase.WHY) { val e = way(sat.start + 180f + 25f); val f = way(sat.start + 65f); if (t.widths) { drawLine(Hue.reach, cam.c - e * hi, cam.c + e * hi, 2.6f * d, StrokeCap.Round); drawLine(Hue.reach, hole - f * lo, hole + f * lo, 2.6f * d, StrokeCap.Round); plate(set, "${2 * t.b}", cam.c + e * (hi * 0.82f), Hue.reach, d, 16f); plate(set, "${2 * t.c}", if (lo < 24 * d) hole + f * (lo + 15 * d) else hole + f * (lo * 0.5f), Hue.reach, d, 16f) }
                    else { drawLine(Hue.reach, cam.c, cam.c + e * hi, 2.6f * d, StrokeCap.Round); drawLine(Hue.reach, hole, hole + f * lo, 2.6f * d, StrokeCap.Round); drawCircle(Hue.reach, 4 * d, cam.c); if (t.off > 0) drawCircle(Hue.reach, 3.4f * d, hole); plate(set, "${t.b}", cam.c + e * (hi * 0.80f), Hue.reach, d, 16f); plate(set, "${t.c}", if (lo < 30 * d) hole + f * (lo + 15 * d) else hole + f * (lo * 0.62f), Hue.reach, d, 16f) } } }
            is Task.Times -> times(pens, set, t, sat, skin, w, h, d, run, phase)
            else -> {} } } }
private fun u2(q: Q) = q.noun?.unit ?: u(q)

/** A whole round with its cover told and its reach asked. */
private fun DrawScope.whole(p: Pens, set: GeoSetter, q: Q, sat: Sat, w: Float, h: Float, d: Float, r: Float, skin: Skin, phase: Phase) { val cam = fit(w, h, 26 * d, 0f, 360f, r, sat.room); val hi = r * cam.u; thing(p, cam.c, 0f, hi, 0f, 360f, skin); val e = way(sat.start) * hi
    if (phase == Phase.WHY) { val s = hi; val a = cam.c + Offset(0f, -s); drawRect(Hue.deep.copy(alpha = 0.16f), a, Size(s, s)); drawRect(Hue.deep, a, Size(s, s), style = Stroke(2.4f * d, pathEffect = p.long)); plate(set, "r × r", a + Offset(s / 2, s / 2), Hue.deep, d, 16f) }
    drawLine(Hue.reach, cam.c, cam.c + e, 3 * d, StrokeCap.Round); drawCircle(Hue.reach, 4.5f * d, cam.c); plate(set, if (phase == Phase.WHY) "${r.toInt()} ${u2(q)}" else "?", cam.c + e * 0.6f, Hue.reach, d, 18f); plate(set, "${pi((r * r).toInt()).show()} ${u2(q)}²", cam.c - e * 0.5f, Hue.cover, d, 17f) }
/** A round with a hole anywhere in it. */
internal fun DrawScope.plateRound(p: Pens, c: Offset, hi: Float, hole: Offset, lo: Float, skin: Skin) { val s = dress(skin); p.b.rewind(); p.b.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd; p.b.addOval(androidx.compose.ui.geometry.Rect(c, hi)); p.b.addOval(androidx.compose.ui.geometry.Rect(hole, lo)); drawPath(p.b, s.light.fill)
    if (skin == Skin.GREEN) { drawCircle(Color(0xFF9CCBE0), lo, hole); drawCircle(Color.White.copy(alpha = 0.4f), lo * 0.6f, hole, style = Stroke(2 * p.d)) }
    drawCircle(s.dark.fill, hi - 4 * p.d, c, style = Stroke(6 * p.d)); if ((c - hole).getDistance() < 1f) for (i in 1..3) drawCircle(s.dark.fill.copy(alpha = 0.6f), lo + (hi - lo) * i / 4f, c, style = Stroke(1.5f * p.d)); drawCircle(s.line, hi, c, style = Stroke(2.6f * p.d)); drawCircle(s.line, lo, hole, style = Stroke(2.6f * p.d)); p.b.fillType = androidx.compose.ui.graphics.PathFillType.NonZero }

private fun DrawScope.times(p: Pens, set: GeoSetter, t: Task.Times, sat: Sat, skin: Skin, w: Float, h: Float, d: Float, run: Float, phase: Phase) { val k = t.k.toFloat(); val g = 26 * d
    if (t.turn) { // Two slices of one round, one beside the other; then A is laid into B again and again.
        val r = min((w - 3 * g) / 4f, (h - 2 * g) / 2f) * 0.98f; val ca = Offset(w * 0.25f, h / 2); val cb = Offset(w * 0.75f, h / 2); val b = t.a * k; for ((c, a, n) in listOf(Triple(ca, t.a.toFloat(), "A"), Triple(cb, b, "B"))) { drawCircle(Color.White.copy(alpha = 0.45f), r, c); drawCircle(Hue.ink.copy(alpha = 0.3f), r, c, style = Stroke(1.5f * d, pathEffect = p.fine)); thing(p, c, 0f, r, sat.start, a, skin); if (t.rim) drawArc(Hue.rim, -sat.start, -a, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(6 * d)); plate(set, n, c + Offset(0f, r + 14 * d), Hue.ink, d, 18f) }
        if (phase == Phase.WHY) { val n = kotlin.math.ceil(k.toDouble() - 1e-6).toInt(); for (i in 0 until n) if (part(run, 0.1f, 0.8f) * n >= i) { val z = sat.start + i * t.a; p.a.wedge(cb, 0f, r * 0.98f, z, min(t.a.toFloat(), b - i * t.a)); drawPath(p.a, Hue.deep.copy(alpha = if (i % 2 == 0) 0.26f else 0.10f)); drawPath(p.a, Hue.deep, style = Stroke(2.4f * d)) } }; return }
    if (phase != Phase.WHY) { val r = min((w - 3 * g) / (2 * (1 + k)), (h - 2 * g) / (2 * k)); val x0 = (w - 2 * r * (1 + k) - g) / 2; val y = h / 2 - 6 * d; for ((c, z, n) in listOf(Triple(Offset(x0 + r, y), r, "A"), Triple(Offset(x0 + 2 * r + g + r * k, y), r * k, "B"))) { thing(p, c, 0f, z, 0f, 360f, skin); if (t.rim) drawCircle(Hue.rim, z, c, style = Stroke(5 * d)); drawLine(Hue.reach, c, c + way(sat.start) * z, 2.6f * d, StrokeCap.Round); plate(set, n, c + Offset(0f, z + 13 * d), Hue.ink, d, 18f) }; return }
    if (t.rim) { // Both rims pulled straight.
        val long = w - 2 * g; val e = ease(part(run, 0.1f, 0.8f)); for ((i, z) in listOf(1 / k, 1f).withIndex()) { val y = h * (0.36f + 0.26f * i); drawLine(Hue.rim, Offset(g, y), Offset(g + long * z * e, y), 7 * d, StrokeCap.Round); plate(set, if (i == 0) "rim of A" else "rim of B", Offset(g, y - 24 * d), Hue.rim, d, 15f, side = 1); if (i == 1) { var j = 1; while (j < k) { drawLine(Hue.ink, Offset(g + long * j / k, y - 12 * d), Offset(g + long * j / k, y + 12 * d), 2.4f * d); j++ } } }; return }
    // The box of A, laid into the box of B.
    val lw = min(w - 2 * g, (h - 3 * g) * PI.toFloat()); val lh = lw / PI.toFloat(); val o = Offset((w - lw) / 2, (h - lh) / 2 + 8 * d); drawRect(Color.White.copy(alpha = 0.7f), o, Size(lw, lh)); val sw = lw / k; val sh = lh / k; val n = kotlin.math.ceil(k.toDouble() - 1e-6).toInt(); val s = tonesOf(skin); var q = 0
    for (j in 0 until n) for (i in 0 until n) { if (part(run, 0.05f, 0.85f) * n * n >= q++) { val z = Size(min(sw, lw - i * sw), min(sh, lh - j * sh)); val a = o + Offset(i * sw, j * sh); drawRect(s(i + j).fill, a, z); drawRect(s(0).edge, a, z, style = Stroke(2 * d)) } }
    drawRect(Hue.ink, o, Size(lw, lh), style = Stroke(3 * d)); plate(set, "A", o + Offset(sw / 2, sh / 2), Hue.ink, d, 17f); plate(set, "box of B", o + Offset(lw / 2, -2 * d), Hue.ink, d, 15f) }

private fun spoken(q: Q): String { val n = q.noun?.name ?: "a round"; return when (val t = q.task) { is Task.Round -> "$n, " + if (t.width) "${2 * t.r} across." else "${t.r} from its middle to its rim."; is Task.Slice -> "$n: a slice that reaches ${t.r} and opens ${t.a} degrees."; is Task.Back -> if (t.a == null) "$n that covers ${pi(t.r * t.r).show()}." else "$n: a slice that reaches ${t.r} and covers ${pi(t.a * t.r * t.r, 360).show()}."
    is Task.Ring -> "$n. The whole reaches ${t.b}, the hole ${t.c}" + if (t.off > 0) ", and the hole is not in the middle." else "."; is Task.Times -> if (t.turn) "Two slices of one round. B opens ${nice(t.k)} times as wide as A." else "Two rounds. B reaches ${nice(t.k)} times as far as A."; else -> "" } }

// ---------------------------------------------------------------- which is more

/** What the big one costs against what it holds, both in times the small one. */
internal fun priced(t: Task.More): String { val (a, b) = t.prices!!; val holds = "'${nice(t.big * t.big / (t.w * t.w).toDouble())} times' as much"; val costs = "'${nice(b / a.toDouble())} times' as much"; return if (t.big * t.big * a > t.w * t.w * b) "The big one costs $costs, but holds $holds." else "The big one holds $holds, but costs $costs." }
@Composable
private fun AskMore(stage: Stage, q: Q, t: Task.More, onDone: (Boolean) -> Unit) { var given by remember(q) { mutableStateOf("") }; var hints by remember(q) { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val yes = given == q.answer; val p = t.prices
    fun choose(x: String) { if (given.isNotEmpty()) return; given = x; stage.answered(q, x, hints = hints, guess = 0.5, stage = q.stage); if (x == q.answer) sounds.good() else sounds.pop() }
    val say = if (given.isEmpty()) q.say else if (p != null) (if (yes) "Yes. " else "") + priced(t) else if (yes) (if (q.answer == "B") "Yes. The 'wide' one holds more: it grows along and across." else "Yes. The small ones hold 'more' here.") else if (q.answer == "B") "Laid in a row the small ones reach 'far'. But the big one is also 'taller'." else "The big one is 'wide', but look how much the small ones 'fill'."
    Place(say, YARD, under = if (given.isEmpty() && hints > 0) q.hints[hints - 1] else "", high = if (given.isEmpty()) 76 else 150, lines = 3, pad = {
        if (given.isEmpty()) Reach { Pick(if (p == null) "The ${t.n} small" else "The small one") { choose("A") }; Pick("The big one") { choose("B") }; if (hints < q.hints.size) Pick("Hint") { hints++ } }
        else { if (p == null) { Sum("${t.n} × ${t.w} × ${t.w} = '${t.n * t.w * t.w}'"); Sum("${t.big} × ${t.big} = '${t.big * t.big}'") } else { Sum("${t.w} × ${t.w} ÷ ${p.first} = '${nice(t.w * t.w / p.first.toDouble())}' for ₹1"); Sum("${t.big} × ${t.big} ÷ ${p.second} = '${nice(t.big * t.big / p.second.toDouble())}' for ₹1") }; Go("Go on") { onDone(yes) } } }) {
        val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val pens = rememberPens(); val set = rememberGeo(); val leaves = remember(w, h) { palm(w, h, d) }; val gap = 8 * d; val u = min((w - 36 * d - gap * (t.n - 1)) / maxOf(t.n * t.w, t.big), (h - 76 * d) / (t.w + t.big)); val show = given.isNotEmpty() || !t.told; val ya = 26 * d + t.w * u / 2; val yb = h - 22 * d - t.big * u / 2; val run by rememberRun(given.ifEmpty { null }, stage.still, 900)
        Canvas(Modifier.fillMaxSize().testTag("rounds").semantics { contentDescription = "${t.n} small, ${t.w} wide each, and one ${t.big} wide." }.finger(onDown = { given.isEmpty() && show }, onUp = { at, tapped -> if (tapped) choose(if (at.y < (ya + t.w * u / 2 + yb - t.big * u / 2) / 2) "A" else "B") })) { drawPath(leaves, SHADE)
            if (!show) { // Told in numbers alone.
                for ((i, s) in listOf((if (t.n > 1) "${t.n} × " else "") + "${t.w} cm" + (p?.let { "  ₹${it.first}" } ?: ""), "${t.big} cm" + (p?.let { "  ₹${it.second}" } ?: "")).withIndex()) { val y = h * (0.3f + 0.38f * i); plate(set, s, Offset(w / 2, y), Hue.cover, d, 30f) }; return@Canvas }
            val x0 = w / 2 - (t.n * t.w * u + gap * (t.n - 1)) / 2; val sq = Hue.deep.copy(alpha = ease(run))
            for (i in 0 until t.n) { val c = Offset(x0 + (i + 0.5f) * t.w * u + i * gap, ya); thing(pens, c, 0f, t.w * u / 2, 0f, 360f, Skin.FOOD); if (run > 0) drawRect(sq, c - Offset(t.w * u / 2, t.w * u / 2), Size(t.w * u, t.w * u), style = Stroke(2.2f * d)) }
            val c = Offset(w / 2, yb); thing(pens, c, 0f, t.big * u / 2, 0f, 360f, Skin.FOOD); if (run > 0) drawRect(sq, c - Offset(t.big * u / 2, t.big * u / 2), Size(t.big * u, t.big * u), style = Stroke(2.2f * d))
            plate(set, "${t.w} cm" + (p?.let { "  ₹${it.first}" } ?: ""), Offset(w / 2, ya + t.w * u / 2 + 10 * d), Hue.reach, d, 16f); plate(set, "${t.big} cm" + (p?.let { "  ₹${it.second}" } ?: ""), c + Offset(0f, 0f), Hue.reach, d, 17f) } } }
