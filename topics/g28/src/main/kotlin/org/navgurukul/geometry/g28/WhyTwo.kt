package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Reason
import org.navgurukul.geometry.core.geo.Reasoner
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// Way 6. Cut paper. One extra line makes two triangles with two equal sides each, and the twice falls out of them.

/** The figure of the proof and what may be used on it: everything but the rules that are to be proved. */
internal object Proof {
    val RULES = Reason.all - setOf(Reason.CENTRE, Reason.SAME_ARC, Reason.HALF_CIRCLE, Reason.CYCLIC, Reason.SAME_ARC_BACK, Reason.CYCLIC_BACK, Reason.HALF_CIRCLE_BACK, Reason.TANGENT_CHORD)
    /** A ring with middle O, the corner APB on it, and D where the line PO comes out. */
    fun figure(p: Double, a: Double, b: Double) = Figure().free("O", P.O).free("P", P.polar(1.0, p)).circle("k", "O", "P").on("A", "k", a).on("B", "k", b).meet("D", "PO", "k", 1).join("PA").join("PB").join("OA").join("OB").join("PD")
    /** The corners one can point at, with their names. */
    val SPOTS = listOf("OPA", "OAP", "POA", "OPB", "OBP", "POB")
    /** Which pairs of those must be equal, however the figure is pulled. */
    fun pairs(r: Reasoner): Set<Set<String>> { val out = HashSet<Set<String>>(); for (i in SPOTS.indices) for (j in 0 until i) if (Fact.read("∠${SPOTS[i]} = ∠${SPOTS[j]}")?.let(r::follows) == true) out += setOf(SPOTS[i], SPOTS[j]); return out }
    val KNOWN = setOf(setOf("OPA", "OAP"), setOf("OPB", "OBP"))
}
private enum class Y { LINE, SAME, OUTSIDE, PULL, LESS, STRAIGHT }

@Composable
internal fun WhyWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; val deep = stage.depth >= 4
    if (ask) { val q = remember { Make.spoke(stage.rng, Make.round(stage.rng, stage.world), back = false, short = deep) }; AskView(stage, q) { stage.done(Keep.why(deep)) } }
    else Paperwork(stage, if (deep) listOf(Y.LINE, Y.SAME, Y.LESS, Y.PULL, Y.STRAIGHT) else listOf(Y.LINE, Y.SAME, Y.OUTSIDE, Y.PULL, Y.STRAIGHT), deep) { ask = true } }

