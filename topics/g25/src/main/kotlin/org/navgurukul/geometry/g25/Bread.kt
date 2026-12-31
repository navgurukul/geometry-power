package org.navgurukul.geometry.g25

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor

// The same ring of people. First bread goes straight across; then cloths go round behind everyone. The cloths lie on the circle itself, so the people move in a little.

private const val ROUND = 16
private enum class Pass { PASS, TOLD, HANDS }
@Composable
internal fun BreadBeat(stage: Stage, night: Night, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val scope = rememberCoroutineScope(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake)
    val spots = remember { List(ROUND) { P.polar(Fire.GOOD, night.turn + it * 360.0 / ROUND) } }; var holder by remember { mutableIntStateOf(0) }; val made = remember { mutableStateListOf<Pair<Int, Int>>() }; var finger by remember { mutableStateOf<P?>(null) }; val fly = remember { Animatable(1f) }
    var phase by remember { mutableStateOf(Pass.PASS) }; var told by remember { mutableStateOf("") }; val hands by rememberRun(if (phase == Pass.HANDS) 1 else null, stage.still, 2600); val show by rememberRun(if (phase >= Pass.TOLD) 1 else null, stage.still, 700)
    fun long(p: Pair<Int, Int>) = spots[p.first] far spots[p.second]
        val best = made.maxByOrNull { long(it) }; val across = best != null && long(best) > 2 * Fire.GOOD - 1e-6
    fun near(p: P, reach: Double = 0.42) = spots.indices.filter { it != holder }.minBy { spots[it] far p }.takeIf { spots[it] far p < reach }
    fun pass(to: Int) { if (to == holder || phase != Pass.PASS || fly.isRunning) return; made += holder to to; told = ""; sound.pop(); holder = to; scope.launch { if (stage.still) fly.snapTo(1f) else { fly.snapTo(0f); fly.animateTo(1f, tween(460, easing = LinearEasing)) } } }
    val say = when (phase) { Pass.PASS -> told.ifEmpty { if (made.isEmpty()) "Pass the bread 'straight' to somebody. Make the 'longest' pass." else "Can a pass be 'longer' than ${nice(long(best!!), 2)} m?" }
        Pass.TOLD -> "The longest goes through the 'centre'. It is the 'diameter' of the circle."; Pass.HANDS -> "Straight passes are 'chords'. Hand to hand, along the rim, is an 'arc'." }
    Place(say, Grounds.night, light = true, high = 126, pad = { when (phase) { Pass.PASS -> Go("This is the longest", made.isNotEmpty() && !fly.isRunning) { if (across) { phase = Pass.TOLD; sound.good() } else told = "There is a 'longer' one. Who sits furthest from ${night.people[holder].name}?" }
        Pass.TOLD -> { Sum("1.5 + 1.5 = 3 m"); Go("Go on") { phase = Pass.HANDS } }; Pass.HANDS -> Go("Go on", hands >= 1f, onDone) } }) {
        val size = constraints.box(); val v = night.view(size, k.d); val g = rememberGlow(v.at(P.O), size, 230 * k.d)
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "Sixteen people round the fire. ${night.people[holder].name}, place ${holder + 1}, holds the bread" }.fingerFor(phase, onDown = { phase == Pass.PASS && !fly.isRunning }, onMove = { at, _ -> finger = v.back(at) },
            onUp = { at, tapped -> finger = null; if (phase == Pass.PASS) near(v.back(at), if (tapped) 0.5 else 0.42)?.let { pass(it) } })) { val time = t; val c = v.at(P.O)
            nightGround(k, g); bow(c, v.px(Fire.GOOD), 0.0, 360.0, Hue.gold.copy(alpha = 0.28f), k.pen(2f)); fire(k, c, 19 * k.d, time)
            made.forEachIndexed { i, p -> val on = p == best && !fly.isRunning; drawLine(if (on) Hue.acrossLight else Color(0xFFD9D2F0).copy(alpha = 0.34f), v.at(spots[p.first]), if (i == made.lastIndex) mix(v.at(spots[p.first]), v.at(spots[p.second]), fly.value) else v.at(spots[p.second]), (if (on) 3.4f else 1.8f) * k.d, StrokeCap.Round) }
            val f = finger; val home = v.at(spots[holder]); val aim = f?.let { near(it) }; if (f != null) { val to = if (aim != null) v.at(spots[aim]) else v.at(f); drawLine(Hue.acrossLight, home, to, 3.4f * k.d, StrokeCap.Round) }
            if (phase == Pass.HANDS && best != null) { val a = spots[best.first].dir; val b = swing(a, spots[best.second].dir); val by = if (abs(b) > 179) 180.0 else b; val r = v.px(Fire.GOOD) + 25 * k.d; bow(c, r, a, by * ease(part(hands, 0f, 0.5f)), Hue.rimLight, k.pen(5f)); bow(c, r, a, -(360 - abs(by)) * (if (by < 0) -1 else 1) * ease(part(hands, 0.5f, 1f)), Hue.gold, k.pen(5f)) }
            spots.forEachIndexed { i, p -> if (i == aim) drawCircle(Hue.acrossLight.copy(alpha = 0.5f), 21 * k.d, v.at(p), style = k.pen(3f)); sitter(k, v.at(p), 14.5f * k.d, p.dir + 180, night.people[i], Feel.FINE, time + i) }
            if (phase != Pass.HANDS) { val last = made.lastOrNull(); val at = if (f != null && aim == null) v.at(f) else if (last != null && fly.value < 1f) mix(v.at(spots[last.first]), v.at(spots[last.second]), ease(fly.value)) else v.at(spots[holder] * 0.80); bread(k, at, 10.5f * k.d) }
            else if (best != null) { val a = spots[best.first].dir; bread(k, v.at(P.polar(Fire.GOOD * 0.80, a + 180 * ease(part(hands, 0f, 0.5f)))), 10.5f * k.d) }
            if (f != null) { val to = if (aim != null) spots[aim] else f; tag(k, "${nice(spots[holder] far to, 2)} m", mix(home, v.at(to), 0.5f) + Offset(0f, -20 * k.d), Hue.across) }
            else if (best != null && !fly.isRunning && phase == Pass.PASS) tag(k, "${nice(long(best), 2)} m", mix(v.at(spots[best.first]), v.at(spots[best.second]), 0.36f), Hue.across)
            else if (phase == Pass.TOLD && best != null) { for (s in listOf(best.first, best.second)) { drawLine(Hue.spokeLight, c, mix(c, v.at(spots[s]), ease(show)), 4 * k.d, StrokeCap.Round); tag(k, "1.5 m", v.at(spots[s] * 0.52), Hue.spoke, 14f) } }
            if (phase == Pass.HANDS && best != null && hands >= 1f) { tag(k, "arc", c.toward(spots[best.first].dir + 90, v.px(Fire.GOOD) + 25 * k.d), Hue.rim, 14f); tag(k, "chord", mix(v.at(spots[best.first]), v.at(spots[best.second]), 0.3f), Hue.across, 14f) } }
        spots.forEachIndexed { i, p -> QuietSpot("Pass to ${night.people[i].name}, place ${i + 1}", v.at(p), enabled = phase == Pass.PASS && i != holder) { pass(i) } } } }

