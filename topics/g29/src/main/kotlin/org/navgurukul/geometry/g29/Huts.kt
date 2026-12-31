package org.navgurukul.geometry.g29

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.sans
import org.navgurukul.geometry.kit.wakes

// Way 5. Twelve huts evenly round a lake. Stand at one, look along the shore, and turn: 15° for each hut. Why, is worked out in lines that fade.

private enum class H { TURN, WHY, NEW, ACROSS, LETTERS, EIGHT }

@Composable
internal fun HutsWay(stage: Stage) { var ask by remember { mutableStateOf(false) }
    if (ask) { val q = remember { Make.lean(stage.rng, false, stage.depth >= 4, false) }; AskView(stage, q) { stage.done(Keep.huts(stage.depth)) } } else Lake(stage) { ask = true } }

@Composable
private fun Lake(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val still = stage.still
    val steps = remember { if (stage.depth <= 3) listOf(H.TURN, H.WHY, H.NEW, H.ACROSS) else listOf(H.LETTERS, H.EIGHT, H.ACROSS) }; var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]
    val look = remember { stage.pose() }; val way = remember { if (stage.rng.nextBoolean()) 1 else -1 }; val turn = remember { 90.0 * stage.rng.nextInt(4) + (if (look.tilt < 0.2) 0 else 15 + stage.rng.nextInt(60)) }; val her = remember { stage.scene(Life.TRAVEL, Life.NATURE) }
    var note by remember { mutableStateOf<String?>(null) }; var typed by remember { mutableStateOf("") }; var held by remember { mutableStateOf(false) }
    var gaze by remember { mutableDoubleStateOf(0.0) }; var seen by remember { mutableStateOf(listOf<Int>()) }
    // The worked lines: for each hut, how many of its three lines are already filled in.
    val works = listOf(2 to 3, 4 to 2, 5 to 1, 3 to 0); var work by remember { mutableIntStateOf(0) }; var filled by remember { mutableIntStateOf(1) }; val hut = works[min(work, 3)].first; val given = works[min(work, 3)].second
    val odd = remember { listOf(84, 76, 104, 68).random(stage.rng) }; var got by remember { mutableStateOf(false) }; val aim = 4
    var walker by remember { mutableDoubleStateOf(200.0) }; var walked by remember { mutableDoubleStateOf(0.0) }; var x by remember { mutableDoubleStateOf(60.0) }; var tiles by remember { mutableIntStateOf(0) }; val shown = remember { listOf("x ÷ 2", "180 − x", "90 − x ÷ 2", "x").shuffled(stage.rng) }
    val time by rememberFrames(!still, awake) { }
    val now = when (step) { H.TURN -> 0.0; H.WHY -> hut * 30.0; H.NEW -> odd.toDouble(); H.ACROSS -> if (stage.depth <= 3) aim * 30.0 else 240.0; H.LETTERS -> x; H.EIGHT -> 240.0 }
    val lines = listOf("${nice(now)}°", "${nice(90 - now / 2)}°", "${nice(now / 2)}°")
    val ended = when (step) { H.TURN -> seen.size >= 3; H.WHY -> work >= 4; H.NEW, H.EIGHT -> got; H.ACROSS -> walked > 50; H.LETTERS -> tiles >= 2 }
    fun next() { note = null; typed = ""; got = false; if (nth == steps.lastIndex) onDone() else { nth++; if (steps[nth] == H.ACROSS) walker = if (stage.depth <= 3) 190.0 else 262.0 } }
    fun turnTo(a: Double) { val near = (1..11).minBy { abs(it * 15 - a) }; gaze = if (abs(near * 15 - a) < 3.2) near * 15.0 else a.coerceIn(0.0, 170.0); if (gaze == near * 15.0 && near !in seen) { seen = seen + near; buzz(); sound.pop() } }
    fun fill(s: String) { val i = filled; val want = when (i) { 0 -> now; 1 -> 90 - now / 2; else -> now / 2 }; typed = ""; val n = s.toDoubleOrNull() ?: return
        if (abs(n - want) < 1e-6) { note = null; sound.pop(); if (i == 2) { if (work < 3) { work++; filled = works[work].second } else { work = 4; filled = 3; sound.good() } } else filled = i + 1 }
        else { sound.thud(); note = when (i) { 0 -> "Each hut is 30° of shore on from the last. This is hut $hut."; 1 -> if (abs(n - (180 - now)) < 1e-6) "${nice(n)}° is for 'two' equal corners together." else "Two spokes, so two 'equal' corners. They share 180° − ${nice(now)}°."; else -> if (abs(n - (90 - now / 2)) < 1e-6) "That is the corner inside. The turn is what is 'left' of the square one." else "Take ${nice(90 - now / 2)}° from the q'square' corner between spoke and path." } } }
    fun try1(s: String) { val n = s.toDoubleOrNull() ?: return; typed = ""; if (abs(n - now / 2) < 1e-6) { got = true; note = null; sound.good() } else { sound.thud(); note = if (abs(n - (90 - now / 2)) < 1e-6) "That is the corner between the hut and the r'spoke'. You turn from the 'path'." else if (abs(n - now) < 1e-6) "That is the piece of shore. The turn is 'smaller'." else "Think of the huts: 60° of shore, turn 30°. 120° of shore, turn 60°." } }
    val words = note ?: when (step) {
        H.TURN -> if (seen.isEmpty()) "${her.who} looks along the shore p'path'. 'Turn' ${if (her.girl) "her" else "him"} to look at each hut." else if (!ended) "Hut ${seen.last()}: ${seen.last() * 15}°. Turn on to 'another' one." else "It is 15° for 'every' hut, near or far! Why should that be?"
        H.WHY -> when { work >= 4 -> "Each time, the turn is 'half' the piece of shore."; given == 3 -> "Hut 2 is 60° of shore away. See how two r'spokes' give the turn."; filled == 2 -> "Hut $hut. What is 'left' of the square corner?"; filled == 1 -> "Hut $hut. Two spokes: how big is the r'corner at T'?"; else -> "Now hut $hut is all yours. Begin with the 'shore'." }
        H.NEW -> if (!ended) "A new hut stands $odd° of shore away. How far must you 'turn'?" else "'Half' again. Shore $odd°, turn ${nice(odd / 2.0)}°."
        H.ACROSS -> if (walked < 1) "Walk along the 'far' shore. How wide do T and hut ${nice(now / 30)} look from there?" else if (!ended) "Still ${nice(now / 2)}° wide. Walk 'on'." else "Always ${nice(now / 2)}°: 'as big as' the turn at T. Both look at the same shore."
        H.LETTERS -> if (tiles == 0) "The shore is 'x': 'drag' the hut. How big is the r'corner at T'?" else if (tiles == 1) "And the turn from the p'path'? That is what is left of 90°." else "90 − (90 − x ÷ 2) is 'x ÷ 2'. Half the shore, wherever the hut is."
        H.EIGHT -> if (!ended) "Hut 8 is 240° of shore away. How far do you 'turn'?" else "Half of 240° is 120°. It works even past the 'middle'." }
    Place(words, { Tea() }, high = if (step == H.TURN || step == H.ACROSS) 134 else 216, pad = { when (step) {
        H.TURN -> { Reach { if (!ended) { Pick("", says = "Turn a little back to the path", icon = spinIcon(-way)) { turnTo(max(0.0, Math.round(gaze / 5) * 5.0 - 5)) }; Pick("", says = "Turn a little on", icon = spinIcon(way)) { turnTo(min(165.0, Math.round(gaze / 5) * 5.0 + 5)) } }; for (n in seen.sorted()) Sum("$n: ${n * 15}°", 17, ended) }; Go("Go on", ended) { next() } }
        H.WHY -> { val all = work >= 4; val shownTo = if (given == 3) 3 else filled; Lines(listOf("shore to hut $hut" to if (shownTo > 0) lines[0] else null, "(180° − shore) ÷ 2" to if (shownTo > 1) lines[1] else null, "turn = 90° − that" to if (shownTo > 2) lines[2] else null), typed, if (all || given == 3) 3 else filled)
            if (all) Go("Go on") { next() } else if (given == 3) Go("Next hut") { work = 1; filled = works[1].second } else Keys(typed, { typed = it }) { fill(it) } }
        H.NEW, H.EIGHT -> if (!got) Keys(typed, { typed = it }) { try1(it) } else { Reach { Sum("${nice(now)}° ÷ 2 = ${nice(now / 2)}°", 20, true) }; Go("Go on") { next() } }
        H.ACROSS -> { if (!ended) Pick("Walk on") { walker += if (stage.depth <= 3) 32.0 else 26.0; val top = 332.0; if (walker > top) walker = now + 28; walked += 30 } else Reach { Sum("∠TPH = turn", 18, true) }; Go("Go on", ended) { next() } }
        H.LETTERS -> { Lines(listOf("shore" to "x = ${nice(x)}°", "corner at T" to if (tiles > 0) "90 − x ÷ 2 = ${nice(90 - x / 2)}°" else null, "turn" to if (tiles > 1) "x ÷ 2 = ${nice(x / 2)}°" else null), "", tiles + 1)
            if (!ended) Reach { for (s in shown) Pick(s) { val want = if (tiles == 0) "90 − x ÷ 2" else "x ÷ 2"; if (s == want) { tiles++; note = null; if (tiles == 2) sound.good() else sound.pop() } else { sound.thud(); val v = when (s) { "x ÷ 2" -> x / 2; "180 − x" -> 180 - x; "x" -> x; else -> 90 - x / 2 }; note = if (tiles == 0) "That would be ${nice(v)}° now. Two 'equal' corners share 180° − x." else "That would be ${nice(v)}° now. Take the corner at T from 90°." } } } else Go("Go on") { next() } } } }) {
        val size = constraints.box(); val d = k.d
        // T stands at 0°; the path along the shore goes to 90°, and the huts follow that way round. A mirror makes it run the other way.
        val ps = remember { List(12) { P.polar(1.13, it * 30.0) } + listOf(P(1.0, 1.35), P(1.0, -0.5)) }; val v = remember(size) { View.fit(ps.map { if (way > 0) it else P(it.x, -it.y) }, size, 30 * d, turn) }; fun at(p: P) = v.at(if (way > 0) p else P(p.x, -p.y))
        fun back(q: Offset) = v.back(q).let { if (way > 0) it else P(it.x, -it.y) }
        val tt = P(1.0, 0.0); val o = at(P.O); val t0 = at(tt); val u = v.u; val target = P.polar(1.0, now); val pp = P.polar(1.0, walker)
        fun rayOut(a: Double) = tt + P.polar(1.38, 90 + a)
        Canvas(Modifier.fillMaxSize().testTag("lake").wakes(awake).semantics { contentDescription = when (step) { H.TURN -> "A round lake with twelve huts. You stand at T and look ${nice(gaze)} degrees from the shore path"; H.ACROSS -> "From P on the far shore, T and the hut are ${nice(now / 2)} degrees apart"; H.LETTERS -> "The hut is ${nice(x)} degrees of shore from T"; else -> "A round lake. The hut is ${nice(now)} degrees of shore from T" } }
            .fingerFor(step, onDown = { q -> when (step) { H.TURN -> { held = !ended; held }; H.ACROSS -> near(q, at(pp), 60 * d); H.LETTERS -> near(q, at(target), 60 * d); else -> false } },
                onMove = { q, _ -> val p = back(q); when (step) { H.TURN -> turnTo(norm((p - tt).dir - 90).let { if (it > 270) 0.0 else it }); H.ACROSS -> { val a = p.dir; if (a > now + 14 && a < 346) { walked += abs(swing(walker, a)); walker = a } }; H.LETTERS -> { val a = Math.round(p.dir / 2) * 2.0; if (a in 20.0..160.0) x = a }; else -> Unit } }, onUp = { _, _ -> held = false })) {
            val t = time; val quiet = still || awake.asleep; lake(k, o, u, t, quiet); val pathA = at(P(1.0, -0.62)); val pathB = at(P(1.0, 1.44)); rod(k, pathA, pathB, Color(0xFFF6E7C1), 11f); rod(k, pathA, pathB, Hue.path, 2.6f); arrowHead(k, pathB, pathA.dirTo(pathB), Hue.path, 10f, 3f)
            val odds = step == H.NEW || step == H.LETTERS; for (i in 1..11) { val a = i * 30.0; val lit = step == H.TURN && i in seen || step == H.WHY && i == hut || step == H.ACROSS && a == now || step == H.EIGHT && i == 8; hut(k, at(P.polar(1.13, a)), if (lit) 1f else if (odds) 0.35f else 0.75f, lit) }
            if (odds) hut(k, at(P.polar(1.13, now)), 1f, true)
            if (step == H.TURN) { val e = at(rayOut(gaze)); val f = P.polar(1.0, 2 * gaze); if (gaze > 0) { val a = t0.dirTo(pathB); corner(k, t0, if (way > 0) a else a - gaze, gaze, Hue.pathDark, 54f, "${nice(gaze)}°", size = 18f) }; rod(k, t0, e, Hue.ink.copy(alpha = 0.7f), 2.4f, true); if (gaze > 0 && gaze % 15 == 0.0) rod(k, t0, at(f), Hue.cut, 3.6f); for (i in seen) tag(k, "$i", at(P.polar(1.13, i * 30.0)) + (at(P.polar(1.13, i * 30.0)) - o) * 0.15f, Hue.ink, 15f); if (!ended) knob(k, at(tt + P.polar(0.92, 90 + gaze)), held, t, quiet) }
            else { val h = at(target); val shownTo = if (step == H.WHY) (if (given == 3 || work >= 4) 3 else filled) else if (step == H.LETTERS) tiles + 1 else if (step == H.NEW || step == H.EIGHT) (if (got) 3 else 1) else 3; val big = now > 180
                bow(o, u, v.turn, way * now, Hue.rib, k.pen(9f)); if (step != H.ACROSS) { rod(k, o, t0, Hue.rib, 3.6f); rod(k, o, h, Hue.rib, 3.6f); val a = o.dirTo(t0); corner(k, o, if (way > 0) a else a - now, now, Hue.ribDark, 26f, if (shownTo > 0) (if (step == H.LETTERS) "x" else lines[0]) else typed.ifEmpty { "?" } + if (typed.isEmpty()) "" else "°") }
                rod(k, t0, h, Hue.cut, 3.8f); if (shownTo > 2 && step != H.ACROSS && !big) corner(k, t0, t0.dirTo(o).let { if (way > 0) it - 90 else it }, 90.0, Hue.square, 17f, wash = 0.1f)
                if (step != H.ACROSS && !big) between(k, t0, o, h, Hue.ribDark, 40f, if (shownTo > 1) (if (step == H.LETTERS) null else lines[1]) else if (step == H.WHY && filled == 1) typed.ifEmpty { "?" } + (if (typed.isEmpty()) "" else "°") else if (step == H.LETTERS) "?" else null, wash = 0.18f, size = 15f)
                val turned = if (shownTo > 2 || step == H.ACROSS) (if (step == H.LETTERS) "x ÷ 2" else lines[2]) else if (step == H.WHY && filled < 2) null else if (step == H.LETTERS && tiles < 1) null else typed.ifEmpty { "?" } + if (typed.isEmpty()) "" else "°"; val a = t0.dirTo(pathB); corner(k, t0, if (way > 0) a else a - now / 2, now / 2, Hue.pathDark, 50f, turned, size = 17f)
                if (step == H.LETTERS) knob(k, h, false, t, quiet, Hue.cut)
                if (step == H.ACROSS) { val p = at(pp); rod(k, p, t0, Hue.ink, 2.6f); rod(k, p, h, Hue.ink, 2.6f); between(k, p, t0, h, Hue.pathDark, 38f, if (walked > 0) lines[2] else "?", size = 17f); person(k, p, 12 * d, who("", her.girl), p.dirTo(mix(t0, h, 0.5f))); if (!ended) drawCircle(Hue.cloth.copy(alpha = 0.3f + 0.4f * pulse(t, quiet)), 20 * d, p, style = k.flat(2.4f)); tag(k, "H", h + (h - o) * (30 * d / u), Hue.ink, 16f); tag(k, "P", p + (p - o) * (24 * d / u), Hue.ink, 16f) } }
            person(k, t0, 13 * d, who("", her.girl), if (step == H.TURN) t0.dirTo(at(rayOut(gaze))) else t0.dirTo(pathB)); tag(k, "T", t0 + (t0 - o) * (27 * d / u), Hue.ink, 16f); if (step != H.TURN && step != H.ACROSS) tag(k, "O", o - ((t0 - o) + (at(target) - o)).let { it * (17 * d / max(1f, it.getDistance())) }, Hue.ink, 14f) } } }