@Composable
private fun Paperwork(stage: Stage, steps: List<Y>, deep: Boolean, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = remember { stage.pose().lean(stage.rng) }
    var nth by remember { mutableIntStateOf(0) }; val step = steps[nth]; val t by rememberFrames(!stage.still, awake)
    // P stands at the top; A and B lie below. At depth 4 the middle is outside the corner, and one part must be taken away.
    var pp by remember { mutableDoubleStateOf(if (deep) 30.0 else 82.0) }; var aa by remember { mutableDoubleStateOf(if (deep) 266.0 else 208.0) }; var bb by remember { mutableDoubleStateOf(if (deep) 334.0 else 330.0) }
    var line by remember { mutableStateOf(false) }; var wrong by remember { mutableIntStateOf(-1) }; var trace by remember { mutableStateOf<Offset?>(null) }; var first by remember { mutableStateOf<String?>(null) }; var pairs by remember { mutableStateOf(setOf<Set<String>>()) }; var missed by remember { mutableStateOf<String?>(null) }
    var put by remember { mutableStateOf(setOf<String>()) }; var flying by remember { mutableStateOf<String?>(null) }; val fly by rememberRun(flying, stage.still, 620); var crossed by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf<String?>(null) }; var held by remember { mutableStateOf(false) }
    var truths by remember { mutableStateOf(Proof.KNOWN) }
    // Any two corners may be tapped: what must be equal is worked out from the figure, without the rules that are to be proved.
    LaunchedEffect(Unit) { val a = aa; val b = bb; val p = pp; truths = withContext(Dispatchers.Default) { runCatching { Proof.figure(p, a, b).let { Proof.pairs(Reasoner(it.facts(), it, Proof.RULES)) } }.getOrDefault(Proof.KNOWN) } + Proof.KNOWN }

    val o = P.O; val p = P.polar(1.0, pp); val a = P.polar(1.0, aa); val b = P.polar(1.0, bb); val dd = P.polar(1.0, pp + 180); val a1 = angle(o, p, a); val b1 = angle(o, p, b)
    /** Whether PO comes out between A and B. */
    val inside = norm(pp + 180 - aa) < norm(bb - aa); val whole = if (inside) a1 + b1 else abs(b1 - a1); val open = norm(bb - aa)
    fun tapped(name: String) { if (step != Y.SAME) return; val f = first; missed = null; if (pairs.any { name in it }) return; if (f == null || f == name) { first = if (f == name) null else name; sound.pop(); return }; val two = setOf(f, name); first = null
        if (two in truths) { pairs = pairs + setOf(two); buzz(); sound.note(if (pairs.size == 1) 440.0 else 554.4) } else { missed = if (f[1] == 'O' || name[1] == 'O') "The corner at O faces a s'different' side: not a spoke." else "Those two stand in s'different' triangles."; sound.thud() } }
    val pieces = if (deep) listOf("OPB", "OBP", "OPA", "OAP") else listOf("OPA", "OAP", "OPB", "OBP")
    fun lay(name: String) { if (name in put || flying != null && fly < 1f) return; if (deep && 'A' in name && put.size < 2) { sound.thud(); return }; put = put + name; flying = name; sound.pop(); if (put.size == 4) { buzz(); sound.good() } }
    fun pull(to: Double) { val d = norm(to - bb); val room = norm(aa - bb); val n = bb + d.coerceIn(0.0, 360.0).let { if (it > room) (if (it - room < (360 - room) / 2) room else 0.0) else it }.coerceIn(16.0, room - 16.0); pp = norm(n); moved = true; val x = norm(pp + 180 - aa); val now = x < open; if (!crossed && now == deep && min(apart(x, 0.0), apart(x, open)) >= 14) { crossed = true; buzz(); sound.note(440.0) } }
    fun widen(by: Double) { val m = aa + open / 2; var w = (open + by).coerceIn(90.0, 180.0); w = if (abs(w - 180) < 3) 180.0 else 2.0 * Math.round(w / 2); aa = norm(m - w / 2); bb = norm(m + w / 2); moved = true; if (w == 180.0) { buzz(); sound.note(523.3) } }
    val laid = put.size == 4 && fly >= 1f; val solved = told == "90"
    fun next() { if (nth == steps.lastIndex) { onDone(); return }; nth++; moved = false; crossed = false; if (steps[nth] == Y.STRAIGHT) { aa = 212.0; bb = 328.0; pp = 74.0 } }

    val words = when (step) {
        Y.LINE -> if (line) "PO goes on to D. Now there are two triangles, and three equal h'spokes'." else if (wrong == 0) "AB closes a triangle. But it says nothing about O and P s'together'." else if (wrong == 1) "That halves the corner at O. The corner at P stays as it was." else if (deep) "Why must ∠AOB be twice ∠APB? One extra line shows it. s'Which one'?" else "Why exactly twice? 'Draw a line' from P through the middle, O."
        Y.SAME -> missed ?: when (pairs.size) { 0 -> if (first == null) "OP, OA and OB are equally long. Tap s'two corners' that must be equal." else "And which one is just as big?"; 1 -> "Yes: they face equal sides. Now a pair in the s'other triangle'."; else -> "Two pairs: r'a, a' and h'b, b'." }
        Y.OUTSIDE -> if (!laid) (if (put.isEmpty()) "Now 'tap' the four corners, one by one. A copy of each flies to O." else if (put.size < 2) "One r'a' fills half of the space next to it." else "Go on, all four.") else "The middle takes r'2a' + h'2b'. The corner at P has only one of each."
        Y.LESS -> if (!laid) (if (put.size < 2) "O is s'outside' the corner here. 'Tap' both h'b': at O they fill all from D to B." else "That is too much. 'Tap' both r'a' to take away the part from D to A.") else "The middle is left with h'2b' − r'2a'. P has b − a, just half of it."
        Y.PULL -> if (!moved) "Now 'pull P' round the ring, until O ${if (deep) "slips s'inside'" else "falls s'outside'"} its corner." else if (!crossed) "Go on. Watch both corners." else if (inside) "Inside, you s'add': 2a + 2b. The middle is still twice as big." else "Outside, you s'take away': ${if (a1 > b1) "2a − 2b" else "2b − 2a"}. Still twice."
        Y.STRAIGHT -> if (open < 180) "Open the h'middle' until A, O and B make one straight line." else if (solved) "Half of h'180°'. In half a circle the corner is always r'90°'." else if (told != null) "The corner on the rim is half of the middle's. What is half of h'180°'?" else "h'180°' at the middle. So how big is the corner at r'P'?" }
    Place(words, { Paper(Color(0xFFF7F0E1), Color(0x22A98B5C)) }, high = 142, pad = { when (step) {
        Y.LINE -> if (line) Go("Go on") { next() } else if (deep) Reach { Pick("A to B") { wrong = 0; sound.pop() }; Pick("O to AB") { wrong = 1; sound.pop() }; Pick("P through O") { line = true; wrong = -1; sound.good() } } else Pick("Draw it for me") { line = true; sound.good() }
        Y.SAME -> { Reach { if (pairs.any { "OPA" in it }) Sum("∠OPA = ∠OAP = r'a'", 17); if (pairs.any { "OPB" in it }) Sum("∠OPB = ∠OBP = h'b'", 17) }; Go("Go on", pairs.size == 2) { next() } }
        Y.OUTSIDE -> { Reach { if (!laid) Pick("Move one") { pieces.firstOrNull { it !in put }?.let(::lay) } else { Sum("2a + 2b = 2 × (a + b)", 18, on = true); Sum("∠AOB = 2 × ∠APB", 18, Hue.home) } }; Go("Go on", laid) { next() } }
        Y.LESS -> { Reach { if (!laid) Pick(if (put.size < 2) "Lay one b" else "Take one a away") { pieces.firstOrNull { it !in put }?.let(::lay) } else { Sum("2b − 2a = 2 × (b − a)", 18, on = true); Sum("∠AOB = 2 × ∠APB", 18, Hue.home) } }; Go("Go on", laid) { next() } }
        Y.PULL -> { val x = Math.round(a1).toInt(); val y = if (inside) Math.round(whole).toInt() - x else Math.round(b1).toInt(); Reach { Pick("‹", says = "Pull P left") { pull(pp + 14) }; Sum(if (inside) "$x° + $y° = ${x + y}°" else if (y > x) "$y° − $x° = ${y - x}°" else "$x° − $y° = ${x - y}°", 18, Hue.rim); Pick("›", says = "Pull P right") { pull(pp - 14) } }; Go("Go on", crossed) { next() } }
        Y.STRAIGHT -> if (open < 180) Reach { Pick("Close", says = "Close the middle corner") { widen(-16.0) }; Sum(deg(Math.round(open).toDouble()), 20, Hue.home); Pick("Open", says = "Open the middle corner") { widen(16.0) } } else if (!solved) Keys(typed, { typed = it }) { told = nice(it.toDouble()); if (told == "90") sound.good() else { typed = ""; sound.thud() } } else { Reach { Sum("∠APB = 180° ÷ 2 = 90°", 18, Hue.rim, true) }; Go("Go on") { next() } } } }) {
        val size = constraints.box(); val d = k.d; val c = Offset(size.width / 2, size.height / 2); val v = V(c, fit(size, 1.0, 30 * d), turn); val sp = v.at(p); val sa = v.at(a); val sb = v.at(b); val so = v.at(o); val sd = v.at(dd); val grab = remember { IntArray(1) }; val lap = 30 * d
        /** Where a corner's letter stands. */
        fun seat(n: String): Offset { val (x, y, z) = n.map { ch -> when (ch) { 'O' -> so; 'P' -> sp; 'A' -> sa; else -> sb } }; val w = angle(v.back(x), v.back(y), v.back(z)); val m = v.at(v.back(y) + ((v.back(x) - v.back(y)).unit + (v.back(z) - v.back(y)).unit)); if (!deep) return y.toward(y.dirTo(m), room(w, 24f) * d)
            // At depth 4 the corners lie over each other: each letter stands where only its own corner is.
            fun half(q: Offset, s: Offset) = y.dirTo(q).let { it + way(it, y.dirTo(s)) / 2 }
            return when (n) { "OPB" -> y.toward(half(sa, sb), 45 * d); "POA" -> y.toward(half(sa, sb), 54 * d); "POB" -> y.toward(y.dirTo(m), 50 * d); "OBP" -> y.toward(y.dirTo(m), room(w, 24f) * d); else -> y.toward(y.dirTo(m), 66 * d) } }
        Canvas(Modifier.fillMaxSize().testTag("paper").wakes(awake).semantics { contentDescription = "A ring with middle O. ∠APB is ${Math.round(whole)} degrees and ∠AOB ${Math.round(open)}" }
            .fingerFor(step to line, onDown = { q -> grab[0] = 0; when (step) { Y.LINE -> if (!line && near(q, sp, 48 * d)) { grab[0] = 1; trace = q; true } else false; Y.SAME -> { val n = Proof.SPOTS.minBy { (seat(it) - q).getDistance() }; if (near(q, seat(n), 34 * d)) { tapped(n); true } else false }
                Y.OUTSIDE, Y.LESS -> { val n = pieces.filter { it !in put }.minByOrNull { (seat(it) - q).getDistance() }; if (n != null && near(q, seat(n), 36 * d)) { lay(n); true } else false }; Y.PULL -> if (near(q, sp, 60 * d)) { grab[0] = 2; held = true; true } else false; Y.STRAIGHT -> if (open < 180 && (near(q, sa, 52 * d) || near(q, sb, 52 * d))) { grab[0] = if (near(q, sa, 52 * d)) 3 else 4; held = true; true } else false } },
                onMove = { q, _ -> when (grab[0]) { 1 -> { trace = q; if (near(q, sd, 44 * d)) { line = true; trace = null; buzz(); sound.good() } }; 2 -> pull(c.dirTo(q) - turn); 3, 4 -> { val m = aa + open / 2; val x = norm(c.dirTo(q) - turn); val w = 2 * abs(way(m, x)); if (abs(w - open) < 40) widen(w - open) } } }, onUp = { _, _ -> trace = null; held = false })) {
            drawCircle(Color.Black.copy(alpha = 0.12f), v.px(1.0) + 5 * d, so + Offset(0f, 4 * d)); drawCircle(Color(0xFFFFFDF6), v.px(1.0) + 5 * d, so); drawCircle(Hue.ink.copy(alpha = 0.7f), v.px(1.0), so, style = k.flat(3f))
            if (line) { sheetOf(k, v, listOf(o, p, a), Color(0xFFF4A08C)); sheetOf(k, v, listOf(o, p, b), Color(0xFF9DBBF5)) }
            if (step == Y.LINE && wrong == 0) drawLine(Hue.goldDark, sa, sb, 3 * d, StrokeCap.Round, k.dash); if (step == Y.LINE && wrong == 1) drawLine(Hue.goldDark, so, v.at(P.polar(1.0, aa + open / 2)), 3 * d, StrokeCap.Round, k.dash)
            for (e in listOf(sa, sb)) { drawLine(Hue.rim, sp, e, 3 * d, StrokeCap.Round); drawLine(Hue.home, so, e, 3 * d, StrokeCap.Round) }
            if (line) { drawLine(Hue.home, sp, so, 3 * d, StrokeCap.Round); drawLine(Hue.ink, so, sd, 2.4f * d, StrokeCap.Round, k.dash) }; trace?.let { drawLine(Hue.go, sp, it, 3.4f * d, StrokeCap.Round) }
            // Corners: a and b once they are known, their copies at the middle.
            val known = step != Y.SAME && line && step != Y.LINE
            fun col(n: String) = if ('A' in n) Hue.rim else Hue.home
            fun letter(n: String) = if ('A' in n) "a" else "b"
            if (step == Y.LINE && !line || step == Y.STRAIGHT) { between(k, sp, sa, sb, Hue.rim, 30f, if (step == Y.STRAIGHT) (if (open < 180) deg(Math.round(whole).toDouble()) else if (solved) "90°" else if (typed.isEmpty()) "?" else "$typed°") else null); corner(k, so, aa + turn, open, Hue.home, 26f, if (step == Y.STRAIGHT) deg(Math.round(open).toDouble()) else null, size = 15f) }
            // The corner that was tapped first, all of it: at P and O two of them overlap.
            first?.takeIf { step == Y.SAME }?.let { n -> val (x, y, z) = n.map { ch -> when (ch) { 'O' -> so; 'P' -> sp; 'A' -> sa; else -> sb } }; val (f, g) = arms(y, x, z); corner(k, y, f, norm(g - f), Hue.goldDark, 34f, null, 0.34f) }
            if (step == Y.SAME || known && step != Y.STRAIGHT) for (n in Proof.SPOTS) { if (n[1] == 'O') { if (step == Y.SAME && pairs.size < 2) spot(k, seat(n), null, Hue.ink, first == n); continue }; val lit = known || pairs.any { n in it }; val flew = n in put && (step == Y.OUTSIDE || step == Y.LESS); if (!lit) spot(k, seat(n), null, Hue.ink, first == n) else { val (x, y, z) = n.map { ch -> when (ch) { 'O' -> so; 'P' -> sp; 'A' -> sa; else -> sb } }; val (f, g) = arms(y, x, z); corner(k, y, f, norm(g - f), col(n).copy(alpha = if (flew) 0.4f else 1f), if (deep && 'A' in n) 48f else 26f, null, if (flew) 0.05f else 0.28f); if (step != Y.PULL && !flew) tag(k, letter(n), seat(n), col(n), 17f) } }
            if (step == Y.OUTSIDE || step == Y.LESS) { val dn = so.dirTo(sd); val sgnA = kotlin.math.sign(way(dn, so.dirTo(sa))); val sgnB = kotlin.math.sign(way(dn, so.dirTo(sb)))
                // Every piece goes from its own place to the space beside the dashed line, one after the other. At depth 4 the a's lie on the b's: they are taken away.
                fun piece(n: String, i: Int) { val isA = 'A' in n; val w = if (isA) a1 else b1; val s = if (isA) sgnA else sgnB; val f0 = if (s > 0) dn + w * i else dn - w * (i + 1); val at = mix(if (n[1] == 'P') sp else if (isA) sa else sb, so, if (n == flying) easy(fly) else 1f); val away = deep && isA; val r = (if (deep) 76 else 42) * d
                    slice(at, r, f0, w, if (away) Color(0xFFFFFDF6).copy(alpha = 0.82f) else col(n).copy(alpha = 0.45f)); if (away) slice(at, r, f0, w, col(n).copy(alpha = 0.16f)); bow(at, r, f0, w, col(n), if (away) k.dashed(2f) else k.pen(2.4f)); for (e in listOf(f0, f0 + w)) drawLine(if (away) col(n) else Color.White, at, at.toward(e, r), 1.8f * d); if (away || !deep || put.none { 'A' in it }) tag(k, (if (away) "−" else "") + letter(n), at.toward(f0 + w / 2, if (away) 96 * d else if (deep) 52 * d else room(w, r / d - 6) * d), col(n), if (deep) 17f else 15f) }
                for (n in pieces) if (n in put && !(deep && laid && 'B' in n)) piece(n, if (n[1] == 'P') 0 else 1)
                if (laid && deep) { corner(k, so, aa + turn, open, Hue.goldDark, 76f, null, 0.30f); tag(k, "2b − 2a", so.toward(aa + turn + open / 2, 56 * d), Hue.goldDark, 16f) } }
            if (step == Y.PULL) { val (f, g) = arms(sp, sa, sb); corner(k, sp, f, norm(g - f), Hue.rim, 34f, deg(Math.round(whole).toDouble()), 0f, 17f, 8f); corner(k, so, aa + turn, open, Hue.home, 26f, deg(Math.round(open).toDouble()), 0.2f, 17f) }
            dot(k, sa, "A", aa + turn); dot(k, sb, "B", bb + turn); dot(k, sp, "P", pp + turn, Hue.rim); home(k, so, "O", if (line) pp + turn + (if (abs(way(pp, bb)) > abs(way(pp, aa))) -90 else 90) else pp + turn, gap = 17f); if (line) dot(k, sd, "D", pp + 180 + turn)
            val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat(); if (step == Y.LINE && !line && !deep || step == Y.PULL && (!moved || held)) drawCircle(Hue.go.copy(alpha = 0.16f + 0.2f * beat), 26 * d, sp); if (step == Y.STRAIGHT && open < 180) for (e in listOf(sa, sb)) { drawCircle(Hue.go.copy(alpha = 0.14f + 0.18f * beat), 24 * d, e) } }
        if (step == Y.SAME) for (n in Proof.SPOTS) QuietSpot("The corner ∠$n", seat(n), enabled = pairs.none { n in it }) { tapped(n) } } }

private fun DrawScope.spot(k: Kit28, at: Offset, text: String?, color: Color, on: Boolean) { drawCircle(if (on) Hue.goldLight else Color.White.copy(alpha = 0.85f), 13 * k.d, at); drawCircle(if (on) Hue.goldDark else color.copy(alpha = 0.6f), 13 * k.d, at, style = if (on) k.pen(3f) else k.pen(1.8f)); if (text != null) tag(k, text, at, color, 16f, Color.Transparent) }
/** A triangle of coloured paper, a little lifted from the page. */
private fun DrawScope.sheetOf(k: Kit28, v: V, ps: List<P>, color: Color) { val s = k.path.lay(v, ps); drawPath(s, color.copy(alpha = 0.62f)) }
