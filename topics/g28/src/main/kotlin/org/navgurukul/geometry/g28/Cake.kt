package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Way 4. A round cake, two people, no ruler. The corner of any sheet of paper finds the fair cut.

private enum class C { EYE, PAPER, AGAIN, SIXTY, PICK, WHY }
/** Where a corner of [w] degrees stands: its foot in direction [p] of the rim, its middle line turned by [s] from the way to the centre. Its edges cross the rim at [a] and [b]. */
internal data class Sheet(val w: Double, val p: Double, val s: Double) { val a get() = norm(p + 180 + 2 * s - w); val b get() = norm(p + 180 + 2 * s + w)
    /** What lies beyond the cut, as part of the cake. */
    val share get() = Rule.share(2 * w)
    fun twist(to: Double) = copy(s = to.coerceIn(-room, room)); val room get() = 82 - w / 2 }
/** "43 to 57": the parts of the cake, in whole hundredths, the smaller one first. */
internal fun parts(share: Double): String { val x = (min(share, 1 - share) * 100).roundToInt(); return "$x to ${100 - x}" }

@Composable
internal fun CakeWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; val deep = stage.depth >= 3
    if (ask) { val q = remember { Make.across(stage.rng, Make.round(stage.rng, stage.world), hidden = false) }; AskView(stage, q) { stage.done(Keep.cake(deep)) } }
    else Table(stage, if (deep) listOf(C.PICK, C.AGAIN, C.WHY) else listOf(C.EYE, C.PAPER, C.AGAIN, C.SIXTY)) { ask = true } }