// ---------------------------------------------------------------- three cloths and a bit

private enum class Cloth { BET, LAY, BARE, WOOD, AGAIN, PI }
private val WEAVES = listOf(Color(0xFFD9427A) to Color(0xFFFFD0A6), Color(0xFF1F9C93) to Color(0xFFF4E2B8), Color(0xFFE8A21C) to Color(0xFF9A3B12))
/** Cloths as long as the circle is wide, laid along a rim of [r] pixels round [c], as far as [laid] widths, from direction [from]. */
internal fun DrawScope.cloths(k: Kit25, c: Offset, r: Float, from: Double, laid: Double, way: Int = 1, dp: Float = 13f) { val each = 360 / PI
    for (i in 0 until kotlin.math.ceil(laid - 1e-6).toInt()) { val part = minOf(1.0, laid - i); val (a, b) = WEAVES[i % 3]; val at = from + way * i * each; bow(c, r, at, way * each * part, lerp(a, Color.Black, 0.3f), k.flat(dp)); bow(c, r, at, way * each * part, a, k.flat(dp - 3)); bow(c, r, at + way * 2.0, way * (each * part - 4).coerceAtLeast(0.0), b, k.flat(1.6f))
        for (e in listOf(at, at + way * each * part)) drawLine(Hue.cream, c.toward(e, r - dp * k.d * 0.62f), c.toward(e, r + dp * k.d * 0.62f), 2.4f * k.d, StrokeCap.Round) } }

