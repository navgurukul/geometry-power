package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Way 3. An enamel tray with a wide rim, and wet paint: what piece of the rim does a corner look at?

internal enum class Wet { WATCH, FINISH, SELF, SMALL, PULL, GUESS }
/** One corner to paint for: the piece it looks at is [c] long, and P stands [p] degrees on from the start of that piece. */
internal class Coat(val step: Wet, val c: Double, val p: Double)

@Composable
internal fun RimWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; val deep = stage.depth >= 3
    if (ask) { val q = remember { val th = Make.round(stage.rng, stage.world); if (deep) Make.marks(stage.rng, th, wide = true, askGaps = false) else Make.short(stage.rng, th, back = false) }; AskView(stage, q) { stage.done(Keep.rim(deep)) } }
    else Tray(stage, remember { if (deep) listOf(Coat(Wet.SELF, 230.0, 290.0), Coat(Wet.GUESS, 230.0, 290.0), Coat(Wet.PULL, 230.0, 290.0)) else listOf(Coat(Wet.WATCH, 100.0, 245.0), Coat(Wet.FINISH, 140.0, 235.0), Coat(Wet.SELF, 220.0, 280.0), Coat(Wet.PULL, 100.0, 245.0)) }) { ask = true } }

/** Paints on until [coats] are done. */
@Composable
internal fun Tray(stage: Stage, coats: List<Coat>, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake()
    var nth by remember { mutableIntStateOf(0) }; val coat = coats[nth]; val step = coat.step; val c = coat.c; val cells = (c / 5).toInt()
    val turn = remember(nth) { stage.pose().lean(stage.rng, listOf(P.polar(1.0, 0.0), P.polar(1.0, c), P.polar(1.0, coat.p))) }
    val wet = remember(nth) { BooleanArray(72).also { if (step == Wet.FINISH) for (i in 0 until cells / 2) it[i] = true } }; var count by remember(nth) { mutableIntStateOf(wet.count { it }) }; var stray by remember(nth) { mutableStateOf(false) }; var tick by remember(nth) { mutableIntStateOf(0) }
    var p by remember(nth) { mutableDoubleStateOf(coat.p) }; var typed by remember(nth) { mutableStateOf("") }; var told by remember(nth) { mutableStateOf<String?>(null) }; var misses by remember(nth) { mutableIntStateOf(0) }; var crossed by remember(nth) { mutableStateOf(false) }; var brush by remember(nth) { mutableStateOf(false) }; val before = remember(nth) { BooleanArray(72) }; var flow by remember(nth) { mutableFloatStateOf(1f) }; var held by remember(nth) { mutableStateOf(false) }
    val watch by rememberRun(nth.takeIf { step == Wet.WATCH }, stage.still, 2600)
    val pull = step == Wet.PULL; val inside = norm(p) < c; val sees = if (pull && inside) 360 - c else c
    val full = if (step == Wet.WATCH) watch >= 1f else if (pull || step == Wet.GUESS) true else !brush && count >= cells; val half = nice(if (step == Wet.GUESS) (360 - c) / 2 else c / 2); val solved = told == half || misses >= 2
    val t by rememberFrames(!stage.still, awake) { dt -> if (flow < 1f) { flow = min(1f, flow + dt * 1.5f); awake.stir() } }
    LaunchedEffect(nth) { if (nth > 0 && coats[nth - 1].step == Wet.WATCH) sound.pop() }

    fun far() = (cells..71).count { wet[it] } > 6
    fun dab(from: Double, to: Double) { val w = way(from, to); val n = max(1, (abs(w) / 2.5).toInt()); for (i in 0..n) { val x = (norm(from + w * i / n) / 5).toInt().coerceIn(0, 71); if (!wet[x]) { wet[x] = true; if (x < cells) count++ } }; if (far()) stray = true; tick++ }
    /** A finger is broad, so a little paint past a peg is wiped away. A stroke that goes on along the bare piece says nothing about what P looks at: all of it comes off. */
    fun lift() { brush = false; if (far()) { before.copyInto(wet); sound.thud() }; for (i in cells..71) wet[i] = false; count = wet.count { it }; tick++; if (count >= cells) sound.good() }
    fun patch() { stray = false; val i = (0 until cells).firstOrNull { !wet[it] } ?: return; for (x in i until min(cells, i + 6)) if (!wet[x]) { wet[x] = true; count++ }; tick++; if (count >= cells) sound.good() else sound.pop() }
    fun slide(to: Double) { var n = norm(to); val e = 6.0; if (apart(n, 0.0) < e) n = if (way(0.0, n) >= 0) e else 360 - e; if (apart(n, c) < e) n = if (way(c, n) >= 0) c + e else c - e; val was = norm(p) < c; p = n; if ((n < c) != was) { crossed = true; flow = if (stage.still) 1f else 0f; sound.good(); buzz(); awake.stir() } }
    fun jump(by: Double) { var n = p + by; if ((norm(n) < c) != (norm(p) < c)) n = if (by > 0) (if (norm(p) < c) c + 26 else 26.0) else (if (norm(p) < c) -26.0 else c - 26); slide(n) }
    fun check(s: String) { val n = nice(s.toDouble()); told = n; if (n == half) { sound.good() } else { misses++; typed = ""; sound.thud() } }

    val words = when (step) {
        Wet.WATCH -> if (!full) "Watch. P's two arms end at A and B. It looks at s'this piece' of rim." else "The h'middle' sees all of the paint: 100°. From the rim, P sees half: r'50°'."
        Wet.GUESS -> if (solved) (if (told == half) "r'$half°'. " else "It will be r'$half°'. ") + "Now pull P there, and see." else if (told != null) "Past B its arms hold s'the other piece', ${nice(360 - c)}°. Half of that?" else "P's corner is ${deg(c / 2)}. How big will it be once P is s'past B'?"
        Wet.PULL -> if (!crossed) "Now pull P along the rim, s'past a peg'." else "Past the peg, P looks at s'the other piece': ${nice(sees)}°. Half of it is r'${nice(sees / 2)}°'."
        else -> if (!full) (if (stray) "P's arms do not reach over there. Paint s'between' their ends." else if (step == Wet.FINISH) "Half of it is painted. 'Paint the rest' of the piece that P looks at." else if (step == Wet.SMALL) "Half of h'${nice(360 - c)}°'? Paint the piece that P looks at, and see." else "Your turn. Paint the piece of rim that P looks at.") else if (solved) "The h'middle' sees ${nice(c)}°. P on the rim sees half: r'$half°'." else if (told != null) (if (told == nice(c)) "That is what the h'middle' sees. P stands on the rim." else if (told == nice((360 - c) / 2)) "That is half of the bare piece. P looks at the s'painted' one." else "The h'middle' sees ${nice(c)}°. The rim sees half as much.") else "The h'middle' sees ${nice(c)}° of paint. How big is P's corner?" }
    val typing = (full && !solved) && (step == Wet.FINISH || step == Wet.SELF || step == Wet.SMALL || step == Wet.GUESS)
    Place(words, { Plain(Color(0xFFECE9F6), Color(0xFFCFC9E4)) }, high = 134, pad = {
        if (typing) Keys(typed, { typed = it }) { check(it) }
        else { if (pull) Reach { Pick("‹", says = "Pull P one way") { jump(20.0) }; if (crossed) Sum("${deg(c / 2)} + ${deg(180 - c / 2)} = 180°", 18, Hue.rim, true); Pick("›", says = "Pull P the other way") { jump(-20.0) } } else if (!full && step != Wet.WATCH) Pick("Paint a bit more", says = "Paint a bit more") { patch() } else if (full) Reach { Sum("${nice(if (step == Wet.GUESS) 360 - c else c)}° ÷ 2 = $half°", 19, on = true) }
            Go("Go on", if (pull) crossed else if (step == Wet.WATCH) full else solved) { if (nth == coats.lastIndex) onDone() else nth++ } } }) {
        val size = constraints.box(); val d = k.d; val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 38 * d; val wide = 26f; val grab = remember { DoubleArray(1) }
        fun rel(q: Offset) = norm(o.dirTo(q) - turn)
        Canvas(Modifier.fillMaxSize().testTag("tray").wakes(awake).semantics { contentDescription = if (pull) "A tray. P sees ${nice(sees / 2)} degrees between A and B, the middle sees ${nice(sees)}" else "A tray. P stands on its rim and looks at the piece from A to B. ${count * 5} degrees are painted" }
            .fingerFor(nth to typing, onDown = { q -> if (typing || solved && !pull) false else if (pull) { if (near(q, o.toward(p + turn, r), 56 * d)) { held = true; true } else false } else if (step == Wet.WATCH) false else if (abs((q - o).getDistance() - r) < 46 * d) { stray = false; brush = true; wet.copyInto(before); grab[0] = rel(q); dab(grab[0], grab[0]); true } else false },
                onMove = { q, _ -> if (pull) slide(rel(q)) else { if (abs((q - o).getDistance() - r) < 60 * d) { val x = rel(q); dab(grab[0], x) }; grab[0] = rel(q) } }, onUp = { _, _ -> held = false; if (brush) lift() })) { tick
            tray(k, o, r, wide); val a = o.toward(turn, r); val b = o.toward(turn + c, r); val pp = o.toward(p + turn, r)
            // Paint: on the rim, and running to the middle.
            fun coat(from: Double, by: Double, ink: Color = Hue.gold) { if (by <= 0) return; slice(o, r - wide / 2 * d, from + turn, by, ink.copy(alpha = 0.30f)); bow(o, r, from + turn, by, ink, k.flat(wide - 5)); bow(o, r + 6 * d, from + turn, by, Hue.goldLight.copy(alpha = 0.8f), k.flat(2.6f)) }
            if (step == Wet.WATCH) coat(0.0, c * easy(part(watch, 0.05f, 0.85f))) else if (step == Wet.GUESS) coat(0.0, c) else if (pull) { val f = easy(flow).toDouble(); val now = if (inside) c else 0.0; val then = if (inside) 0.0 else c; coat(now, sees * f); if (f < 1) coat(then + (360 - sees) * f, (360 - sees) * (1 - f)) }
            else { var i = 0; while (i < 72) { if (wet[i]) { var j = i; while (j < 72 && wet[j] && (j < cells) == (i < cells)) j++; coat(i * 5.0, (j - i) * 5.0, if (i < cells) Hue.gold else Color(0xFF9A96AC)); if (i < cells && !full) bow(o, 24 * d, turn + i * 5.0, (j - i) * 5.0, Hue.home, k.pen(2.8f)); i = j } else i++ } }
            for (e in listOf(a, b)) { drawLine(Hue.home.copy(alpha = 0.75f), o, e, 2.6f * d, StrokeCap.Round); drawLine(Hue.rim, pp, e, 3.6f * d, StrokeCap.Round) }
            val seen = when { step == Wet.WATCH -> Math.round(c * easy(part(watch, 0.05f, 0.85f)) / 5) * 5.0; pull -> sees; step == Wet.GUESS -> c; else -> count * 5.0 }
            val start = if (pull && inside) c + turn else turn; if (step == Wet.SMALL && count == 0) corner(k, o, turn + c, 360 - c, Hue.home, 28f, deg(360 - c), 0.2f) else if (seen > 0) { if (step == Wet.WATCH || pull || step == Wet.GUESS || full) bow(o, 24 * d, start, seen, Hue.home, k.pen(2.8f)); tag(k, deg(seen), o.toward(start + (if (seen > 0 && (step == Wet.WATCH || full)) seen else c) / 2, 46 * d), Hue.home, 18f) }
            val (x, y) = arms(pp, a, b); val show = when { step == Wet.WATCH -> if (watch >= 0.98f) "50°" else null; pull -> deg(sees / 2); step == Wet.GUESS -> if (typed.isEmpty() && !solved) deg(c / 2) else if (solved) deg(c / 2) else "$typed°"; solved -> "$half°"; typed.isNotEmpty() -> "$typed°"; full -> "?"; else -> null }; corner(k, pp, x, norm(y - x), Hue.rim, 40f, show, 0.22f, 18f, 8f)
            for ((n, e, g) in listOf(Triple("A", a, turn), Triple("B", b, turn + c))) { peg(k, e); tag(k, n, e.toward(g, 24 * d), Hue.ink, 17f) }; dot(k, o, null, color = Hue.home)
            val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat(); if (pull && !crossed || held) drawCircle(Hue.go.copy(alpha = 0.12f + 0.16f * beat), 30 * d, pp); eye(k, pp, o.toward(start + sees / 2, r)); tag(k, "P", pp.toward(p + turn, 27 * d), Hue.rim, 17f) }
        for ((n, g) in listOf("peg A" to turn, "peg B" to turn + c)) Box(Modifier.offset { o.toward(g, r).let { IntOffset(it.x.toInt(), it.y.toInt()) } }.size(1.dp).testTag(n))
        if (pull) QuietSpot("P on the rim", o.toward(p + turn, r)) { jump(20.0) } } }

