package org.navgurukul.geometry.g27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.meet

// Way 4. A phone laid in a steel thali, both bottom corners on the rim. The arrow up its middle points at the thali's centre, from wherever it lies.

private enum class Dish { HAVE, REAL, LINES, WHY, GRAINS, TIP, MEND, OTHER }
/** A phone is about 7½ cm wide and 16 cm long. */
private const val WIDE = 7.5; private const val TALL = 16.0
/** One place where the card was laid: the direction from the centre in which its bottom edge lay. */
private const val APART = 38.0

@Composable
internal fun ThaliWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; var real by remember { mutableStateOf(false) }
    if (ask) { val q = remember { if (stage.depth <= 1) Make.of(stage.rng, Make.PIN, stage.world, 0.3) else Make.of(stage.rng, Make.HALVES, stage.world, 0.3, if (stage.depth == 2) Bug.ANY else Bug.SQUARE) }
        AskView(stage, q) { stage.done(Keepsake(if (stage.depth <= 1) "Put a straight edge across a round thing. From the middle of that edge, square-on: that line runs through the centre. Do it twice." else "An arrow points at the centre of every round thing only if it starts halfway along the edge and stands square-on to it.", if (stage.depth >= 3) "halfway + square-on → centre" else "", if (real) "A phone in my own thali: four grains of rice, and the centre in their middle." else "A phone laid in a drawn thali 28 cm wide, from two sides: the two lines crossed at its centre.")) } }
    else Thali(stage, { real = true }) { ask = true } }