@Composable
private fun Table(stage: Stage, steps: List<C>, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val lean = remember { stage.pose().lean(stage.rng) }
    var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]; var cuts by remember { mutableIntStateOf(0) }; var cut by remember { mutableStateOf(false) }; val fall by rememberRun(cuts.takeIf { cut }, stage.still, 700)
    var knife by remember { mutableDoubleStateOf(0.72) }; var sheet by remember { mutableStateOf(if (steps[0] == C.PICK) null else Sheet(90.0, lean + 200, 14.0)) }; var moved by remember { mutableStateOf(false) }; var old by remember { mutableStateOf<Sheet?>(null) }; var bet by remember { mutableIntStateOf(-1) }; var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf<String?>(null) }; var held by remember { mutableStateOf(false) }
    val t by rememberFrames(!stage.still, awake); val knifeShare = Rule.share(2 * acos(knife.coerceIn(-0.98, 0.98)) * 180 / PI)
    val apartEnough = old?.let { o -> sheet?.let { s -> val x = norm(o.a - s.a); min(x, 360 - x).let { d -> d > 24 && d < 156 } } } ?: true
    val solved = step == C.WHY && told == "180"
    fun slice() { cut = true; cuts++; buzz(); sound.pop() }
    fun next() { if (nth == steps.lastIndex) { onDone(); return }; nth++; cut = false; moved = false; when (steps[nth]) { C.AGAIN -> { old = sheet; sheet = sheet?.let { it.copy(p = it.p + 4) } }; C.SIXTY -> { old = null; bet = -1; sheet = Sheet(60.0, lean + 160, -10.0) }; else -> Unit } }
    fun slide(by: Double) { sheet = sheet?.let { it.copy(p = norm(it.p + by)) }; moved = true }
    fun twist(by: Double) { val s = sheet ?: return; val n = s.twist(s.s + by); if (n == s) sound.thud() else { sheet = n; moved = true } }
    val cutParts = sheet?.let { parts(it.share) } ?: ""

    val words = when (step) {
        C.EYE -> if (!cut) "Two people, one cake, no ruler. 'Drag the knife' and cut it exactly in half." else if (parts(knifeShare) == "50 to 50") "50 to 50, by eye! Now a way that s'never' misses." else "${parts(knifeShare)}. ${if (abs(knifeShare - 0.5) < 0.04) "A good eye, but not fair yet." else "Somebody would complain."}"
        C.PAPER -> if (!moved) "Any sheet of paper helps. 'Slide' its corner along the rim, or twist it." else if (!cut) "Its edges cross the rim at two dots. Cut from dot to dot." else "s'50 to 50', exactly. And you never looked for the middle."
        C.AGAIN -> if (!cut) (if (!apartEnough) "The cake is whole again, with your cut marked. Move the paper to s'another place'." else "Will this cut be fair, too?") else "Fair again. The two cuts cross in the h'middle' of the cake."
        C.SIXTY -> if (bet < 0) "This paper has a corner of r'60°'. Will it cut the cake in half?" else if (!cut) "You say ${if (bet == 0) "yes" else "no"}. Cut, and see." else "s'$cutParts'. A corner of 60° looks at only a third of the rim, not half."
        C.PICK -> if (sheet == null) "Three paper corners. Which one cuts a round cake s'exactly in half'?" else if (!cut) "Set its corner on the rim, then cut from dot to dot." else if (sheet?.w == 90.0) "s'50 to 50'. The r'square corner' looks at exactly half the rim." else "s'$cutParts': it looks at too ${if ((sheet?.w ?: 0.0) < 90) "little" else "much"} of the rim. Take another corner."
        C.WHY -> if (solved) "h'180°' is a straight line through the middle: the widest cut there is." else if (told != null) (if (told == "90") "r'90°' is the corner of the paper, on the rim. The middle sees twice as much." else "The paper's corner is on the rim: r'90°'. The middle sees twice as much.") else "The corner on the rim is r'90°'. How big is the one at the h'middle'?" }
    Place(words, { Plain(Color(0xFF46525E), Color(0xFF232B33)) }, light = true, high = 134, pad = { when (step) {
        C.EYE -> { if (!cut) Reach { Pick("‹", says = "Knife one way") { knife = (knife - 0.05).coerceIn(-0.9, 0.9); moved = true }; Pick("›", says = "Knife the other way") { knife = (knife + 0.05).coerceIn(-0.9, 0.9); moved = true } }; if (!cut) Go("Cut", moved) { slice(); stage.estimated(Sense.AREA, knifeShare * 100, 50.0) } else Go("Go on") { next() } }
        C.PICK -> { if (sheet == null || cut && sheet?.w != 90.0) Reach { for (w in listOf(60, 90, 120)) Pick("$w°", on = sheet?.w == w.toDouble(), says = "The corner of $w degrees") { sheet = Sheet(w.toDouble(), lean + 200, 8.0); cut = false; moved = false; sound.pop() } } else if (!cut) Moves(::slide, ::twist); if (sheet != null) { if (!cut) Go("Cut here", moved) { slice(); if (sheet?.w == 90.0) sound.good() } else if (sheet?.w == 90.0) Go("Go on") { next() } } }
        C.SIXTY -> if (bet < 0) Reach { Pick("Yes, in half") { bet = 0 }; Pick("No, not in half") { bet = 1 } } else if (!cut) { Moves(::slide, ::twist); Go("Cut here") { slice() } } else { Reach { Sum("60° on the rim: 120° of 360°", 17, Hue.rim) }; Go("Go on") { next() } }
        C.WHY -> if (!solved) Keys(typed, { typed = it }) { told = nice(it.toDouble()); if (told == "180") sound.good() else { typed = ""; sound.thud() } } else { Reach { Sum("∠AOB = 2 × 90° = 180°", 18, Hue.home, true) }; Go("Go on") { next() } }
        else -> { if (!cut) Moves(::slide, ::twist) else Reach { Sum(if (step == C.AGAIN) "every time: 50 to 50" else "50 : 50", 18, on = true) }; if (!cut) Go("Cut here", moved && (step != C.AGAIN || apartEnough)) { slice(); sound.good() } else Go("Go on") { next() } } } }) {
        val size = constraints.box(); val d = k.d; val r = min(size.width / 2 - 50 * d, size.height / 2 - 50 * d); val o = Offset(size.width / 2 + (if (step == C.EYE) 12 else 0) * d, size.height / 2 + (if (step == C.EYE) -8 else 0) * d); val grab = remember { IntArray(1) }
        Canvas(Modifier.fillMaxSize().testTag("cake").wakes(awake).semantics { contentDescription = if (step == C.EYE) "A round cake with a knife across it. The parts are ${if (cut) parts(knifeShare) else "not known yet"}" else "A round cake" + (sheet?.let { " with a paper corner of ${nice(it.w)} degrees on its rim" + if (cut) ". The cut parts it $cutParts" else "" } ?: "") }
            .fingerFor(Triple(nth, cut, bet), onDown = { q -> val s = sheet; grab[0] = 0; if (cut || step == C.WHY || step == C.SIXTY && bet < 0) false else if (step == C.EYE) { grab[0] = 1; true } else if (s == null) false else { val foot = o.toward(s.p, r + 24 * d); grab[0] = if (near(q, foot, 52 * d)) 2 else if ((q - o).getDistance() < r + 30 * d) 3 else 0; held = grab[0] == 2; grab[0] > 0 } },
                onMove = { q, by -> when (grab[0]) { 1 -> { val n = Offset.Zero.toward(lean, 1f); knife = (knife + (by.x * n.x + by.y * n.y) / r).coerceIn(-0.9, 0.9); moved = true }; 2 -> { sheet = sheet?.copy(p = o.dirTo(q)); moved = true }; 3 -> { val s = sheet; if (s != null) { val f = o.toward(s.p, r); if ((q - f).getDistance() > 30 * d) sheet = s.twist(s.s + way(f.dirTo(q - by), f.dirTo(q))); moved = true } } } }, onUp = { _, _ -> held = false })) {
            val s = sheet; board(k, o, r)
            if (step == C.EYE) { val c = 2 * acos(knife) * 180 / PI; if (cut) { halves(k, o, r, lean - c / 2, c, fall, knifeShare) } else { cake(k, o, r); val at = o.toward(lean, (knife * r).toFloat()); blade(k, at, lean + 90, r) } }
            else { if (cut && s != null) halves(k, o, r, s.a, 2 * s.w, if (step == C.AGAIN || step == C.WHY) 0f else fall, if (step == C.WHY) null else s.share) else cake(k, o, r)
                old?.let { q -> dashedCut(k, o.toward(q.a, r), o.toward(q.b, r)) }
                if (s != null) { val f = o.toward(s.p, r); val a = o.toward(s.a, r); val b = o.toward(s.b, r); val fade = if (cut) 1 - fall else 1f; if (fade > 0) paper(k, f, s, r, fade)
                    if (!cut) { drawLine(Color.White.copy(alpha = 0.9f), a, b, 2.4f * d, StrokeCap.Round, k.dash) } else if (step == C.AGAIN || step == C.WHY) drawLine(Color(0xFF6B2E20), a, b, 4 * d, StrokeCap.Round)
                    for (x in listOf(a, b)) { drawCircle(Color.White, 8 * d, x); drawCircle(Hue.goldDark, 5.6f * d, x) }
                    if (step == C.WHY) { drawLine(Hue.home, o, a, 4 * d, StrokeCap.Round); drawLine(Hue.home, o, b, 4 * d, StrokeCap.Round); corner(k, o, s.a, 2 * s.w, Hue.home, 30f, if (solved) "180°" else if (typed.isEmpty()) "?" else "$typed°"); tag(k, "A", o.toward(s.a, r + 18 * d), Hue.ink); tag(k, "B", o.toward(s.b, r + 18 * d), Hue.ink) }
                    if (step == C.WHY || cut && step == C.AGAIN && old != null) home(k, o, away = if (step == C.WHY) s.p + 35 else s.p + 180)
                    if (!cut && step != C.WHY) { val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat(); val g = o.toward(s.p, r + 24 * d); if (!moved || held) drawCircle(Hue.homeLight.copy(alpha = 0.18f + 0.2f * beat), 28 * d, g); grip(k, g) } } } } } }

