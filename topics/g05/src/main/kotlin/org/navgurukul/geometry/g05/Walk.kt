package org.navgurukul.geometry.g05

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/** Two friends leave a road that runs from left to right: the first track reads [t1], the second [t2]. Their rope is held square to the first track. */
internal class Walk(val t1: Int, val d: Int) { val t2 = t1 + d; val c1 = t1; val c2 = 180 - t2
    val meet = meeting(t1.toDouble(), t2.toDouble())
    val start = max(0.0, 40 * cos(t1 * RAD))
    /** The rope after the first friend has gone [far] metres. */
    fun rope(far: Double) = 40 * sin(t1 * RAD) - (far - 40 * cos(t1 * RAD)) * tan(d * RAD)
    /** How far the second friend is along the other track by then. */
    fun other(far: Double) = (far - 40 * cos(t1 * RAD)) / cos(d * RAD)
    val truth = if (d == 0) Where.NEVER else if (d < 0) Where.BACK else if (d > 15) Where.SOON else Where.FAR
    /** Where the walk ends: at the meeting, or when enough has been seen. */
    val end = if (d > 0) meet!!.out else if (d == 0) 600.0 else 200.0
    val every = if (truth == Where.SOON) 10 else 50
}
internal enum class Where(val words: String) { SOON("Ahead, soon"), FAR("Ahead, far off"), BACK("Behind them"), NEVER("Never") }
internal class WalkSeen(val beat: String, val walk: Walk, val a: Offset, val b: Offset, val road: Offset, /** What turns the second track, while it can be turned. */ val knob: Offset, val tilt: Double)
private enum class Pace { SET, BET, WALK, SEEN, SLIDE, SLID }

/**
 * Way 2: two friends walk into the mist with a rope between them. Two corners at the road say what the rope will do.
 * Who comes back stronger starts with the question turned round: lay the second track so that the rope never changes, then send the two out to see.
 */