/** A round tray of white enamel, its rim [wide] dp across. */
private fun DrawScope.tray(k: Kit28, o: Offset, r: Float, wide: Float) { val w = wide * k.d; drawCircle(Color(0xFF6F6890).copy(alpha = 0.35f), r + w * 0.68f, o + Offset(0f, 5 * k.d)); drawCircle(Color(0xFF3B3F63), r + w * 0.64f, o); drawCircle(Color.White, r + w * 0.54f, o); drawCircle(Color(0xFFDCE0EE), r - w * 0.48f, o); drawCircle(Color(0xFFF6F7FC), r - w * 0.54f, o); bow(o, r + w * 0.40f, 60.0, 80.0, Color(0xFFE6E9F5), k.pen(3f)) }
private fun DrawScope.peg(k: Kit28, at: Offset) { drawCircle(Color.Black.copy(alpha = 0.25f), 8 * k.d, at + Offset(0f, 2 * k.d)); drawCircle(Hue.ink, 7.5f * k.d, at); drawCircle(Color(0xFF6A5B50), 5 * k.d, at); drawCircle(Color.White.copy(alpha = 0.7f), 1.7f * k.d, at - Offset(1.6f * k.d, 1.8f * k.d)) }
/** P is an eye: it looks at the middle of its piece of rim. */
internal fun DrawScope.eye(k: Kit28, at: Offset, to: Offset, r: Float = 14f) { val g = at.dirTo(to); drawCircle(Color.Black.copy(alpha = 0.25f), r * k.d, at + Offset(0f, 2.2f * k.d)); drawCircle(Hue.lathDark, r * k.d, at); drawCircle(Color.White, (r - 1.8f) * k.d, at); val i = at.toward(g, r * 0.34f * k.d); drawCircle(Hue.lath, r * 0.52f * k.d, i); drawCircle(Hue.ink, r * 0.27f * k.d, i); drawCircle(Color.White, r * 0.12f * k.d, i - Offset(r * 0.14f * k.d, r * 0.16f * k.d)) }
