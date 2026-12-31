package org.navgurukul.geometry.g18

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.pow

// "Only Us in the Picture": a photo with strangers in it, and a crop tool that can only zoom. Which dot do you press?

internal val WHO = listOf("Mother", "Father", "Sister", "Baby", "Aunt")
private val SKIN = listOf(Color(0xFFC98A58), Color(0xFFA86A3D), Color(0xFFD9A06E), Color(0xFFB97345)); private val HATS = listOf(Color(0xFF2B2F55), Color(0xFF5A3B1E), Color(0xFF23483C), Color(0xFF4A2A55), Color(0xFF33424E), Color(0xFF5C2430))

/** Somebody with a striped scarf: one of us. Nothing drawn lies further than 5/6 of [size] to any side of [at]. */
internal fun DrawScope.ours(at: Offset, size: Float, who: Int) { val r = size * 0.95f; val o = at + Offset(0f, size * 0.06f); val skin = SKIN[who % 4]; val hair = Color(0xFF2A1A1C); if (who == 0 || who == 2 || who == 4) { drawCircle(hair, r * 0.74f, o - Offset(0f, r * 0.18f)); if (who == 2) for (s in listOf(-1, 1)) drawCircle(hair, r * 0.24f, o + Offset(s * r * 0.62f, -r * 0.34f)) } else if (who == 1) drawCircle(hair, r * 0.66f, o - Offset(0f, r * 0.26f)) else drawCircle(hair, r * 0.13f, o - Offset(0f, r * 0.78f))
    drawCircle(skin, r * 0.58f, o - Offset(0f, r * 0.10f)); face(o - Offset(0f, r * 0.10f), r, who == 3); if (who == 1) drawArc(hair, 190f, 160f, false, o + Offset(-r * 0.28f, r * 0.02f), Size(r * 0.56f, r * 0.2f), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
    val y = o.y + r * 0.40f; val w = r * 0.72f; val h = r * 0.36f; drawRoundRect(Color.White, Offset(o.x - w, y), Size(2 * w, h), CornerRadius(h / 2)); for (i in 0..4) drawRect(Hue.red, Offset(o.x - w + r * 0.12f + i * r * 0.29f, y), Size(r * 0.145f, h)); drawRoundRect(Hue.night, Offset(o.x - w, y), Size(2 * w, h), CornerRadius(h / 2), style = Stroke(r * 0.06f)) }
/** Somebody with a hat: nobody we know. Reaches no further than one of us. */
internal fun DrawScope.stranger(path: Path, o: Offset, size: Float, i: Int) { val r = size * 0.9f; val hat = HATS[i % HATS.size]; drawCircle(SKIN[(i + 1) % 4], r * 0.60f, o + Offset(0f, r * 0.30f)); face(o + Offset(0f, r * 0.38f), r * 0.95f, false); drawOval(hat, o + Offset(-r * 0.92f, -r * 0.34f), Size(r * 1.84f, r * 0.42f)); path.rewind(); path.moveTo(o.x - r * 0.52f, o.y - r * 0.12f); path.lineTo(o.x - r * 0.42f, o.y - r * 0.82f); path.quadraticTo(o.x, o.y - r * 1.02f, o.x + r * 0.42f, o.y - r * 0.82f); path.lineTo(o.x + r * 0.52f, o.y - r * 0.12f); path.close(); drawPath(path, hat); drawLine(Color(0xFFF1E3C2), o + Offset(-r * 0.50f, -r * 0.30f), o + Offset(r * 0.50f, -r * 0.30f), r * 0.13f) }
private fun DrawScope.face(o: Offset, r: Float, small: Boolean) { for (s in listOf(-1, 1)) drawCircle(Color(0xFF1B1220), r * (if (small) 0.10f else 0.085f), o + Offset(s * r * 0.22f, -r * 0.02f)); drawArc(Color(0xFF6E1B22), 20f, 140f, false, o + Offset(-r * 0.20f, -r * 0.02f), Size(r * 0.4f, r * 0.32f), style = Stroke(r * 0.09f, cap = StrokeCap.Round)) }

/** Everything the frame [f] of the world shows, in the square [p] (0 to 12 both ways). */
internal fun DrawScope.crowd(path: Path, p: Plot, b: Board, f: Frame) { val box = Rect(p.at(P(0, 12)), p.at(P(12, 0))); within(box) { drawRect(Color(0xFF0E6B6B), box.topLeft, box.size); val z = WIDE / f.w
        // The floor of the fair: tiles three steps wide, and flower patterns in coloured powder. They grow with everybody.
        for (i in floor(f.lo.x / 3).toInt()..ceil((f.lo.x + f.w) / 3).toInt()) for (j in floor(f.lo.y / 3).toInt()..ceil((f.lo.y + f.w) / 3).toInt()) if ((i + j) % 2 == 0) drawRect(Color(0xFF117878), p.at(f.lands(P(3 * i, 3 * j + 3))), Size(p.px(3 * z), p.px(3 * z)))
        for ((k, c) in RANGOLI.withIndex()) { val o = p.at(f.lands(c)); val r = p.px((if (k == 0) 1.5 else 1.1) * z); drawCircle(Color(0xFF17857F), r, o); for (a in 0 until 8) { val v = Offset(cos(a * 0.7854f), sin(a * 0.7854f)); drawCircle(if (a % 2 == 0) Color(0xFF2FA294) else Color(0xFF57B79C), r * 0.27f, o + v * (r * 0.70f)) }; drawCircle(Color(0xFFE3D9A0), r * 0.2f, o); drawCircle(Color(0xFF6FC4AE), r, o, style = Stroke(r * 0.05f)) }; for (x in floor(f.lo.x).toInt()..ceil(f.lo.x + f.w).toInt()) for (y in floor(f.lo.y).toInt()..ceil(f.lo.y + f.w).toInt()) drawCircle(Color(0xFFBFE9DB).copy(alpha = 0.75f), p.px(0.07 * z.pow(0.7)), p.at(f.lands(P(x, y))))
        val r = p.px(DRAWN * z); for ((i, s) in b.strangers.withIndex()) stranger(path, p.at(f.lands(s)), r, i); for ((i, s) in b.family.withIndex()) ours(p.at(f.lands(s)), r, if (b.level == 6 && i == 3) 4 else i) } }

private val RANGOLI = listOf(P(4.5, 7.5), P(9.5, 2.5), P(1.5, 1.5), P(10.5, 10.5), P(-5, 4), P(15, 6), P(6, 16), P(6, -5))
private fun startLevel(v: Double) = when { v < 0.3 -> 1; v < 0.45 -> 2; v < 0.6 -> 3; v < 0.75 -> 4; v < 0.9 -> 5; else -> 6 }
private fun away(m: Miss, b: Board) = if (m.family) "${if (b.level == 6 && m.who == 3) "Aunt" else WHO[m.who]} is cut off ${m.side}" else "A hat still shows ${m.side}"

@Composable
internal fun OnlyUs(stage: Stage) { var level by remember { mutableIntStateOf(startLevel(stage.level())) }; var n by remember { mutableIntStateOf(0) }; var won by remember { mutableIntStateOf(0) }; val board = remember(n) { Boards.make(level, stage.rng) }
    Photo12(stage, board, n, won) { win, on -> if (win) won++; if (on) { if (win) level = (level + 1).coerceAtMost(6); n++ } else stage.done(Keepsake("When a photo grows, everyone runs away from the spot you press. What stays in is a smaller square, and your finger sits in it just as it sits in the photo.", "", if (won > 0) "${if (won == 1) "One photo" else "$won photos"} with only the family in it." else "")) } }

@Composable
private fun Photo12(stage: Stage, b: Board, n: Int, won: Int, onEnd: (win: Boolean, next: Boolean) -> Unit) { val t = Hue.party; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val path = remember { Path() }; val set = rememberGeo()
    var beat by remember(n) { mutableStateOf(if (b.level == 4) "SQUARE" else "AIM") }; var pin by remember(n) { mutableStateOf<P?>(null) }; var card by remember(n) { mutableStateOf(b.cards.singleOrNull()) }; val done = remember(n) { mutableStateListOf<Pair<P, Rat>>() }; var frame by remember(n) { mutableStateOf(Frame.ALL) }; var from by remember(n) { mutableStateOf(Frame.ALL) }; val zoom = rememberEase(1.0, stage.still, n); var tries by remember(n) { mutableIntStateOf(0) }; var sq by remember(n) { mutableStateOf(P(6, 6)) }; var last by remember(n) { mutableStateOf<List<Miss>>(emptyList()) }; var old by remember(n) { mutableStateOf<Pair<P, Rat>?>(null) }; var shown by remember(n) { mutableStateOf(false) }; var squared by remember(n) { mutableStateOf(false) }
    // Between two frames every length is multiplied by the same number in the same time.
    val now = if (zoom.v >= 1.0) frame else { val w = from.w * (frame.w / from.w).pow(zoom.v); val s = if (frame.w == from.w) zoom.v else (w - from.w) / (frame.w - from.w); Frame(mix(from.lo, frame.lo, s), w) }
    val left = b.cards.filter { c -> !b.once || done.none { it.second == c } }; val far = b.level == 6; val ws = card?.let { WIDE / it.toDouble() } ?: 0.0; var again by remember(n) { mutableStateOf(false) }; fun square(d: P) = Frame.ALL.press(d, card ?: Rat.of(1))
    fun to(f: Frame, ms: Int, then: () -> Unit) { from = now; frame = f; zoom.set(0.0); zoom.go(1.0, ms, then) }
    /** What was tried first. Only a wrong dot with the right card can be the mistake of pressing the middle. */
    fun report(win: Boolean) { val q = b.asked(); stage.answered(q, if (win) q.answer else if (b.presses == 1 && done[0].second == b.key[0].second) place(done[0].first) else done.joinToString(", then ") { (d, k) -> "${times(k)} on ${place(d)}" }, win, stage = 3) }
    LaunchedEffect(n) { stage.asked() }
    fun press(d: P, k: Rat, teach: Boolean = false) { done += d to k; to(now.press(d, k), 1100) { val win = b.wins(frame); if (win || done.size >= b.presses) { last = b.misses(frame); if (!teach && tries++ == 0) report(win); beat = if (win) "WIN" else "MISS"; if (win) sounds.good() else sounds.thud() } else if (far && !teach && (!frame.whole(b.family[3]) || !Boards.canWin(b, frame))) { val out = !frame.whole(b.family[3]); last = if (out) b.misses(frame).filter { it.family && it.who == 3 } else emptyList(); if (out && tries++ == 0) report(false); beat = "MISS"; sounds.thud() } else { beat = "AIM"; pin = null; card = if (b.once) b.cards.firstOrNull { c -> done.none { it.second == c } } else null; if (teach) { beat = "SHOW"; pin = b.key[done.size].first; card = b.key[done.size].second } } } }
    fun back() { again = true; old = done.lastOrNull()?.takeIf { b.presses == 1 }; done.clear(); to(Frame.ALL, 600) { }; beat = "AIM"; if (b.presses > 1) pin = null; if (!b.once && b.presses > 1) card = null else if (b.once) card = null }
    fun put(p: P) { val q = P(Math.round(p.x).toDouble().coerceIn(0.0, 12.0), Math.round(p.y).toDouble().coerceIn(0.0, 12.0)); if (q != pin) { pin = q; sounds.note(420.0 + 18 * q.x + 9 * q.y, 45, 0.1f); buzz() } }
    fun nudge(by: P) { if (beat == "SQUARE") { sq = P((sq.x + by.x).coerceIn(0.0, 12.0), (sq.y + by.y).coerceIn(0.0, 12.0)); last = emptyList() } else put((pin ?: P(6, 6)) + by) }
    Place(t, when (beat) { "SQUARE" -> if (last.isNotEmpty()) "${away(last[0], b)} of this square. Move it, or take another card." else if (card == null) "Which 'square' do you want to keep? Take a card: the zoom gives its size." else "This square will fill the photo. Slide it until only the 'scarves' are in it."
        "AIM" -> if (squared && done.isEmpty() && tries == 0) "Now the dot. Lines from it through your square's corners must hit the 'photo's corners'." else if (far && done.isEmpty() && again) "Once more. With ×½ everyone comes 'nearer' to your finger, so where do you press to let Aunt in?" else if (last.isNotEmpty() && done.isEmpty()) "${away(last[0], b)}. Everyone runs 'away' from your finger: where should it be?" else when (b.level) { 1 -> "Nani wants 'only the family', with the striped scarves. Put the pin where you will press to zoom ${times(b.cards[0])}."; 2 -> "Again 'only the scarves', but now you choose the zoom too."; 3 -> "Only the 'scarves' again, but without threads: think where everyone will run."; 5 -> if (done.isEmpty()) "The ×3 card is lost! Press 'twice': once with ×1½, once with ×2." else "One more press, with '${card?.let { times(it) } ?: "the other card"}'. Who still has to run out?"; 6 -> if (done.isEmpty()) "Aunt stands 'outside' the photo, where the arrow is. Press once with ×½ to let her in." else "There she is! Now zoom in on the 'whole family'."; else -> "Now put the pin back on its dot, and press." }
        "SHOW" -> if ((card ?: Rat.of(1)) < Rat.of(1)) "With ×½ everyone comes 'nearer' to the dot, and Aunt comes in." else "This is a dot that works. It sits in the gold 'square' just as it sits in the photo."; "GO" -> if (done.lastOrNull()?.let { it.second < Rat.of(1) } == true) "Everyone comes 'nearer' to the dot you pressed." else "Everyone runs 'away' from the dot you pressed."; "MISS" -> if (far && done.size == 1) (if (last.isEmpty()) "Aunt is in, but from here no dot leaves all the hats out. Start with 'another' dot." else "Aunt is not in the photo yet. With ×½ everyone comes 'nearer' to your finger, so press far from her.") else if (last.size == 1) "${away(last[0], b)}." else "${away(last[0], b)}. ${away(last.firstOrNull { it.family != last[0].family } ?: last[1], b)}."; else -> if (shown) "'Only us!' The next photo is for you alone." else "'Only us!' Nani will hang it on her wall." },
        when (beat) { "AIM" -> if (pin == null && b.level < 4 && last.isEmpty()) (if (b.level == 1) "" else "Drag the pin to a dot.") else ""; "MISS" -> if (last.size == 1 && !(far && done.size == 1)) "Who has to run less far, and who further?" else ""; else -> "" }, low = 118, pad = {
        when (beat) { "SQUARE", "AIM" -> { Nudges(t, if (beat == "SQUARE") "Square" else "Pin", beat == "AIM" || card != null) { nudge(it) }; Line(7) { if (tries > 2 && done.isEmpty() && beat == "AIM") Card("Show me") { shown = true; beat = "SHOW"; squared = false; pin = b.key[0].first; card = b.key[0].second }; if (b.cards.size > 1) for (c in b.cards) if (!squared || c == card || beat == "SQUARE") Card(times(c), picked = c == card, on = c in left && (!far || (c == HALF) == done.isEmpty()), size = 19) { card = c; last = if (beat == "SQUARE") emptyList() else last; sounds.pop() }
            if (beat == "SQUARE") Go(t, "Keep it", card != null) { val f = square(sq); last = b.misses(f); if (last.isEmpty()) { squared = true; beat = "AIM"; sounds.good() } else sounds.thud() } else Go(t, "Press", pin != null && card != null && card in left && !zoom.busy) { beat = "GO"; press(pin!!, card!!) } } }
            "SHOW" -> Go(t, "Press", !zoom.busy) { beat = "GO"; press(pin!!, card!!, true) }; "MISS" -> Go(t, "Back") { back() }; "WIN" -> Line { Card("Stop here") { onEnd(!shown, false) }; Go(t, "Next photo") { onEnd(!shown, true) } } } }) { area ->
        val d = LocalDensity.current; val plot = remember(area) { val m = with(d) { 13.dp.toPx() }; val s = min(area.width - 2 * m, area.height - 2 * m - with(d) { 8.dp.toPx() }); Plot(Rect(Offset((area.width - s) / 2, (area.height - s) / 2 - with(d) { 3.dp.toPx() }), Size(s, s)), Span(P.O, P(12, 12))) }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A photo, 12 dots wide and high. Scarves at ${b.family.map { now.lands(it) }.filter { it.x in 0.0..12.0 && it.y in 0.0..12.0 }.joinToString { "(${soft(it.x)}, ${soft(it.y)})" }}. Hats at ${b.strangers.map { now.lands(it) }.filter { it.x in 0.0..12.0 && it.y in 0.0..12.0 }.joinToString { "(${soft(it.x)}, ${soft(it.y)})" }}" + (pin?.let { ". The pin is at ${place(it)}" } ?: ""); shows(Seen(beat, plot::at, b, listOf(frame, pin, card, sq))) }
            .fingerFor(beat, { o -> if (beat == "AIM") { put(plot.back(o)); true } else beat == "SQUARE" && card != null }, { o, by -> if (beat == "AIM") put(plot.back(o)) else { val w = ws; val c = plot.back(o) - P(w / 2, w / 2); val s = 12 / (12 - w); val q = P(Math.round(c.x * s).toDouble().coerceIn(0.0, 12.0), Math.round(c.y * s).toDouble().coerceIn(0.0, 12.0)); if (q != sq) { sq = q; last = emptyList(); sounds.pop() } } })) { val p = Plot(plot.rect, plot.bounds); val g = 27.dp.toPx(); var y = g * 0.4f; while (y < size.height) { var x = g * 0.4f; while (x < size.width) { drawCircle(Color.White.copy(alpha = 0.18f), 3.dp.toPx(), Offset(x, y)); x += g }; y += g }
            val box = Rect(p.at(P(0, 12)), p.at(P(12, 0))); val e = 8.dp.toPx(); fun DrawScope.print() { drawRoundRect(Color(0x55000000), box.topLeft - Offset(e, e - 4.dp.toPx()), Size(box.width + 2 * e, box.height + 2 * e), CornerRadius(4.dp.toPx())); drawRoundRect(Hue.paper, box.topLeft - Offset(e, e), Size(box.width + 2 * e, box.height + 2 * e), CornerRadius(4.dp.toPx())); crowd(path, p, b, now) }
            if (beat == "WIN" && !zoom.busy) withTransform({ rotate(-2.2f, box.center); scale(0.95f, 0.95f, box.center) }) { print() } else print()
            val k = card?.toDouble() ?: 1.0; val at = pin
            if (beat == "SQUARE" && card != null || beat == "AIM" && squared && done.isEmpty() && !zoom.busy || beat == "SHOW" && k > 1 && !zoom.busy) { val f = square(if (beat == "SHOW") at!! else sq); val a = p.at(f.lo + P(0.0, f.w)); drawRect(Color(0x33000000), a, Size(p.px(f.w), p.px(f.w))); drawRect(Color(0xCC14194A), a, Size(p.px(f.w), p.px(f.w)), style = Stroke(6.dp.toPx())); drawRect(Hue.gold, a, Size(p.px(f.w), p.px(f.w)), style = Stroke(3.dp.toPx())); if (at != null) within(box) { for (c in listOf(P(0, 0), P(1, 0), P(1, 1), P(0, 1))) { val q = f.lo + c * f.w; if (q far at > 0.05) { val out = at + (q - at) * k; thread(p, at, out, Color.White, 1.8f); drawCircle(Hue.pink, 4.dp.toPx(), p.at(q)) } } } }
            // Live threads while learning; after a miss, the threads of the last press.
            if (beat == "AIM" && !zoom.busy && b.level <= 3) { val show = if (at != null && b.level == 1) b.family.indices.toList() else if (at != null && b.level == 2 && card != null) listOf(b.family.indices.maxBy { b.family[it] far at }) else emptyList(); within(box) { for (i in show) { val q = b.family[i]; val z = at!! + (q - at) * k; thread(p, at, z, Hue.gold, 2f); drawCircle(Hue.night, 5.5f.dp.toPx(), p.at(z)); drawCircle(Hue.gold, 4.dp.toPx(), p.at(z)) }; if (show.isEmpty()) old?.let { (d0, k0) -> for (q in b.family) thread(p, d0, d0 + (q - d0) * k0, Color.White.copy(alpha = 0.75f), 1.6f) } } }
            if (beat == "GO" && done.isNotEmpty()) { val d0 = done.last().first; for (q in b.family) { val s = from.lands(q); within(box) { thread(p, d0, now.lands(q), Hue.gold, 1.4f); drawCircle(Hue.gold, 3.dp.toPx(), p.at(s)) } } }
            // An arrow on the edge, towards somebody who stands past it.
            fun DrawScope.towards(q: Offset): Offset { val e2 = 13.dp.toPx(); val o = Offset(q.x.coerceIn(box.left + e2, box.right - e2), q.y.coerceIn(box.top + e2, box.bottom - e2)); val v = (q - o).let { if (it.getDistance() < 1f) o - box.center else it }.let { it / it.getDistance() }; drawCircle(Color.White, e2, o); drawLine(Hue.red, o - v * 7.dp.toPx(), o + v * 7.dp.toPx(), 3.dp.toPx(), StrokeCap.Round); val s = Offset(-v.y, v.x); for (j in listOf(-1f, 1f)) drawLine(Hue.red, o + v * 7.dp.toPx(), o + v * 1.dp.toPx() + s * (5.5f * j).dp.toPx(), 3.dp.toPx(), StrokeCap.Round); return o - v * 30.dp.toPx() }
            if (far && !zoom.busy && beat == "AIM") { if (done.isEmpty()) pill(set, "Aunt", towards(p.at(now.lands(b.family[3]))), Hue.paper, Hue.night, 15, Hue.night) else { val r = p.px(0.52 * WIDE / now.w) + 2.dp.toPx(); for (q in b.family) drawCircle(Hue.gold, r, p.at(now.lands(q)), style = Stroke(2.dp.toPx())); pill(set, "Aunt", p.at(now.lands(b.family[3])).let { it + Offset(0f, (r + 14.dp.toPx()) * (if (it.y - r - 28.dp.toPx() < box.top) 1 else -1)) }, Hue.paper, Hue.night, 15, Hue.night) } }
            if (beat == "MISS") for (m in last) { if (!m.family) ringOn(p.at(now.lands(b.strangers[m.who])).let { val e2 = 17.dp.toPx(); Offset(it.x.coerceIn(box.left + e2, box.right - e2), it.y.coerceIn(box.top + e2, box.bottom - e2)) }, 15f, Hue.gold) else towards(p.at(now.lands(b.family[m.who]))) }
            if (beat == "AIM" || beat == "GO" || beat == "SHOW") at?.let { pin(p.at(it), Hue.gold); if (beat == "AIM") drawCircle(Hue.gold, 7.dp.toPx(), p.at(it), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))) } } } }