@Composable
private fun Thali(stage: Stage, isReal: () -> Unit, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val deep = stage.depth; val bad = deep >= 3; val big = 14.0; val small = 10.5
    var step by remember { mutableStateOf(if (bad) Dish.MEND else if (deep == 2) Dish.GRAINS else Dish.HAVE) }; val from = remember { stage.rng.nextDouble(200.0, 340.0) }; var way by remember { mutableDoubleStateOf(from) }; var out by remember { mutableDoubleStateOf(6.0) }; var set by remember { mutableStateOf(listOf<Double>()) }; var pin by remember { mutableStateOf<P?>(null) }; var grab by remember { mutableIntStateOf(0) }
    // The badly made card: where its arrow starts, in cm from the middle of the edge, and how far it leans.
    var foot by remember { mutableDoubleStateOf(if (stage.rng.nextBoolean()) 1.5 else -1.5) }; var tilt by remember { mutableDoubleStateOf(if (foot > 0) 8.0 else -8.0) }; val three = remember { val a = stage.rng.nextDouble(230.0, 310.0); listOf(a, a + 125, a - 115) }; var turned by remember { mutableIntStateOf(0) }; var lucky by remember { mutableStateOf(false) }
    val r = if (step == Dish.OTHER) small else big; val rest = Rim.out(r, WIDE); val sits = out >= Rim.out(big, WIDE) - 1e-6
    val run by rememberRun(when (step) { Dish.WHY, Dish.OTHER -> step; else -> null }, stage.still, 900); val t by rememberFrames(!stage.still, awake)
    val off = abs(miss(r, WIDE, foot, tilt)); val met = off <= 0.12; val true27 = abs(foot) < 0.16 && abs(tilt) < 1.1

    fun push(to: Double) { val top = Rim.out(big, WIDE); val was = out; out = to.coerceIn(1.0, top); if (out >= top && was < top) sound.thud() }
    fun mark() { if (!sits) return; if (set.any { abs(swing(it, way)) < APART }) { sound.thud(); return }; set = set + way; sound.pop(); out = 6.0 }
    fun tap(p: P) { val truth = P.O; val slack = max(0.9, min(2.2, stage.slack(Sense.LENGTH, big) * 0.5)); val hit = (p far truth) <= slack; pin = if (hit) P.O else p; if (hit) { sound.good(); step = if (deep <= 1) Dish.WHY else Dish.TIP } else sound.thud() }
    var aim by remember { mutableDoubleStateOf(foot) } // where the finger has the foot, before the middle catches it
    fun fix(f: Double, l: Double) { aim = f.coerceIn(-3.2, 3.2); foot = if (abs(aim) < 0.14) 0.0 else aim; tilt = l.coerceIn(-24.0, 24.0).let { if (abs(it) < 1.0) 0.0 else it } }
    val near = set.any { abs(swing(it, way)) < APART }; val clear = set.size
    val words = when (step) {
        Dish.HAVE -> "Your phone can find the 'centre' of a thali. Is there one near you, 18 to 30 cm wide?"
        Dish.REAL -> when (turned) { 0 -> "Lay the phone in the 'thali', both bottom corners against the rim. Drop a grain where this arrow leaves the glass."; 1, 2, 3 -> "$turned of 4. Now from 'another side' of the thali."; else -> "Four grains, and the 'centre' in their middle. Measure from there to the 'rim', all round." }
        Dish.LINES -> when { clear >= 2 -> if (pin == null) "Two arrows, one crossing. Where is the thali's 'centre'? Tap it." else "From there the 'rim' is not equally far. Look at the ring."; near && sits -> "Too near the last line. Slide it 'round' the rim."; sits && clear == 0 -> "Both corners touch the 'rim'. Draw the arrow's line right across."; sits -> "Now draw 'its' line across as well."; clear == 1 -> "One line. Now lay the phone somewhere 'else' on the rim."; else -> "Push the phone out until 'both' its bottom corners touch the rim." }
        Dish.GRAINS -> when { clear >= 4 -> if (pin == null) "Four grains. Where is the 'centre' of the thali? Tap it." else "From there the 'rim' is not equally far. Look at the ring."; near && sits -> "Too near the last grain. Slide it 'round' the rim."; sits -> "Both corners touch. Drop a 'grain' at the arrow's tip."; clear == 0 -> "Push the phone out until 'both' bottom corners touch the rim. Then drop a grain at the arrow's tip."; else -> "$clear of 4. Lay it 'somewhere else' on the rim." }
        Dish.TIP -> "Every grain lies '2.5 cm' past the centre. The bottom edge is 13.5 cm out, and the phone is 16 long."
        Dish.WHY -> "Why does the arrow always point at the 'centre'? It starts at the 'middle' of the edge and stands 'square-on' to it."
        Dish.MEND -> if (!met) (if (lucky) "It must work in 'every' thali. Move the arrow's foot, and turn its tip." else "This card is badly made: its three lines 'miss' each other. Move the arrow's foot, and turn its tip.") else "The three lines meet! Will this card work in a 'smaller' thali too?"
        Dish.OTHER -> if (true27) "Yes, here too. 'Halfway' along the edge and 'square-on' works in every thali." else "Here it 'misses'. Its foot and its lean only cancelled out in the big one." }
    Place(words, { Cloth(Color(0xFFF2C14B), Color(0xFFE29A2E), Color(0x22A2491A), 9f) }, high = 126, pad = { when (step) {
        Dish.HAVE -> Reach { Go("Use a drawn one") { step = Dish.LINES }; Pick("I have one here") { step = Dish.REAL } }
        Dish.REAL -> if (turned < 4) Reach { Go("Grain dropped") { turned++; sound.pop(); if (turned == 4) isReal() }; Pick("Use a drawn one") { step = Dish.LINES } } else Go("Go on") { step = Dish.WHY; pin = P.O }
        Dish.LINES, Dish.GRAINS -> { val need = if (step == Dish.LINES) 2 else 4; if (clear < need) { Reach { Pick("↺", says = "Round the rim, left") { way += 20 }; Pick(if (sits) "Pull back" else "Push out") { push(if (sits) 6.0 else 99.0) }; Pick("↻", says = "Round the rim, right") { way -= 20 } }; Go(if (step == Dish.LINES) "Draw its line" else "Drop a grain", sits && !near) { mark() } } }
        Dish.TIP -> Go("Go on") { step = Dish.WHY }
        Dish.WHY -> Go("Go on", run >= 1f, onDone)
        Dish.MEND -> { Reach { Pick("Foot ←", says = "Foot left") { fix(foot - 0.5, tilt) }; Pick("Foot →", says = "Foot right") { fix(foot + 0.5, tilt) } }; Reach { Pick("Tip ↺", says = "Turn the tip left") { fix(foot, tilt + 2) }; Pick("Tip ↻", says = "Turn the tip right") { fix(foot, tilt - 2) } }; Go("Try a smaller one", met) { step = Dish.OTHER } }
        Dish.OTHER -> if (true27) Go("Go on", run >= 1f) { stage.answered(Make.scene(Make.HALVES, 0.45, "halfway and square-on", stage = 3), if (lucky) "halfway and square-on, second try" else "halfway and square-on", correct = !lucky, stage = 3); onDone() } else Go("Mend the card", run >= 1f) { lucky = true; step = Dish.MEND } } }) {
        val size = constraints.box(); val d = k.d; val u = min((size.width - 26 * d) / 28f, (size.height - 26 * d) / 28f); val v = V(Offset(size.width / 2, size.height / 2), u)
        val steel = remember(size) { Brush.linearGradient(listOf(Color(0xFFF6F8FA), Color(0xFFBFC9D1), Color(0xFFE9EEF2), Color(0xFFA6B2BC)), v.o - Offset(14 * u, 14 * u), v.o + Offset(14 * u, 14 * u)) }; val pit = remember(size) { Brush.linearGradient(listOf(Color(0xFFB7C2CB), Color(0xFFE4EAEE), Color(0xFFCBD4DB)), v.o - Offset(9 * u, 12 * u), v.o + Offset(9 * u, 12 * u)) }
        if (step == Dish.REAL) { Real(k, turned, Modifier.wakes(awake)) { if (stage.still) 0f else t }; return@Place }
        Canvas(Modifier.fillMaxSize().testTag("thali").wakes(awake).semantics { contentDescription = "A round thali and a phone" + if (step == Dish.MEND || step == Dish.OTHER) ", its arrow ${if (abs(foot) < 0.16) "halfway" else "${nice(abs(foot))} cm from halfway"} and ${if (abs(tilt) < 1.1) "square-on" else "leaning ${nice(abs(tilt), 0)}°"}" else "" }.fingerFor(step to (clear >= (if (step == Dish.GRAINS) 4 else 2)), onDown = { q -> val p = v.back(q); when (step) { Dish.LINES, Dish.GRAINS -> { if (clear >= (if (step == Dish.LINES) 2 else 4)) tap(p); true }
                    Dish.MEND -> { val f = card(three[0], foot, tilt, big); grab = if (near(q, v.at(f.first), 40 * d) && (q - v.at(f.first)).getDistance() < (q - v.at(f.second)).getDistance()) 1 else 2; true }; else -> false } },
            onMove = { q, by -> val p = v.back(q); when (step) { Dish.LINES, Dish.GRAINS -> if (clear < (if (step == Dish.LINES) 2 else 4)) { if (p.len > 2) { val turn = swing(way, p.dir); if (abs(turn) < 60) way += turn * 0.7 }; push(out + (by.x / u) * cos(way * PI / 180) - (by.y / u) * sin(way * PI / 180)) }
                    Dish.MEND -> { val e = P.polar(1.0, three[0]).left; if (grab == 1) fix(aim + (by.x / u) * -e.x - (by.y / u) * -e.y, tilt) else { val f = card(three[0], foot, 0.0, big).first; val a = swing(three[0] + 180, (p - f).dir); if (abs(a) < 60) fix(foot, a) } }; else -> Unit } }, onUp = { _, _ -> grab = 0 })) {
            val dish = V(v.o, u); val big27 = big * u; val now = if (step == Dish.OTHER) big + (small - big) * easy(run) else r
            drawCircle(Color.Black.copy(alpha = 0.25f), dish.px(now), v.o + Offset(0f, 7 * d)); drawCircle(steel, dish.px(now), v.o); drawCircle(Color(0xFF7D8B96), dish.px(now), v.o, style = k.flat(2f)); drawCircle(pit, dish.px(now * 0.90), v.o); drawCircle(Color(0x447D8B96), dish.px(now * 0.90), v.o, style = k.flat(1.6f)); if (big27 > 0) bow(v.o, dish.px(now * 0.95), 110.0, 50.0, Color.White.copy(alpha = 0.9f), k.pen(3f))
            when (step) { Dish.HAVE, Dish.LINES, Dish.GRAINS, Dish.TIP, Dish.WHY -> { val lines = step == Dish.LINES || step == Dish.WHY && deep <= 1
                    for (a in set) { val s = v.at(P.polar(rest, a)); val e = v.at(P.polar(TALL - rest, a + 180)); if (lines) drawLine(Hue.rim, s, v.at(P.polar(big * 0.9, a + 180)), 2.8f * d, StrokeCap.Round, k.dash) else grain(k, e, a) }
                    if (step == Dish.WHY) { for (a in (set.ifEmpty { listOf(from) }).take(if (deep <= 1) 2 else 1)) { val x = v.at(P.polar(rest, a)); val h = Rim.half(big, WIDE); val s = v.at(P.polar(big, a + h)); val e = v.at(P.polar(big, a - h)); if (a == (set.firstOrNull() ?: from)) phone(k, v, a, rest, 0.0, 0.0, 0.42f); thread(k, s, e, wide = 4f); drawLine(Hue.rim, x, mix(x, v.at(P.polar(big * 0.9, a + 180)), easy(run)), 3 * d, StrokeCap.Round); squareMark(k, x, a + 90, Hue.ink, 11f); knot(k, x); if (a == (set.firstOrNull() ?: from)) { tag(k, nice(WIDE / 2) + "\u00A0cm", mix(s, x, 0.5f) + Offset.Zero.toward(a, 13 * d), Hue.thread, 12f); tag(k, nice(WIDE / 2) + "\u00A0cm", mix(x, e, 0.5f) + Offset.Zero.toward(a, 13 * d), Hue.thread, 12f) } }; home(k, v.o) }
                    else if (step == Dish.TIP) { drawCircle(Hue.thread, v.px(TALL - rest), v.o, style = k.dashed(2.4f)); val a = set[0]; phone(k, v, a, rest, 0.0, 0.0, 0.5f); val x = v.at(P.polar(rest, a)); val e = v.at(P.polar(TALL - rest, a + 180)); drawLine(Hue.gold, x, v.o, 4 * d); drawLine(Hue.threadLit, v.o, e, 5 * d); tag(k, "13.5 cm", mix(x, v.o, 0.5f), Hue.goldDark, 14f); tag(k, "2.5 cm", e.toward(a + 180, 20 * d), Hue.thread, 14f); home(k, v.o) }
                    else if (clear < (if (step == Dish.GRAINS) 4 else 2) || step == Dish.HAVE) { phone(k, v, way, if (step == Dish.HAVE) rest else out, 0.0, 0.0, 1f); if (sits) { val h = Rim.half(big, WIDE); for (s in listOf(h, -h)) { val c = v.at(P.polar(big, way + s)); drawCircle(Hue.go, 7 * d, c); drawCircle(Hue.ink, 7 * d, c, style = k.flat(2f)) } } else if (step != Dish.HAVE) handle(k, v.at(P.polar(out + 2.2, way)), way, 0.5f + 0.5f * sin(t * 3)) }
                    else pin?.let { p -> val m = big - 0.0; drawCircle(Hue.threadLit, v.px(m), v.at(p), style = k.dashed(2.6f)); home(k, v.at(p), color = Hue.threadLight) } }
                Dish.MEND, Dish.OTHER -> { val hues = listOf(Hue.rim, Hue.plum, Color(0xFF0B6E5F)); for ((i, a) in three.withIndex()) { val (f, e) = card(a, foot, tilt, now); val g = (e - f).unit; val far = f + g * (2 * now * 0.86); drawLine(hues[i], v.at(f), v.at(far), 3 * d, StrokeCap.Round); if (i > 0) edge(k, v, a, now) }
                    phone(k, v, three[0], Rim.out(now, WIDE), foot, tilt, 0.92f); if (met && step == Dish.MEND || step == Dish.OTHER && true27 && run >= 1f) home(k, v.o) else { val ps = List(3) { i -> val (a, b) = card(three[i], foot, tilt, now); val (c, e) = card(three[(i + 1) % 3], foot, tilt, now); meet(a, b, c, e) }.filterNotNull(); if (ps.size == 3) { val p = k.path.lay(v, ps); drawPath(p, Hue.threadLit.copy(alpha = 0.35f)); drawPath(p, Hue.threadLit, style = k.pen(1.6f)) } }
                    if (step == Dish.MEND) { val (f, e) = card(three[0], foot, tilt, now); handle(k, v.at(f), three[0] + 90, 0.5f + 0.5f * sin(t * 3)); handle(k, v.at(e), three[0] + 90, 0.5f + 0.5f * sin(t * 3), Hue.threadLight) } }
                else -> Unit } }
        if (step == Dish.LINES && clear >= 2 || step == Dish.GRAINS && clear >= 4) { QuietSpot("The middle, where they lead", v.o) { tap(P.O) }; QuietSpot("The middle of the phone's edge", v.at(P.polar(rest, set[0]))) { tap(P.polar(rest, set[0])) } } } }