@Composable private fun Moves(slide: (Double) -> Unit, twist: (Double) -> Unit) = Reach { Pick("‹", says = "Slide the corner one way") { slide(15.0) }; Pick("↺", says = "Twist the paper left") { twist(10.0) }; Pick("↻", says = "Twist the paper right") { twist(-10.0) }; Pick("›", says = "Slide the corner the other way") { slide(-15.0) } }

private val CRUMBS = Random(5).let { r -> List(64) { floatArrayOf(r.nextFloat() * 360, kotlin.math.sqrt(r.nextFloat()) * 0.9f, r.nextFloat() * 180, r.nextInt(4).toFloat()) } }
private val SUGAR = listOf(Color(0xFFE4572E), Color(0xFF3E8E7E), Color(0xFFF3A712), Color(0xFF7A4FB5))
private fun DrawScope.board(k: Kit28, o: Offset, r: Float) { drawCircle(Color.Black.copy(alpha = 0.30f), r + 15 * k.d, o + Offset(0f, 6 * k.d)); drawCircle(Color(0xFFD9E1E6), r + 14 * k.d, o); drawCircle(Color(0xFFF7FAFB), r + 11 * k.d, o) }
/** Icing with sugar strewn at random: nothing on it tells where the middle is. */
private fun DrawScope.cake(k: Kit28, o: Offset, r: Float) { drawCircle(Color(0xFFB9735A), r, o + Offset(0f, 4 * k.d)); drawCircle(Color(0xFFE79A8C), r, o); drawCircle(Color(0xFFFBD3CB), r - 6 * k.d, o); for (c in CRUMBS) { val at = o.toward(c[0].toDouble(), c[1] * r); val e = Offset.Zero.toward(c[2].toDouble(), 3.4f * k.d); drawLine(SUGAR[c[3].toInt()], at - e, at + e, 2.4f * k.d, StrokeCap.Round) } }
/** The two parts, moved a little from each other, each with its share. */
private fun DrawScope.halves(k: Kit28, o: Offset, r: Float, from: Double, by: Double, fall: Float, share: Double?) { val n = from + by / 2; val e = easy(fall) * 11 * k.d; val box = Rect(o.x - r - 20 * k.d, o.y - r - 20 * k.d, o.x + r + 20 * k.d, o.y + r + 20 * k.d)
    for (one in listOf(true, false)) { val by1 = if (one) by else 360 - by; val from1 = if (one) from else from + by; val g = Offset.Zero.toward(if (one) n else n + 180, e); val p = k.path; p.rewind(); val s = o.toward(from1, r); p.moveTo(s.x, s.y); val q = Rect(o.x - r, o.y - r, o.x + r, o.y + r); p.arcTo(q, -from1.toFloat(), -by1.toFloat(), false); p.close()
        translate(g.x, g.y) { clipPath(p) { cake(k, o, r) }; drawPath(p, Color(0xFF8C4433), style = k.pen(2f)) }
        if (share != null && fall > 0.6f) { val x = (share * 100).roundToInt(); val deep = r * (if (by1 < 180) cos(by1 * PI / 360) + (1 - cos(by1 * PI / 360)) * 0.55 else 0.45).toFloat(); if (box.width > 0) tag(k, "${if (one) x else 100 - x}", o.toward(if (one) n else n + 180, deep) + g, Hue.ink, 24f, Hue.snow) } } }
