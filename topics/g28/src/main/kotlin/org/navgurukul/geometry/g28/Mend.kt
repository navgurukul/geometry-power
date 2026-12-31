package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// Eight repairs. Each lets the wrong rule meet the one thing that breaks it, and then asks a question in which it would show again.

@Composable
internal fun Mend(stage: Stage, bug: String) { var step by remember { mutableIntStateOf(0) }; val next = { step++; Unit }
    val shows = if (bug == Bug.FOUR) 2 else 1
    if (step >= shows) { val q = remember { Make.forBug(stage.rng, bug, stage.world) }; AskView(stage, q) { stage.done(Keep.mend(bug)) }; return }
    when (bug) { Bug.OTHER -> LayTwice(stage, next); Bug.SAME -> SlideIn(stage, next); Bug.SUM -> OpenUp(stage, next); Bug.SMALL -> Tray(stage, remember { listOf(Coat(Wet.SMALL, 260.0, 312.0)) }, next)
        Bug.NEAR -> StackUp(stage, next); Bug.OPP -> SideBySide(stage, next); Bug.THROUGH -> UnderTheCoin(stage, next); else -> if (step == 0) Swim(stage, Pool.LEAN, first = true, seen = 0, onDone = next) else PullPost(stage, next) } }

/** A plain ring for a repair: a soft plate on coloured paper. */
private fun DrawScope.plate(k: Kit28, o: Offset, r: Float, c: Color = Color(0xFFFFFDF6)) { drawCircle(Color.Black.copy(alpha = 0.13f), r + 4 * k.d, o + Offset(0f, 4 * k.d)); drawCircle(c, r + 4 * k.d, o); drawCircle(Hue.ink.copy(alpha = 0.75f), r, o, style = k.flat(3f)) }
private fun DrawScope.limbs(k: Kit28, v: Offset, a: Offset, b: Offset, c: Color, wide: Float = 3.4f) { drawLine(c, v, a, wide * k.d, StrokeCap.Round); drawLine(c, v, b, wide * k.d, StrokeCap.Round) }
/** A corner cut out of card, that can be lifted. */
private fun DrawScope.card(k: Kit28, at: Offset, from: Double, by: Double, r: Float, color: Color, label: String? = null, up: Boolean = false) { if (up) slice(at + Offset(2 * k.d, 5 * k.d), r, from, by, Color.Black.copy(alpha = 0.18f)); slice(at, r, from, by, color); val m = Color.White.copy(alpha = 0.9f); bow(at, r - 3 * k.d, from + 2, by - 4, m.copy(alpha = 0.5f), k.pen(1.4f)); for (e in listOf(from, from + by)) drawLine(m, at, at.toward(e, r), 2 * k.d, StrokeCap.Round); if (label != null) tag(k, label, at.toward(from + by / 2, r * 0.62f), Hue.rim, 15f) }
private fun pulse(t: Float, still: Boolean) = if (still) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat()