/** Foot and tip of the arrow on a card whose bottom edge lies across the rim in direction [a]. */
private fun card(a: Double, foot: Double, tilt: Double, r: Double): Pair<P, P> { val u = P.polar(1.0, a); val f = u * Rim.out(r, WIDE) - u.left * foot; return f to f + P.polar(min(TALL, r * 1.05), a + 180 + tilt) }
private fun DrawScope.edge(k: Kit27, v: V, a: Double, r: Double) { val h = Rim.half(r, WIDE); drawLine(Hue.ink.copy(alpha = 0.55f), v.at(P.polar(r, a + h)), v.at(P.polar(r, a - h)), 3 * k.d, StrokeCap.Round) }
/** A phone seen from above, its bottom edge [out] cm from the centre in direction [a], with the arrow that is on its glass. */
private fun DrawScope.phone(k: Kit27, v: V, a: Double, out: Double, foot: Double, tilt: Double, alpha: Float) { val u = P.polar(1.0, a); val l = u.left; val p = k.path; val b = u * out; val h = WIDE / 2; val r = 0.7
    fun corner(s: Double, e: Double) = b + l * (s * h) - u * e
    p.rewind(); val ps = listOf(corner(1.0, 0.0), corner(-1.0, 0.0), corner(-1.0, TALL), corner(1.0, TALL)); for (i in 0..3) { val c = ps[i]; val q = ps[(i + 3) % 4]; val n = ps[(i + 1) % 4]; val round = if (i < 2) 0.25 else r; val s = v.at(c + (q - c).unit * round); val e = v.at(c + (n - c).unit * round); val m = v.at(c); if (i == 0) p.moveTo(s.x, s.y) else p.lineTo(s.x, s.y); p.quadraticTo(m.x, m.y, e.x, e.y) }; p.close()
    withLift(k) { drawPath(p, Color.Black.copy(alpha = 0.30f * alpha)) }; drawPath(p, Color(0xFF1D2330).copy(alpha = alpha)); val g = k.other; g.rewind(); val gs = listOf(b + l * (h - 0.35) - u * 0.4, b - l * (h - 0.35) - u * 0.4, b - l * (h - 0.35) - u * (TALL - 0.5), b + l * (h - 0.35) - u * (TALL - 0.5)); gs.forEachIndexed { i, q -> val o = v.at(q); if (i == 0) g.moveTo(o.x, o.y) else g.lineTo(o.x, o.y) }; g.close(); drawPath(g, Color(0xFF2F5FA8).copy(alpha = alpha)); drawPath(p, Color(0xFF8FA4C8).copy(alpha = 0.7f * alpha), style = k.pen(1.4f))
    val f = b - l * foot; val tip = f + P.polar(TALL - 0.6, a + 180 + tilt); val s = v.at(f); val e = v.at(tip); drawLine(Hue.gold.copy(alpha = alpha), s, e, 4 * k.d, StrokeCap.Round); val g1 = e.toward(a + tilt + 28, 13 * k.d); val g2 = e.toward(a + tilt - 28, 13 * k.d); val w = k.other; w.rewind(); w.moveTo(g1.x, g1.y); w.lineTo(e.x, e.y); w.lineTo(g2.x, g2.y); drawPath(w, Hue.gold.copy(alpha = alpha), style = k.pen(4f)); drawCircle(Hue.gold.copy(alpha = alpha), 5 * k.d, s) }