@Composable
internal fun ClothBeat(stage: Stage, night: Night, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake)
    var phase by remember { mutableStateOf(Cloth.BET) }; var bet by remember { mutableIntStateOf(4) }; var touched by remember { mutableStateOf(false) }; val laid = remember { Animatable(0f) }; var way by remember { mutableIntStateOf(0) }; val zoom by rememberRun(if (phase >= Cloth.AGAIN) 1 else null, stage.still, 1600); val again by rememberRun(if (phase >= Cloth.AGAIN && zoom >= 1f) 1 else null, stage.still, 1900)
    val bare1 = Ring.rim(3.0) - 9; val bare2 = Ring.rim(5.0) - 15; val q = remember { Make.scene(Make.TURN, 0.45, "same", stage = 3) }
    fun hear(before: Float, now: Float) { if (floor(now + 1e-4f) > floor(before + 1e-4f)) { buzz(); sound.note(330.0 + 60 * now); if (now >= 3f - 1e-4f) phase = Cloth.BARE } }
    fun say(b: Int) = "${b / 2}" + if (b % 2 == 1) "½" else ""
    fun choose(a: String) { stage.answered(q, a, stage = 3, guess = 0.33); phase = Cloth.AGAIN }
    val words = when (phase) { Cloth.BET -> "This cloth is as long as the 'longest' pass. How many go 'round' the rim?"; Cloth.LAY -> "Pull the end of the cloth along the 'rim'."; Cloth.BARE -> "Three cloths, and '${nice(bare1, 2)} m' is still bare."
        Cloth.WOOD -> "More wood: a ring '5 m' wide, and cloths of 5 m. How many go 'round'?"; Cloth.AGAIN -> if (again < 1f) "The same circle, seen from higher up…" else "Three again, and '${nice(bare2, 2)} m' is bare."; Cloth.PI -> "Rim ÷ width is '3.14…' for every circle. We write it 'π'." }
    Place(words, Grounds.night, light = true, high = 130, pad = { when (phase) {
        Cloth.BET -> { Reach { Pick("−", says = "Half a cloth fewer") { bet = (bet - 1).coerceAtLeast(2); touched = true }; Sum(if (touched) say(bet) else "?", 24); Pick("+", says = "Half a cloth more") { if (touched) bet = (bet + 1).coerceAtMost(14); touched = true } }; Go("Lay them", touched) { stage.estimated(Sense.LENGTH, bet / 2.0, PI); phase = Cloth.LAY } }
        Cloth.LAY -> Pick("Lay one cloth") { if (!laid.isRunning) scope.launch { val from = laid.value; val to = floor(from + 1.001f); if (way == 0) way = 1; if (stage.still) laid.snapTo(to) else laid.animateTo(to, tween(700)); hear(from, to) } }
        Cloth.BARE -> Go("Go on") { phase = Cloth.WOOD; stage.asked() }; Cloth.WOOD -> Reach { Pick("More") { choose("more") }; Pick("Fewer") { choose("fewer") }; Pick("As many as before") { choose("same") } }
        Cloth.AGAIN -> Go("Go on", again >= 1f) { phase = Cloth.PI; sound.good() }; Cloth.PI -> { Reach { Sum("${nice(Ring.rim(3.0), 2)} ÷ 3 ${gives(PI, 2)}", 16); Sum("${nice(Ring.rim(5.0), 2)} ÷ 5 ${gives(PI, 2)}", 16) }; Go("Go on", onClick = onDone) } } }) {
        val size = constraints.box(); val good = 1.5 + 1.0 * ease(zoom); val v = night.view(size, k.d, good); val c = v.at(P.O); val r = v.px(good); val out = r; val g = rememberGlow(c, size, 230 * k.d); val start = night.turn
        Canvas(Modifier.fillMaxSize().testTag("camp").wakes(awake).semantics { contentDescription = "People round a fire. ${nice(if (phase >= Cloth.AGAIN) 3.0 * again else laid.value.toDouble())} cloths lie round their backs" }.fingerFor(phase, onDown = { phase == Cloth.LAY && !laid.isRunning },
            onMove = { at, by -> if (phase == Cloth.LAY) { val a = v.back(at - by); val b = v.back(at); if (a.len > 0.3 && b.len > 0.3) { val s = swing(a.dir, b.dir); if (way == 0 && abs(s) > 0.2) way = if (s > 0) 1 else -1; if (way != 0) { val from = laid.value; val to = (from + way * s.toFloat() / (360 / PI).toFloat()).coerceIn(0f, 3f); scope.launch { laid.snapTo(to) }; hear(from, to) } } } })) { val time = t
            nightGround(k, g); bow(c, r, 0.0, 360.0, Hue.gold.copy(alpha = 0.28f), k.pen(2f)); val show = if (phase < Cloth.AGAIN) laid.value.toDouble() else 3.0 * again; val w = if (way == 0) 1 else way
            if (phase == Cloth.BET) { val a = c.toward(start, r); val b = c.toward(start + 180, r); drawLine(lerp(WEAVES[0].first, Color.Black, 0.3f), a, b, 13 * k.d); drawLine(WEAVES[0].first, a, b, 10 * k.d); drawLine(WEAVES[0].second, a, b, 1.6f * k.d) }
            fire(k, c, 19 * k.d * (1 - 0.2f * ease(zoom)), time, 1f + 0.35f * ease(zoom)); val n = if (zoom < 0.5f) 16 else 26; val big = (v.u * 0.18f)
            for (i in 0 until n) { val a = start + i * 360.0 / n; sitter(k, c.toward(a, r - big - 9 * k.d), big, a + 180, night.people[i], Feel.FINE, time + i) }
            cloths(k, c, out, start, show, w); val end = start + w * 3 * 360 / PI; val rest = 360 - 3 * 360 / PI
            if (show >= 3.0 - 1e-6) { drawArc(Hue.rimLight, -(if (w > 0) end else end - rest).toFloat(), -rest.toFloat(), false, c - Offset(out, out), androidx.compose.ui.geometry.Size(2 * out, 2 * out), style = k.pen(3f)); tag(k, "${nice(if (phase < Cloth.AGAIN) bare1 else bare2, 2)} m", c.toward(end + w * rest / 2, out + 27 * k.d), Hue.rim, 14f) }
            if (phase == Cloth.LAY) { val e = start + w * laid.value * 360 / PI; val q0 = c.toward(e, out); drawCircle(Color.White, 13 * k.d, q0); drawCircle(Hue.rim, 10 * k.d, q0); for (s in listOf(1, -1)) drawCircle(Color.White, 2 * k.d, q0.toward(e + 90 * s, 4 * k.d)) }
            if (phase == Cloth.BET) tag(k, "3 m", c.toward(start, r * 0.55f), Hue.across); if (phase >= Cloth.AGAIN && zoom >= 1f) { for (s in listOf(0, 180)) drawLine(Hue.acrossLight, c.toward(start + 140 + s, 30 * k.d), c.toward(start + 140 + s, r - 8 * k.d), 3 * k.d, StrokeCap.Round); tag(k, "5 m", c.toward(start + 140, r * 0.55f), Hue.across, 14f) } } } }