/** `other-way-double`: is the corner on the rim the bigger one? Lay it into the middle, as often as it goes. */
@Composable
private fun LayTwice(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.pose().lean(stage.rng) }; val c = 100.0; val p = 196.0
    var laid by remember { mutableIntStateOf(0) }; var carry by remember { mutableStateOf<Offset?>(null) }; val fly by rememberRun(laid.takeIf { it > 0 }, stage.still, 480); fun lay() { if (laid < 2) { laid++; if (laid == 2) sound.good() else sound.pop(); buzz() } }
    Place(when (laid) { 0 -> "Which is bigger, the corner at h'O' or at r'P'? 'Lift P's corner' over to O."; 1 -> "It goes in, and there is still room. Lay it once more."; else -> "r'P's corner' fits into the h'middle' twice. So the rim has half, not double." }, { Paper(Color(0xFFDDEBDC), Color(0x33527A55)) }, high = 134, pad = { if (laid < 2) Pick("Lay it at O") { lay() } else { Reach { Sum("∠AOB = 2 × ∠APB", 19, Hue.home, true) }; Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 30 * d; val a = o.toward(turn - c / 2, r); val b = o.toward(turn + c / 2, r); val pp = o.toward(turn + p, r); val (x, y) = arms(pp, a, b); val e = norm(y - x)
        Canvas(Modifier.fillMaxSize().testTag("lay").wakes(awake).semantics { contentDescription = "A ring. The corner at the middle holds $laid copies of the corner on the rim" }.fingerFor(laid, onDown = { q -> if (laid < 2 && near(q, pp.toward(x + e / 2, 40 * d), 58 * d)) { carry = q; true } else false }, onMove = { q, _ -> carry = q }, onUp = { q, tapped -> if (tapped || near(q, o, r * 0.55f)) lay(); carry = null })) {
            plate(k, o, r); limbs(k, pp, a, b, Hue.rim); limbs(k, o, a, b, Hue.home); corner(k, o, turn - c / 2, c, Hue.home, 62f, null, 0.10f); val w = 58 * d
            for (i in 0 until laid) { val f = if (i == laid - 1) easy(fly) else 1f; card(k, mix(pp, o, f), x + (way(x, turn - c / 2 + i * e)) * f, e, w, Color(0xFFE4745C), up = f < 1) }; card(k, pp, x, e, w, Color(0xFFE4745C).copy(alpha = if (laid == 2) 0.6f else 1f)); carry?.let { card(k, it.toward(x + e / 2 + 180, w * 0.55f), x, e, w, Color(0xFFE4745C), up = true) }
            if (laid == 0 && carry == null) drawCircle(Hue.go.copy(alpha = 0.10f + 0.14f * pulse(t, stage.still || awake.asleep)), 40 * d, pp.toward(x + e / 2, 34 * d))
            dot(k, a, "A", turn - c / 2); dot(k, b, "B", turn + c / 2); dot(k, pp, "P", turn + p, Hue.rim); home(k, o, away = turn + 180 + 50) } } }

/** `same-as-middle`: slide the corner from the rim to the middle without letting it open. */
@Composable
private fun SlideIn(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = remember { stage.pose().lean(stage.rng) }; val c = 110.0; val e = c / 2
    var s by remember { mutableFloatStateOf(0f) }; var goal by remember { mutableFloatStateOf(0f) }; var held by remember { mutableStateOf(false) }; val done = s >= 1f; fun put(x: Float) { val was = s; s = x.coerceIn(0f, 1f); if (s >= 1f && was < 1f) { buzz(); sound.thud() } }
    val t by rememberFrames(!stage.still, awake) { dt -> if (!held && goal > s) { put(min(goal, s + dt * 1.2f)); awake.stir() } }
    Place(if (done) "Still r'55°': it leaves half of the h'middle' empty. O needs twice as much." else if (s > 0) "It stays r'55°'. Go on, to O." else "Are both corners the same? 'Slide' P's corner to O, stiff as it is.", { Paper(Color(0xFFF7DFE6), Color(0x33A65A74)) }, high = 134, pad = { if (!done) Pick("Slide it in") { goal = min(1f, s + 0.51f); if (stage.still) put(goal) } else { Reach { Sum("110° = 2 × 55°", 19, Hue.home, true) }; Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 30 * d; val a = o.toward(turn - c / 2, r); val b = o.toward(turn + c / 2, r); val pp = o.toward(turn + 180, r); val at = mix(pp, o, s)
        Canvas(Modifier.fillMaxSize().testTag("slide").wakes(awake).semantics { contentDescription = "A corner of 55 degrees, ${Math.round(s * 100)} hundredths of the way from the rim to the middle" }.fingerFor(done, onDown = { q -> if (!done && near(q, at, 64 * d)) { held = true; goal = 0f; true } else false }, onMove = { _, by -> val u = Offset.Zero.toward(turn, 1f); put(s + (by.x * u.x + by.y * u.y) / r) }, onUp = { _, _ -> held = false })) {
            plate(k, o, r); drawLine(Hue.ink.copy(alpha = 0.3f), pp, o, 2 * d, StrokeCap.Round, k.dash); limbs(k, pp, a, b, Hue.rim.copy(alpha = 0.35f)); limbs(k, o, a, b, Hue.home); corner(k, o, turn - c / 2, c, Hue.home, 74f, null, 0.14f)
            if (done) for (q in listOf(-1, 1)) tag(k, "empty", o.toward(turn + q * (e / 2 + (c - e) / 4 - 4), 108 * d), Hue.home, 14f); card(k, at, turn - e / 2, e, 66 * d, Color(0xFFE4745C), "55°", up = s > 0 && !done)
            if (!done) { val g = at.toward(turn + 180, 0f); drawCircle(Hue.go.copy(alpha = if (held) 0.3f else 0.12f + 0.16f * pulse(t, stage.still || awake.asleep)), 27 * d, g); grip(k, g, 13f) }; dot(k, a, "A", turn - c / 2); dot(k, b, "B", turn + c / 2); if (s > 0.2f) dot(k, pp, "P", turn + 180, Hue.rim); if (done) home(k, o, away = turn + 180) else drawCircle(Hue.home, 5.5f * d, o) } } }

/** `makes-180`: if the two made a fixed sum, one would shrink while the other grows. Open them and look. */
@Composable
private fun OpenUp(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.pose().lean(stage.rng) }
    var c by remember { mutableDoubleStateOf(60.0) }; var seen by remember { mutableStateOf(listOf(60)) }; var held by remember { mutableStateOf(false) }; fun put(x: Double) { c = x.coerceIn(36.0, 164.0); val n = (Math.round(c / 4) * 4).toInt(); if (seen.all { abs(it - n) >= 36 } && seen.size < 3) { seen = seen + n; sound.pop() } }; val done = seen.size == 3; val n = Math.round(c / 2).toInt()
    Place(if (done) "The sum changes every time. But the h'middle' is always s'twice' the r'rim'." else if (seen.size == 1 && c == 60.0) "Is the sum always the same? 'Pull A and B apart', and watch both." else "Both change. Try a very s'different' opening, too.", { Paper(Color(0xFFDDE6F5), Color(0x334A6AA5)) }, high = 190, pad = { Reach { for (x in seen) Sum("${x / 2}° + $x° = ${x / 2 + x}°", 15) }; if (!done) Reach { Pick("Closer", says = "Bring A and B closer") { put(c - 20) }; Pick("Wider", says = "Pull A and B apart") { put(c + 20) } }; Go("Go on", done, onClick = onDone) }) {
        val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 32 * d; val a = o.toward(turn - c / 2, r); val b = o.toward(turn + c / 2, r); val pp = o.toward(turn + 188, r); val (x, y) = arms(pp, a, b)
        Canvas(Modifier.fillMaxSize().testTag("open").wakes(awake).semantics { contentDescription = "The corner on the rim is $n degrees, the one at the middle ${2 * n}" }.fingerFor(done, onDown = { q -> held = near(q, a, 54 * d) || near(q, b, 54 * d); held && !done }, onMove = { q, _ -> put(2 * abs(way(turn, o.dirTo(q)))) }, onUp = { _, _ -> held = false })) {
            plate(k, o, r); bow(o, r, turn - c / 2, c, Hue.gold, k.flat(7f)); limbs(k, pp, a, b, Hue.rim); limbs(k, o, a, b, Hue.home); corner(k, pp, x, norm(y - x), Hue.rim, 42f, "$n°", size = 18f); corner(k, o, turn - c / 2, c, Hue.home, 34f, "${2 * n}°", size = 18f); dot(k, pp, "P", turn + 188, Hue.rim); home(k, o, null)
            for ((e, g) in listOf(a to turn - c / 2, b to turn + c / 2)) { if (!done) drawCircle(Hue.go.copy(alpha = 0.12f + 0.16f * pulse(t, stage.still || awake.asleep)), 26 * d, e); if (!done) grip(k, e, 13f) else dot(k, e); tag(k, if (e == a) "A" else "B", e.toward(g, 24 * d), Hue.ink, 16f) } } } }

/** `nearer-is-wider`: take copies of the corner at three places, one of them close to A, and lay them on each other. */
@Composable
private fun StackUp(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.pose().lean(stage.rng) }; val c = 104.0; val e = c / 2
    var p by remember { mutableDoubleStateOf(180.0) }; var got by remember { mutableStateOf(listOf<Double>()) }; var held by remember { mutableStateOf(false) }; val fly by rememberRun(got.size.takeIf { it > 0 }, stage.still, 560); fun put(x: Double) { p = norm(x).coerceIn(c / 2 + 9, 360 - c / 2 - 9) }
    val shy = min(p - c / 2, 360 - c / 2 - p); val close = got.any { min(it - c / 2, 360 - c / 2 - it) < 24 }; val done = got.size == 3 && close; val room = got.none { abs(it - p) < 20 } && (got.size < 2 || close || shy < 24)
    fun take() { if (!room || got.size >= 3) return; got = got + p; sound.pop(); buzz() }
    Place(if (done) "All three lie exactly on each other. Near to A means s'far from B'." else if (got.isEmpty()) "Does the corner open when it comes near A or B? 'Cut a copy' here first." else if (!close) "Now 'slide P right up to A or B', and cut a copy there." else "They match. Cut one more, anywhere.", { Paper(Color(0xFFF4E7C8), Color(0x33A67C2C)) }, high = 134, pad = { if (!done) Reach { Pick("‹", says = "Slide P one way") { put(p + 32) }; Pick("Cut a copy", enabled = room) { take() }; Pick("›", says = "Slide P the other way") { put(p - 32) } } else { Reach { Sum("∠APB = ∠AQB = ∠ARB", 18, Hue.rim, true) }; Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); val d = k.d; val r = min(size.width / 2 - 34 * d, size.height / 2 - 58 * d); val o = Offset(size.width / 2, r + 34 * d); val a = o.toward(turn - c / 2, r); val b = o.toward(turn + c / 2, r); val pp = o.toward(turn + p, r); val pile = Offset(size.width / 2 - 34 * d, size.height - 34 * d)
        Canvas(Modifier.fillMaxSize().testTag("stack").wakes(awake).semantics { contentDescription = "P sees A and B at a corner of ${nice(e)} degrees. ${got.size} copies lie on the pile" }.fingerFor(done, onDown = { q -> if (!done && near(q, pp, 62 * d)) { held = true; true } else false }, onMove = { q, _ -> put(o.dirTo(q) - turn) }, onUp = { _, _ -> held = false })) {
            plate(k, o, r); bow(o, r, turn - c / 2, c, Hue.gold, k.flat(7f)); for ((i, g) in got.withIndex()) { val q = o.toward(turn + g, r); limbs(k, q, a, b, Hue.rim.copy(alpha = 0.28f), 2f); dot(k, q, "PQR"[i].toString(), turn + g, Hue.rim) }
            if (!done) { val (x, y) = arms(pp, a, b); limbs(k, pp, a, b, Hue.rim); card(k, pp, x, norm(y - x), 50 * d, Color(0xFFE4745C)); drawCircle(Hue.go.copy(alpha = if (held) 0.3f else 0.12f + 0.16f * pulse(t, stage.still || awake.asleep)), 26 * d, pp); grip(k, pp, 13f) }
            dot(k, a, "A", turn - c / 2); dot(k, b, "B", turn + c / 2)
            for ((i, g) in got.withIndex()) { val q = o.toward(turn + g, r); val (x, _) = arms(q, a, b); val f = if (i == got.lastIndex) easy(fly) else 1f; card(k, mix(q, pile, f), x + way(x, 8.0) * f, e, 50 * d + 18 * d * f, Color(0xFFE4745C).copy(alpha = 0.62f), up = i == 0) } ; if (got.isNotEmpty() && fly >= 1f) tag(k, "52°", pile.toward(8 + e / 2, 84 * d), Hue.rim, 17f) } } }

/** `opposite-same`: cut out both opposite corners and lay them side by side. */
@Composable
private fun SideBySide(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.pose().lean(stage.rng) }
    var c by remember { mutableDoubleStateOf(100.0) }; var laid by remember { mutableIntStateOf(0) }; var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; val fly by rememberRun(laid.takeIf { it > 0 }, stage.still, 560); val e = c / 2; val done = laid == 2 && moved
    fun lay() { if (laid < 2) { laid++; if (laid == 2) sound.good() else sound.pop(); buzz() } }; fun put(x: Double) { val n = (Math.round(x.coerceIn(50.0, 270.0) / 2) * 2).toDouble(); if (abs(n - c) >= 1) { c = n }; if (abs(c - 100) >= 44) moved = true }
    Place(when { laid == 0 -> "Are the corners at A and C the same? 'Cut them out' and see."; laid == 1 -> "One lies on the line. Now the other one, s'next to it'."; !moved -> "Not equal, but s'a straight edge'. 'Pull B or D': does it stay straight?"; else -> "One grows, one shrinks: always r'180°'. Together they see s'the whole rim'." }, { Paper(Color(0xFFE6DFF3), Color(0x33664E9A)) }, high = 134, pad = { if (laid < 2) Pick("Cut out a corner") { lay() } else { Flank({ if (!done) Pick("Closer", says = "Bring B and D closer") { put(c - 25) } }, { if (!done) Pick("Wider", says = "Pull B and D apart") { put(c + 25) } }) { Sum("${nice(e)}° + ${nice(180 - e)}° = 180°", 18, Hue.rim, true) }; Go("Go on", done, onClick = onDone) } }) {
        val size = constraints.box(); val d = k.d; val r = min(size.width / 2 - 34 * d, size.height / 2 - 60 * d); val o = Offset(size.width / 2, r + 32 * d); val b = o.toward(turn - c / 2, r); val dd = o.toward(turn + c / 2, r); val a = o.toward(turn + 176, r); val cc = o.toward(turn + 5, r); val base = Offset(size.width / 2, size.height - 18 * d); val w = 58 * d
        Canvas(Modifier.fillMaxSize().testTag("beside").wakes(awake).semantics { contentDescription = "Four corners on a ring. A has ${nice(e)} degrees, C has ${nice(180 - e)}" }.fingerFor(laid to done, onDown = { q -> if (laid < 2 && (near(q, a, 60 * d) || near(q, cc, 60 * d))) { lay(); true } else if (laid == 2 && !done && (near(q, b, 54 * d) || near(q, dd, 54 * d))) { held = true; true } else false }, onMove = { q, _ -> if (held) put(2 * abs(way(turn, o.dirTo(q)))) }, onUp = { _, _ -> held = false })) {
            plate(k, o, r); drawPath(k.path.apply { rewind(); moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(cc.x, cc.y); lineTo(dd.x, dd.y); close() }, Color.White); drawPath(k.path, Hue.ink, style = k.pen(3f)); val (x, y) = arms(a, b, dd); val (x2, y2) = arms(cc, b, dd); val ea = norm(y - x); val ec = norm(y2 - x2); card(k, a, x, ea, 40 * d, Color(0xFFE4745C)); card(k, cc, x2, ec, 40 * d, Color(0xFFEFB04A)); corner(k, a, x, ea, Hue.rim, 34f, deg(e), 0f); corner(k, cc, x2, ec, Hue.goldDark, 34f, deg(180 - e), 0f)
            if (laid > 0) drawLine(Hue.ink.copy(alpha = 0.5f), base - Offset(96 * d, 0f), base + Offset(96 * d, 0f), 2.4f * d, StrokeCap.Round)
            if (laid > 0) { val f = if (laid == 1) easy(fly) else 1f; card(k, mix(a, base, f), x + way(x, 0.0) * f, ea, w, Color(0xFFE4745C), if (f >= 1) deg(e) else null, up = f < 1) }; if (laid > 1) { val f = easy(fly); card(k, mix(cc, base, f), x2 + way(x2, ea) * f, ec, w, Color(0xFFEFB04A), if (f >= 1) deg(180 - e) else null, up = f < 1) }
            for ((q, n) in listOf(b to "B", dd to "D")) { if (laid == 2 && !done) { drawCircle(Hue.go.copy(alpha = 0.12f + 0.16f * pulse(t, stage.still || awake.asleep)), 26 * d, q); grip(k, q, 13f) } else dot(k, q); tag(k, n, q.toward(o.dirTo(q), 24 * d), Hue.ink, 16f) }; dot(k, a, "A", o.dirTo(a), Hue.rim); dot(k, cc, "C", o.dirTo(cc), Hue.goldDark) } } }

/** `looks-through-middle`: a coin lies on the middle, and a string runs across. Does it go through? */
@Composable
private fun UnderTheCoin(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val t by rememberFrames(!stage.still, awake); val turn = remember { stage.pose().lean(stage.rng) }
    var bet by remember { mutableIntStateOf(-1) }; var up by remember { mutableStateOf(false) }; val lift by rememberRun(true.takeIf { up }, stage.still, 700); var b by remember { mutableDoubleStateOf(204.0) }; var held by remember { mutableStateOf(false) }; val hit = b == 180.0; val e = b / 2; val done = hit && !held
    fun put(x: Double) { val was = b; b = x.coerceIn(150.0, 215.0).let { if (abs(it - 180) < 1.6) 180.0 else it }; if (b == 180.0 && was != 180.0) { buzz(); sound.note(523.3) } }
    Place(when { bet < 0 -> "A coin hides the h'middle' of the ring. Is the corner at P r'90°'?"; !up -> "Nobody told us where the middle is. 'Lift the coin'."; !hit -> if (b == 204.0) "AB h'misses' the middle: P has ${nice(e)}°. 'Pull B' until it goes through." else "${nice(Math.round(e).toDouble())}°. Pull B until the string goes through h'O'."; else -> "Only now it is r'90°'. Long is not enough: AB must go s'through O'." }, { Paper(Color(0xFFD8ECEC), Color(0x33327C80)) }, high = 134, pad = { when { bet < 0 -> Reach { Pick("Yes, 90°") { bet = 0 }; Pick("I can't tell") { bet = 1 } }; !up -> Go("Lift the coin") { up = true; sound.pop() }; else -> { Reach { if (!done) Pick("‹", says = "Pull B one way") { put(b + 8) }; Sum("∠APB = ${nice(Math.round(e).toDouble())}°", 18, Hue.rim, hit); if (!done) Pick("›", says = "Pull B the other way") { put(b - 8) } }; Go("Go on", done, onClick = onDone) } } }) {
        val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 30 * d; val a = o.toward(turn, r); val bb = o.toward(turn + b, r); val pp = o.toward(turn + 285, r); val coin = o + Offset(0.42f * r, -0.72f * r) * easy(lift) * 1.1f
        Canvas(Modifier.fillMaxSize().testTag("coin").wakes(awake).semantics { contentDescription = "A ring with a string AB. " + if (up) "The string ${if (hit) "goes through the middle" else "misses the middle"}" else "A coin hides the middle" }.fingerFor(Triple(bet, up, done), onDown = { q -> if (bet >= 0 && !up && near(q, o, 40 * d)) { up = true; sound.pop(); true } else if (up && !done && near(q, bb, 60 * d)) { held = true; true } else false }, onMove = { q, _ -> if (held) put(norm(o.dirTo(q) - turn)) }, onUp = { _, _ -> held = false })) {
            plate(k, o, r); val (x, y) = arms(pp, a, bb); limbs(k, pp, a, bb, Hue.rim); drawLine(Hue.ink, a, bb, 3.4f * d, StrokeCap.Round); corner(k, pp, x, norm(y - x), Hue.rim, 30f, if (!up) "?" else if (lift >= 1f) deg(Math.round(e).toDouble()) else null, size = 18f); if (up) home(k, o, away = turn + 100)
            if (lift < 1f) { drawCircle(Color.Black.copy(alpha = 0.2f), 25 * d, coin + Offset(0f, (3 + 8 * lift) * d)); drawCircle(Color(0xFFB5862B).copy(alpha = 1 - part(lift, 0.7f, 1f)), 25 * d, coin); drawCircle(Color(0xFFEBC766).copy(alpha = 1 - part(lift, 0.7f, 1f)), 21 * d, coin); drawCircle(Color(0xFFB5862B).copy(alpha = 1 - part(lift, 0.7f, 1f)), 14 * d, coin, style = k.pen(1.8f)) }
            dot(k, a, "A", turn); if (up && !done) { drawCircle(Hue.go.copy(alpha = if (held) 0.3f else 0.12f + 0.16f * pulse(t, stage.still || awake.asleep)), 26 * d, bb); grip(k, bb, 13f); tag(k, "B", bb.toward(turn + b, 25 * d), Hue.ink, 16f) } else dot(k, bb, "B", turn + b); dot(k, pp, "P", turn + 285, Hue.rim) } } }