@Composable
internal fun MistWalk(stage: Stage) { val rng = stage.rng; val who = remember { stage.scene().who }; val mate = remember { World.NAMES.filter { it != who }.random(rng) }; val build = stage.depth >= 2
    val walks = remember { fun t() = if (rng.nextBoolean()) rng.nextInt(62, 80) else rng.nextInt(100, 116)
        val second = if (rng.nextBoolean()) Walk(t(), rng.nextInt(24, 31)) else Walk(t(), -rng.nextInt(5, 9)); if (build) listOf(Walk(t(), rng.nextInt(6, 13) * if (rng.nextBoolean()) 1 else -1), second, Walk(t(), listOf(-4, -3, 0, 3, 4).random(rng))) else listOf(Walk(t(), rng.nextInt(5, 8)), second, Walk(t(), 0), Walk(t(), listOf(-4, -3, 0, 3, 4).random(rng))) }
    var i by remember { mutableIntStateOf(0) }; val mine = build && i == 0; /** How far the learner has turned the second track, anticlockwise. */ var turned by remember(i) { mutableIntStateOf(0) }; /** How the two lay when they were last sent out. */ var sent by remember(i) { mutableIntStateOf(walks[i].d) }; var goes by remember(i) { mutableIntStateOf(0) }
    val w = remember(i, turned) { walks[i].let { if (turned == 0) it else Walk(it.t1, it.d + turned) } }; val tilt = remember(i) { stage.bearing(w.t1.toDouble(), w.t2.toDouble(), 13.0) - 90 }; var pace by remember(i) { mutableStateOf(if (mine) Pace.SET else Pace.BET) }; var bet by remember(i) { mutableStateOf<Where?>(null) }
    var far by remember(i) { mutableDoubleStateOf(w.start) }; var speed by remember { mutableDoubleStateOf(0.0) }; var held by remember { mutableStateOf(false) }; val back = rememberEase(0.0, stage.still, i); val slide = rememberEase(1.0, stage.still, i); val auto = rememberEase(0.0, stage.still, i); var autoFrom by remember(i) { mutableStateOf<Double?>(null) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val awake = rememberAwake(); remember(i) { stage.asked(); 0 }
    fun ended() { if (pace != Pace.WALK) return; speed = 0.0; far = w.end; autoFrom = null; pace = Pace.SEEN; buzz(); if (w.d > 0) sounds.thud() else if (w.d == 0) sounds.good(); if (w.d < 0) back.walk(1.0, 1900) }
    fun go(to: Double) { val old = far; far = to.coerceIn(w.start, w.end); if ((old / w.every).toInt() != (far / w.every).toInt()) sounds.note(392.0 + 3 * w.rope(far), 90); if (far >= w.end - 1e-6) ended() }
    val t = rememberFrames(!stage.still, awake) { dt -> val from = autoFrom; if (pace == Pace.WALK && !held) { if (from != null) go(from + auto.at) else if (abs(speed) > 1) { go(far + speed * dt); speed *= exp(-2.6 * dt) } } }
    fun turnTo(d: Int) { val to = d.coerceIn(-14, 14) - walks[i].d; if (to != turned) { turned = to; sounds.pop() } }
    fun off() { if (goes++ == 0) { val q = TurnToFit(Place.AL, w.c1, Place.BL, walks[i].c2, true); stage.answered(q, q.say(turned), w.d == 0, guess = 0.05, look = lookOf(tilt, w.t1.toDouble(), w.t2.toDouble(), marked = false), stage = 2, turned = 0.0) }; sent = w.d; far = w.start; pace = Pace.WALK }
    /** The pair that never met, for the Rule Book: at first it came third, later the learner laid it. */
    val level = if (build) Walk(walks[0].t1, 0) else walks[2]
    val sum = w.c1 + w.c2; val m = w.meet; val last = i == walks.lastIndex; val slower = (10 * tan(abs(w.d) * RAD)).let { if (it < 2) "${(it * 10).roundToInt() / 10.0}".removeSuffix(".0") else "${it.roundToInt()}" }
    val say = when (pace) { Pace.SET -> "Turn $mate's track, so that their rope will 'never' change." to if (goes == 0) "$who and $mate hold it tight as they walk." else if (sent > 0) "With ${180 - sent}° they meet ahead: make it more." else "With ${180 - sent}° they meet behind: make it less."
        Pace.BET -> if (i == 0) "$who and $mate walk into the mist, with a rope held tight between them." to "Will their tracks 'ever' meet?" else if (last) "The last pair: will these tracks 'ever' meet?" to "No walk this time: use the two corners." else "Will these two tracks 'ever' meet?" to "Look at the two corners by the road."
        Pace.WALK -> "Push the mist up, and watch the rope." to if (far < 60) null else "Now it is '${w.rope(far).roundToInt()} m' long."
        Pace.SEEN -> if (w.d > 0) "They meet after '${metres(m!!.out)}': the rope lost $slower m in every 10." to "The corners make less than 180°." else if (w.d < 0) "The rope only grew: the tracks meet 'behind' them, ${metres(m!!.out)} back." to "The corners make more than 180°." else "600 m, and the rope is still '${w.rope(0.0).roundToInt()} m'. Will it ever run out?" to null
        Pace.SLIDE -> if (last) "Check without walking: slide $mate's corner along the road." to "Lay it beside $who's." else "Be sure without walking: slide $mate's corner along the road." to "Lay it beside $who's."
        Pace.SLID -> if (w.d == 0) "Side by side they make a 'straight line', so the tracks 'never' meet." to if (build) "Corners like these are 'co-interior'." else "Neither one leans towards the other." else if (w.d > 0) "A gap of '${w.d}°' is left, so the tracks lean together and meet ahead." to "${metres(m!!.out)} ahead, at a corner of ${w.d}°." else "They overlap by '${-w.d}°', so the tracks lean apart and meet behind." to "${metres(m!!.out)} back, at a corner of ${-w.d}°." }
    val lifted = rememberEase(0.0, stage.still); androidx.compose.runtime.LaunchedEffect(pace) { lifted.walk(if (pace == Pace.SEEN) 1.0 else 0.0, 900) }
    Vale(say.first, say.second, foot = 114.dp, fog = { 1 - lifted.f }, pad = { when (pace) {
        Pace.SET -> { if (goes > 0) Sum("${w.c1}° + ${w.c2}° = $sum°"); Row2 { Card("↺ 1°", says = "Turn the track of $mate 1 degree left") { turnTo(w.d + 1) }; Go("Let them walk", w.d != sent) { off() }; Card("1° ↻", says = "Turn the track of $mate 1 degree right") { turnTo(w.d - 1) } } }
        Pace.BET -> { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { for (pair in Where.entries.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (x in pair) Card(x.words, Modifier.weight(1f), bet == x) { bet = x; sounds.pop() } } }
            Go("That is my bet", bet != null) { val q = EverMeet(Place.AL, w.c1, Place.BL, w.c2, 88, 88, tilt); val side = { x: Where -> when (x) { Where.NEVER -> 0; Where.BACK -> -1; else -> 1 } }; val right = side(bet!!) == side(w.truth)
                stage.answered(q, if (right) q.answer else if (bet == Where.NEVER) EverMeet.NEVER else if (w.d == 0) EverMeet.MEET else "meet, on the other side", right, guess = 0.33, look = lookOf(tilt, w.t1.toDouble(), w.t2.toDouble(), marked = false), stage = 2, turned = 0.0); pace = if (last) Pace.SLIDE else Pace.WALK } }
        Pace.WALK -> Card("Walk on") { autoFrom = null; speed = 0.0; val by = if (w.truth == Where.SOON) 20.0 else if (far < 149) 50.0 else max(150.0, w.end / 5); if (stage.still) go(far + by) else { auto.set(0.0); autoFrom = far; auto.walk(by, 700) { autoFrom = null; if (far >= w.end - 1) ended() } } }
        Pace.SEEN -> { Sum("${w.c1}° + ${w.c2}° = $sum°"); if (w.d == 0) Go("How to be sure?") { pace = Pace.SLIDE; far = w.start } else if (mine) Go("Turn it again", !back.busy) { back.set(0.0); far = w.start; pace = Pace.SET } else Go("Next pair", !back.busy) { i++ } }
        Pace.SLIDE -> Card("Slide it") { slide.walk(0.0, 900) { if (pace == Pace.SLIDE) { pace = Pace.SLID; buzz(); sounds.good() } } }
        Pace.SLID -> { Sum("${w.c1}° + ${w.c2}° = $sum°"); if (last) Go("Keep this") { stage.done(Keepsake("Two lines cross a road. If the two inside corners on one side make a 'straight line' together, the lines never meet.", "∠1 + ∠2 = 180° ⇔ a ∥ b", "${level.c1}° + ${level.c2}° = 180°: the rope stayed ${level.rope(0.0).roundToInt()} m for 600 m.")) } else Go("Next pair") { i++ } } } }) { bw, h -> val den = LocalDensity.current; val u = den.density * min(1f, h.value / 340); val size = with(den) { Size(bw.toPx(), h.toPx()) }
        val b = tilt; val p1 = P.polar(-20.0, b); val p2 = P.polar(20.0, b);
        fun one(d: Double) = p1 + P.polar(d, b + w.t1)
        fun two(d: Double) = p2 + P.polar(w.other(d), b + w.t2)
        /** While the track is being turned the land lies still, as if the two already ran side by side. */
        val calm = remember(i, size) { val c = 40 * cos(w.t1 * RAD); View.of(listOf(p1, p2, p1 + P.polar(68.0, b + w.t1), p2 + P.polar(68 - c, b + w.t1), P.polar(-12.0, b - 90).let { it * -1.0 }), size, 44 * u) }
        fun view(): View { if (pace == Pace.SET) return calm; val d = max(far, 58.0) + 6 + 0.06 * far; val ahead = View.of(listOf(p1, p2, one(d), two(min(d, w.meet?.takeIf { w.d > 0 }?.out ?: d)), P.polar(-12.0, b - 90).let { it * -1.0 }), size, 44 * u); val z = back.f; if (z <= 0f || m == null) return ahead; val real = p1 + P.polar(-m.out, b + w.t1); return View.fly(ahead, View.of(listOf(p1, p2, real, real + (real - p1) * 0.1), size, 44 * u), z) }
        val puffs = remember(u) { Puffs(u) }; val plot = view().plot(size); val a1 = plot.at(p1); val a2 = plot.at(p2); val roadD = ray(b)
        val knob = a2 + ray(b + w.t2) * (104 * u); var grab by remember { mutableDoubleStateOf(0.0) }
        Box(Modifier.fillMaxSize().testTag("scene").wakes(awake).semantics { shows(WalkSeen(pace.name, w, a1, a2, roadD, knob, b)); if (pace == Pace.SET) contentDescription = "The corners by the road are ${w.c1} degrees and ${w.c2} degrees."; if (pace == Pace.WALK) contentDescription = "The friends have gone ${far.roundToInt()} metres. The rope is ${w.rope(far).roundToInt()} metres long." }.finger({ at -> val ok = pace == Pace.WALK || pace == Pace.SET && (at - knob).getDistance() < 80 * u || pace == Pace.SLIDE && (at - mix(a1, a2, slide.f)).getDistance() < 95 * u; if (ok) { held = true; speed = 0.0; autoFrom = null; if (pace == Pace.SET) grab = w.t2 - step(b, dirOf(at - a2)) }; ok },
            { at, by -> val k = view().k; if (pace == Pace.SET) turnTo((step(w.t1.toDouble(), norm(step(b, dirOf(at - a2)) + grab))).roundToInt()); if (pace == Pace.WALK) { val v = -by.y / k * 1.15; go(far + v); speed = 0.6 * speed + 0.4 * v * 60 } else if (pace == Pace.SLIDE) { val x = (slide.goal + (by dot roadD) / (a2 - a1).getDistance()).coerceIn(0.0, 1.0); slide.set(x); if (x < 0.02) { slide.set(0.0); pace = Pace.SLID; buzz(); sounds.good() } } }, { _, _ -> held = false; if (stage.still) speed = 0.0 })) {
            Canvas(Modifier.fillMaxSize()) { val v = view(); val pl = v.plot(size); val c1 = pl.at(p1); val c2 = pl.at(p2); val near = ((v.k / u - 1.0f) / 1.2f).coerceIn(0f, 1f); val thin = 0.55f + 0.45f * near; val f1 = pl.at(one(far)); val f2 = pl.at(two(far)); val gone = far > w.start + 1
                val top = min(f1.y, f2.y); val fanR = 36 * u * (0.6f + 0.4f * near)
                if (pace < Pace.SLIDE || pace == Pace.SLIDE) { fan(c1, b, w.c1.toDouble(), fanR, 0, u); if (pace != Pace.SLIDE) fan(c2, b + w.t2, w.c2.toDouble(), fanR, 1, u) } else fan(c1, b, w.c1.toDouble(), 46 * u, 0, u)
                lane(Skin.TRACKS, c1, b + w.t1, u, thin = thin); lane(Skin.TRACKS, c2, b + w.t2, u, thin = thin); crossing(Skin.TRACKS, c1, b, u, thin)
                // The ropes they held on the way stay on the ground.
                if (pace == Pace.WALK || pace == Pace.SEEN) { var s = w.every; var tag = -1f; while (s < far - 1) { if (s > w.start) { val x = pl.at(one(s.toDouble())); val y = pl.at(two(s.toDouble())); drawLine(Dawn.brass.copy(alpha = 0.85f), x, y, 2.6f * u, StrokeCap.Round); if ((tag < 0 || abs(x.y - tag) > 25 * u) && abs(x.y - f1.y) > 25 * u && (x - c1).getDistance() > 46 * u && x.y > 14 * u) { tag = x.y; val at = (if (x.x < y.x) x else y); plate(set, "${w.rope(s.toDouble()).roundToInt()} m", at - Offset(30 * u, 0f), 15f) } }; s += w.every } }
                // Mist ahead of them, and behind the road until it is lifted.
                run { val clear = lifted.f; val edge = (if (gone) top - 26 * u else min(c1.y, c2.y) - 78 * u) - clear * size.height; bank(puffs, edge, true, t.value, u); bank(puffs, max(c1.y, c2.y) + 34 * u + clear * size.height, false, t.value, u) }
                if (pace < Pace.SLIDE && back.f < 0.02f) { val r = w.rope(far); val touch = r < 1; val step = if (gone && pace == Pace.WALK) t.value * 7 else 0f; val gap = (f2 - f1); val pad = if (touch) Offset(7 * u, 0f) else Offset.Zero
                    if (!touch) { drawLine(Dawn.brassDark, f1, f2, 4.6f * u, StrokeCap.Round); drawLine(Dawn.brassLight, f1, f2, 2.4f * u, StrokeCap.Round) }
                    person(f1 - pad, b + w.t1, u, Dawn.one, step); person(f2 + pad, b + w.t2, u, Dawn.two, step + 1.5f); if (touch) drawCircle(Dawn.gap, 24 * u, mix(f1, f2, 0.5f), style = Stroke(2.6f * u))
                    if (!touch && gap.getDistance() > 74 * u) plate(set, "${r.roundToInt()} m", mix(f1, f2, 0.5f) - Offset(0f, 22 * u), 18f) else plate(set, if (touch) metres(far) else "${r.roundToInt()} m", mix(f1, f2, 0.5f) + Offset((abs(f2.x - f1.x) / 2 + 48 * u) * (if (max(f1.x, f2.x) > size.width - 100 * u) -1 else 1), 0f), 18f) }
                if (pace == Pace.SET) { if (!held) beckon(knob, u, t.value, Dawn.two); drawCircle(Dawn.two.copy(alpha = 0.25f), (if (held) 25 else 21) * u, knob); drawCircle(Color.White, 13 * u, knob); drawCircle(Dawn.two, 10 * u, knob) }
                if (back.f > 0.9f && m != null) { val c = pl.at(p1 + P.polar(-m.out, b + w.t1)); drawCircle(Dawn.gap, 24 * u, c, style = Stroke(2.6f * u)); bare(c, b + w.t1, w.d.toDouble(), 110 * u, u); plate(set, metres(m.out), mix(c, c1, 0.5f) - Offset(52 * u, 0f), 18f) }
                if (pace >= Pace.SLIDE) { val c = mix(c1, c2, slide.f); val r = 46 * u; if (pace == Pace.SLIDE) { fan(c2, b + w.t2, w.c2.toDouble(), 30 * u, 1, u, alpha = 0.35f); beckon(c + ray(b + w.t2 + w.c2 / 2.0) * (26 * u), u, t.value, Dawn.two) }; fan(c, b + w.t2, w.c2.toDouble(), r, 1, u); drawLine(Dawn.two, c, c + ray(b + w.t2) * r, 2.6f * u, StrokeCap.Round)
                    if (pace == Pace.SLID && w.d != 0) bare(c1, b + w.t1, w.d.toDouble(), 74 * u, u); plate(set, "${w.c2}°", c + ray(b + w.t2 + w.c2 / 2.0) * seat(w.c2.toDouble(), u, 25f, 66f, 96f), fill = Color(0xFFFFE9DF), edge = Dawn.two); plate(set, "${w.c1}°", c1 + ray(b + w.t1 / 2.0) * seat(w.c1.toDouble(), u, 25f, 66f, 96f), fill = Color(0xFFE4F6F4), edge = Dawn.one) }
                else if (back.f < 0.5f) { val low = Offset(0f, 27 * u); plate(set, "${w.c1}°", c1 + low - Offset(if (near < 0.6f) 26 * u else 0f, 0f), 18f, Color(0xFFE4F6F4), Dawn.one); plate(set, "${w.c2}°", c2 + low + Offset(if (near < 0.6f) 26 * u else 0f, 0f), 18f, Color(0xFFFFE9DF), Dawn.two) } }
            if (pace == Pace.SLIDE) QuietSpot("The corner of $mate, to slide", mix(a1, a2, slide.f)) { slide.walk(0.0, 900) { if (pace == Pace.SLIDE) { pace = Pace.SLID; sounds.good() } } } } } }

/** What a bank of mist is painted with: made once, then only moved about. */
private class Puffs(u: Float) { val soft = 56 * u; private val full = Dawn.mist.copy(alpha = 0.97f); private val none = Dawn.mist.copy(alpha = 0f); val solid = full; val above = Brush.verticalGradient(listOf(full, none), 0f, soft); val below = Brush.verticalGradient(listOf(none, full), 0f, soft)
    val puff = Brush.radialGradient(listOf(Dawn.shade.copy(alpha = 0.55f), Dawn.shade.copy(alpha = 0f)), Offset.Zero, 1f) }
/** A bank of mist: everything above [y], or below it. */
private fun DrawScope.bank(k: Puffs, y: Float, up: Boolean, t: Float, u: Float) { val soft = k.soft; val h = size.height; val edge = Size(size.width, soft)
    if (up) { if (y < -soft) return; if (y > soft) drawRect(k.solid, size = Size(size.width, min(h, y - soft) + 0.5f)); translate(0f, y - soft) { drawRect(k.above, size = edge) } } else { if (y > h) return; translate(0f, y) { drawRect(k.below, size = edge) }; if (y + soft < h) drawRect(k.solid, Offset(0f, y + soft - 0.5f), Size(size.width, h - y - soft + 0.5f)) }
    for (i in 0 until 5) { val x = size.width * (((i * 0.23f + 0.01f * t) % 1f) * 1.2f - 0.1f); val r = (30 + 9 * (i % 3)) * u; val a = if (up) y - soft * (0.75f + 0.25f * sin(i * 2f + t * 0.3f)) else y + soft * (0.85f + 0.2f * sin(i * 2f + t * 0.3f)); translate(x, a) { scale(r * 1.8f, r * 0.7f, Offset.Zero) { drawCircle(k.puff, 1f, Offset.Zero) } } } }

/** A walker seen from above, going the way [deg]. */
private fun DrawScope.person(at: Offset, deg: Double, u: Float, color: Color, step: Float) = rotate(-deg.toFloat() + 90f, at) { val s = sin(step) * 4 * u; drawOval(Color.Black.copy(alpha = 0.16f), at + Offset(-11 * u, -3 * u), Size(24 * u, 14 * u))
    for (k in -1..1 step 2) drawLine(Dawn.ink, at + Offset(k * 4 * u, 2 * u), at + Offset(k * 4 * u, -5 * u - k * s), 4.4f * u, StrokeCap.Round); drawLine(color, at - Offset(8 * u, 0f), at + Offset(8 * u, 0f), 9.5f * u, StrokeCap.Round); drawCircle(Color(0xFF8A5A3C), 6.4f * u, at - Offset(0f, 1.5f * u)); drawCircle(Color(0xFF2A1C16), 6f * u, at + Offset(0f, 0.6f * u)) }