private fun DrawScope.dashedCut(k: Kit28, a: Offset, b: Offset) = drawLine(Color(0xFF8C4433), a, b, 3 * k.d, StrokeCap.Round, k.dash)
private fun DrawScope.blade(k: Kit28, at: Offset, dir: Double, r: Float) { val a = at.toward(dir, r * 1.12f); val b = at.toward(dir + 180, r * 1.12f); val h = b.toward(dir + 180, 34 * k.d); drawLine(Color.Black.copy(alpha = 0.25f), a + Offset(2 * k.d, 5 * k.d), h + Offset(2 * k.d, 5 * k.d), 7 * k.d, StrokeCap.Round); drawLine(Color(0xFF9FB0BC), a, b, 7 * k.d, StrokeCap.Round); drawLine(Color.White, a, b, 2.6f * k.d, StrokeCap.Round); drawLine(Hue.goDark, b, h, 13 * k.d, StrokeCap.Round); drawLine(Color(0xFF12897F), b, h, 9 * k.d, StrokeCap.Round); grip(k, at) }
/** A corner of baking paper: the cake shows through it. */
private fun DrawScope.paper(k: Kit28, f: Offset, s: Sheet, r: Float, alpha: Float) { val m = s.p + 180 + s.s; val long = r * 2.02f; val a = f.toward(m - s.w / 2, long); val b = f.toward(m + s.w / 2, long); val p = k.path; p.rewind(); p.moveTo(f.x, f.y); p.lineTo(a.x, a.y); if (s.w >= 90) { val c = f + (a - f) + (b - f); if (s.w == 90.0) p.lineTo(c.x, c.y) }; p.lineTo(b.x, b.y); p.close()
    drawPath(p, Color.White.copy(alpha = 0.50f * alpha)); drawPath(p, Color(0xFFB9C4CC).copy(alpha = alpha), style = k.pen(1.4f)); drawLine(Color.White.copy(alpha = alpha), f, a, 3.4f * k.d, StrokeCap.Round); drawLine(Color.White.copy(alpha = alpha), f, b, 3.4f * k.d, StrokeCap.Round); drawLine(Hue.rim.copy(alpha = alpha), f, a, 1.7f * k.d, StrokeCap.Round); drawLine(Hue.rim.copy(alpha = alpha), f, b, 1.7f * k.d, StrokeCap.Round)
    if (alpha > 0.5f) corner(k, f, m - s.w / 2, s.w, Hue.rim, 28f, deg(s.w), 0.20f, 16f) }