private inline fun DrawScope.withLift(k: Kit27, draw: DrawScope.() -> Unit) { drawContext.transform.translate(0f, 4 * k.d); draw(); drawContext.transform.translate(0f, -4 * k.d) }
private fun DrawScope.grain(k: Kit27, at: Offset, deg: Double) { val a = at.toward(deg + 35, 5 * k.d); val b = at.toward(deg + 215, 5 * k.d); drawLine(Color(0x77504030), a + Offset(0f, 2 * k.d), b + Offset(0f, 2 * k.d), 6 * k.d, StrokeCap.Round); drawLine(Hue.ink, a, b, 6.4f * k.d, StrokeCap.Round); drawLine(Color(0xFFFFFDF2), a, b, 4.6f * k.d, StrokeCap.Round) }

/** For a thali on the learner's own table: the arrow stands in the true middle of the glass. */
@Composable private fun Real(k: Kit27, turned: Int, wakes: Modifier, time: () -> Float) = Canvas(wakes.fillMaxSize().testTag("arrow").semantics { contentDescription = "An arrow up the middle of the glass" }) { val d = k.d; val x = size.width / 2; if (turned < 4) { val top = 6 * d; drawLine(Hue.ink, Offset(x, size.height), Offset(x, top + 4 * d), 11 * d); drawLine(Hue.gold, Offset(x, size.height), Offset(x, top + 8 * d), 7 * d); val p = k.path; p.rewind(); p.moveTo(x, top); p.lineTo(x - 30 * d, top + 42 * d); p.lineTo(x, top + 32 * d); p.lineTo(x + 30 * d, top + 42 * d); p.close(); drawPath(p, Hue.gold); drawPath(p, Hue.ink, style = k.pen(2.4f)); drawCircle(Hue.chalk, 7 * d, Offset(x, top + 34 * d + ((time() * 0.3f) % 1f) * -26 * d)) }
    val c = Offset(if (turned < 4) size.width - 62 * d else x, size.height * (if (turned < 4) 0.62f else 0.5f)); val r = if (turned < 4) 50 * d else min(size.width, size.height) * 0.42f; drawCircle(Color(0xFFE6ECF0), r, c); drawCircle(Color(0xFF7D8B96), r, c, style = k.flat(2.4f)); drawCircle(Color(0x667D8B96), r * 0.9f, c, style = k.flat(1.4f)); for (i in 0 until turned) grain(k, c.toward(40.0 + i * 92, r * 0.2f), 40.0 + i * 92); if (turned >= 4) { drawCircle(Hue.thread, r * 0.2f, c, style = k.dashed(2.4f)); home(k, c) } }