/** What is worked out, line by line. The line [at] is the one to fill in now. */
@Composable private fun Lines(rows: List<Pair<String, String?>>, typed: String, at: Int) = androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().background(Color(0xFFFFFDF4), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 5.dp)) { for ((i, r) in rows.withIndex()) androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), androidx.compose.foundation.layout.Arrangement.SpaceBetween, Alignment.CenterVertically) { val on = i == at; val c = if (i == 2) Hue.pathDark else Hue.ribDark; T(r.first, sans(16.sp, if (r.second != null || on) Hue.ink else Hue.ink.copy(alpha = 0.6f), if (on) FontWeight.Bold else FontWeight.Medium)); T(r.second ?: if (on && typed.isNotEmpty()) "$typed°" else "?", display(17.sp, if (r.second != null) c else if (on) Hue.clothDark else Hue.ink.copy(alpha = 0.6f))) } }

private fun DrawScope.lake(k: Kit29, o: Offset, u: Float, t: Float, still: Boolean) { drawCircle(Color(0xFFEBD9A8), u + 7 * k.d, o); drawCircle(Color(0xFF3FA7B5), u, o); drawCircle(Color(0xFF56B9C5), u * 0.80f, o); for (i in 0..2) { val g = if (still) 0.3f + 0.25f * i else ((t * 0.05f + i / 3f) % 1f); drawCircle(Color.White.copy(alpha = 0.28f * (1 - g)), u * (0.15f + 0.6f * g), o, style = k.flat(1.4f)) }; drawCircle(Color.White, 3 * k.d, o) }
/** A tin roof from above. */
private fun DrawScope.hut(k: Kit29, at: Offset, strong: Float, lit: Boolean) { val r = 10 * k.d; val c = if (lit) Color(0xFFD9542B) else Color(0xFFB98A64); drawRoundRect(Color.Black.copy(alpha = 0.2f * strong), at + Offset(-r + 2 * k.d, -r * 0.8f + 4 * k.d), Size(2 * r, 1.7f * r), CornerRadius(2 * k.d)); drawRoundRect(c.copy(alpha = strong), at + Offset(-r, -r * 0.85f), Size(2 * r, 0.85f * r), CornerRadius(2 * k.d)); drawRoundRect(androidx.compose.ui.graphics.lerp(c, Color.Black, 0.22f).copy(alpha = strong), at + Offset(-r, 0f), Size(2 * r, 0.85f * r), CornerRadius(2 * k.d)) }
/** Rows of tea bushes on a slope: about a thousand circles, so they are painted once and kept as a picture while the scene above them moves. */
@Composable internal fun Tea() = androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; clip = true }.drawWithCache { val d = density; val r = Random(11); val dots = ArrayList<Triple<Offset, Float, Color>>(); var y = 0f; while (y < size.height + 30 * d) { var x = -10 * d; while (x < size.width + 10 * d) { dots += Triple(Offset(x, y + 9 * d * sin(x / (70 * d))), (8 + 3 * r.nextFloat()) * d, if (r.nextInt(3) == 0) Color(0xFF9CC58A) else Color(0xFFA8CF95)); x += 15 * d }; y += 27 * d }
    onDrawBehind { drawRect(Color(0xFFC6DFB2)); for ((o, q, c) in dots) drawCircle(c, q, o) } })
