package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// Five-sided slabs bend a garden path by 36° each. The learner writes one piece; it is laid again and again, until the bends make whole turns and the path is home.

private val CLAY = Color(0xFFDE8157); private val CLAY_DARK = Color(0xFF7E3517)
private enum class Yard { HOOP, RING, FREE, FIVE, NEVER, TWO, ASK }
private fun turnsWord(n: Int) = if (n == 1) "one full turn" else "$n full turns"

@Composable
internal fun PathWay(stage: Stage) { val beats = remember { if (stage.depth >= 3) Yard.entries - Yard.RING else Yard.entries - Yard.HOOP - Yard.TWO }; var beat by remember { mutableStateOf(beats[0]) }; var best by remember { mutableStateOf("10 × 36° = 360°") }
    if (beat == Yard.ASK) { val q = remember { Make.catching(Bug.SWAP, Fam.REGULAR, stage.rng, maxOf(0.45, stage.level()), stage.world) }; AskView(stage, q) { stage.done(Keep.home(best)) } }
    else if (beat == Yard.HOOP) Hoop(stage) { beat = beats[1] } else androidx.compose.runtime.key(beat) { Laying(stage, beat) { it?.let { best = it }; beat = beats[beats.indexOf(beat) + 1] } } }

/** The other way about: ten slabs are home already. How far does each one bend the path? */
@Composable
private fun Hoop(stage: Stage, next: () -> Unit) { val n = 10; val slabs = remember { Way.slabs("L", n) }; val mids = remember { slabs.map { it.reduce(P::plus) / 5.0 } }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val right = said == Way.BEND; val k by rememberRun(said to misses, stage.still, 1400, said != null)
    // The way someone else would walk who bends by what was said, as long from slab to slab as here.
    val walk = remember(said, misses) { said?.let { b -> var at = P.O; var dir = 0.0; val step = mids[0].len; val out = ArrayList<P>(); out += at; repeat(n) { at += P.polar(step, dir); out += at; dir += b; at += P.polar(step, dir) }; out += at; out } }
    val say = when { right -> "Yes. Ten bends of '36°' make one full turn."; misses >= 2 -> "Once round, all ten bends 'together' make 360°."; said != null -> "$n bends of $said° make ${n * said!!}°. ${if (n * said!! < 360) "Such a path stays 'open'." else "Such a path turns too 'far'."}"; else -> "Ten equal slabs close this path. How far does 'each' one bend it?" }
    Deck(say, Ground.YARD, pad = { if (right) { Sum("360° ÷ $n = ${Way.BEND}°"); Go("Go on", onClick = next) } else Typing(typed, "°", { typed = it }, max = 3) { said = it; typed = ""; if (it == Way.BEND) sounds.good() else { sounds.thud(); misses++ } } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = remember(walk, w, h) { View.fit(slabs.flatten() + (if (right) emptyList() else walk ?: emptyList()), Rect(0f, 0f, w, h), 20 * d, 58 * d) }; val set = rememberGeo()
            Canvas(Modifier.fillMaxSize().testTag("hoop").semantics { contentDescription = if (right) "A path of ten slabs that comes home. Each one bends it by 36 degrees" else "A path of ten equal slabs that comes home" }) { val u = density; for ((i, s) in slabs.withIndex()) slab(s.map(v::at), i % 2 == 0, 1f, u, v.u)
                val way = listOf(P.O) + mids + P.O; drawPath(pathOf(way.map(v::at), false), Color.White.copy(alpha = 0.9f), style = Stroke(3 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); val o = v.at(P.O); drawCircle(Color.White, 6 * u, o); drawCircle(CLAY_DARK, 6 * u, o, style = Stroke(2 * u))
                // At the first slab: the way straight on, and how far the path leaves it.
                val m = v.at(mids[0]); val r = 1.15f * v.u; if (said == null || right) { foam(m, 0.0, Way.BEND.toDouble(), r, u); drawLine(Hue.ink, m, m + ray(0.0) * (r * 1.7f), 2 * u, StrokeCap.Round, dashes(u)); stamp(set, if (right) "${Way.BEND}°" else "?", m + ray(Way.BEND / 2.0) * (r + 16 * u), u, if (right) Hue.good else Hue.coral, size = 18f, ring = if (right) null else Hue.coral) }
                if (!right) walk?.let { ps -> val on = k * (ps.size - 1); val a = ps.map(v::at); for (i in 0 until ps.size - 1) { val g = (on - i).coerceIn(0f, 1f); if (g > 0) { drawLine(Color.White, a[i], mix(a[i], a[i + 1], g), 6 * u, StrokeCap.Round); drawLine(Hue.coral, a[i], mix(a[i], a[i + 1], g), 3.4f * u, StrokeCap.Round) } }; if (k > 0.95f) arrowTo(a[a.size - 2], a.last(), u, Hue.coral, 3.4f) }
                else { drawCircle(Color.White.copy(alpha = 0.45f), 40 * u, v.at(mids.reduce(P::plus) / 10.0)); foam(v.at(mids.reduce(P::plus) / 10.0), 0.0, 360.0 * k, 40 * u, u); if (k > 0.9f) stamp(set, "360°", v.at(mids.reduce(P::plus) / 10.0), u, size = 16f) } } } } }

@Composable
private fun Laying(stage: Stage, beat: Yard, next: (String?) -> Unit) { val ring = beat == Yard.RING; var piece by remember { mutableStateOf(if (ring) "L" else "") }; var bet by remember { mutableStateOf<Int?>(null) }; var misses by remember { mutableIntStateOf(0) }; var laying by remember { mutableStateOf(false) }; var down by remember { mutableFloatStateOf(0f) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); var last by remember { mutableIntStateOf(0) }
    val copies = if (piece.isEmpty()) 0 else Way.copies(piece) ?: 0; val shown = if (copies == 0) 9 else copies; val slabs = remember(piece, laying) { if (piece.isEmpty()) emptyList() else Way.slabs(piece, if (laying) shown else 1) }; val total = slabs.size; val over = laying && down >= total; val net = Way.net(piece)
    val time = rememberFrames(!stage.still, awake) { dt -> if (laying && down < total) { awake.stir(); down = min(total.toFloat(), down + dt * maxOf(5f, total / 4.2f)); val k = down.toInt() / piece.length; if (k > last) { last = k; sounds.note(300.0 * Math.pow(2.0, (k % 12) / 12.0), 110, 0.18f) }; if (down >= total) { if (copies > 0) { sounds.good(); buzz() } else sounds.thud() } } }
    fun lay(b: Int) { if (!(beat == Yard.FIVE && copies == 5 || beat == Yard.NEVER && copies == 0 || beat == Yard.TWO && copies == 2)) misses++; bet = b; laying = true; last = 0; down = 0f; awake.stir(); if (stage.still) down = 1e6f }
    fun write(c: Char) { if (piece.length < Way.MOST) { piece += c; laying = false; bet = null; sounds.pop() } }
    val good = over && when (beat) { Yard.RING, Yard.FREE -> true; Yard.FIVE -> copies == 5; Yard.NEVER -> copies == 0; Yard.TWO -> copies == 2 && 'R' in piece; else -> true }; val one = net * Way.BEND; val whole = abs(copies * one) / 360
    val ask = if (piece.isEmpty()) (when (beat) { Yard.FREE -> "Now write your 'own' piece, with bends left and right."; Yard.FIVE -> "Write a piece that comes home after 'five' copies."; Yard.NEVER -> "Now a piece that 'never' comes home, however often it is laid."; else -> "Home after 'two' copies. And bend 'both' ways in it." }) else "Laid again and again: how many copies until it is 'home'?"
    val say = when { !laying -> if (ring) "Each slab bends the path by '36°'. How many until it is 'home'?" else ask; !over -> if (copies == 0) "It goes on and on…" else "Watch the bends add up."
        ring -> (if (bet == 10) "Ten, as you said. " else "Ten slabs. ") + "The bends make one 'full turn': home."
        copies == 0 -> "Left and right 'cancel'. It goes on the same way for ever."; beat == Yard.TWO && copies == 2 && 'R' !in piece -> "Two copies! Now bend 'both' ways: one right undoes one left."
        (beat == Yard.FIVE || beat == Yard.TWO) && !good && misses >= 3 -> if (beat == Yard.TWO) "If 'two' copies share 360°, each bends 180°: 5 slabs." else "If 'five' copies share 360°, each bends 72°: 2 slabs."
        (beat == Yard.FIVE || beat == Yard.TWO) && !good -> "It took $copies copies of ${abs(one)}°. How far must 'one' bend, to take ${if (beat == Yard.TWO) "'two'" else "'five'"}?"; beat == Yard.NEVER -> if (misses >= 3) "Home after $copies copies. Bend as often left as 'right'." else "It came home after $copies copies. When would the bends 'cancel'?"
        else -> "$copies copies of ${abs(one)}° make ${turnsWord(whole)}. " + if (bet == copies) "Just as you said." else "Now it faces as it 'began'." }
    // Under way the disc tells the turning, slab by slab. The strip only counts, so that two totals never stand side by side.
    val sum = if (!laying) "" else { val k = if (over) shown else (down / piece.length).toInt(); if (over && copies > 0) "$copies × ${abs(one)}° = ${copies * abs(one)}°" else if (!over && !ring) "$k ${if (k == 1) "copy" else "copies"} of ${abs(one)}°" else if (copies == 0) "$k × 0° = 0°" else "$k × ${abs(one)}° = ${k * abs(one)}°" }
    Deck(say, Ground.YARD, pad = { if (sum.isNotEmpty()) Sum(sum)
        if (!ring && !(laying && !over) && !good) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Bend('L', piece.length < Way.MOST) { write('L') }; Bend('R', piece.length < Way.MOST) { write('R') }; if (piece.isNotEmpty()) Tab("Take one off") { piece = piece.dropLast(1); laying = false; bet = null } }
        if (!laying && piece.isNotEmpty()) Bar { for ((b, t) in if (ring) listOf(5 to "5", 8 to "8", 10 to "10", 0 to "Never") else listOf(2 to "2", 5 to "5", 10 to "10", 0 to "Never")) Tab(t, says = if (b == 0) "Never" else "$t copies", wide = 62.dp) { lay(b) } }
        if (over && good) Go("Go on") { next(if (copies > 0) "$copies × ${abs(one)}° = ${copies * abs(one)}°" else null) } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val strip = if (ring) 0f else 50 * d
            val v = remember(slabs, w, h) { val fit = if (slabs.isEmpty()) Way.slabs("L", 1).flatten() else if (laying && copies == 0) slabs.take(piece.length * 3).flatten() else slabs.flatten(); View.fit(fit, Rect(0f, strip, w, h), 22 * d, (if (laying) 36 else if (ring) 88 else 66) * d).let { a -> if (laying && copies == 0) { val b = View.fit(slabs.take(piece.length).flatten(), Rect(0f, strip, w, h), 22 * d, 24 * d); val dir = Way.end(piece, 1).first; val k = min(a.u, 17 * d); View(Offset(w / 2 - (dir.x * k * 2.2).toFloat().coerceIn(-w * 0.36f, w * 0.36f), (strip + h) / 2 + (dir.y * k * 2.2).toFloat().coerceIn(-h * 0.3f, h * 0.3f)), b.c, k) } else a } }
            val mids = remember(slabs) { slabs.map { it.reduce(P::plus) / 5.0 } }; val heart = remember(mids) { if (mids.isEmpty()) P.O else mids.reduce(P::plus) / mids.size.toDouble() }; val hole = remember(mids, v) { if (mids.isEmpty()) 0f else ((mids.minOf { it far heart } - 1) * v.u).toFloat() }
            val set = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("yard").wakes(awake).semantics { contentDescription = if (slabs.isEmpty()) "An empty yard" else if (over) (if (copies == 0) "A path that goes straight away" else "A path of $total slabs that comes home") else "A path of ${if (laying) down.toInt() else piece.length} slabs" }) { val u = density; val t = time.value
                val on = if (laying) down else total.toFloat(); for ((i, s) in slabs.withIndex()) { val g = ease((on - i).coerceIn(0f, 1f)); if (g <= 0f) break; slab(s.map(v::at), (i / piece.length) % 2 == 0, g, u, v.u) }
                if (slabs.isEmpty()) { drawPath(pathOf(Way.slabs("L", 1)[0].map(v::at)), CLAY_DARK.copy(alpha = 0.55f), style = Stroke(1.8f * u, pathEffect = dashes(u))); drawCircle(Color.White, 6 * u, v.at(P.O)); drawCircle(CLAY_DARK, 6 * u, v.at(P.O), style = Stroke(2 * u)) }
                if (slabs.isNotEmpty()) { val o = v.at(P.O); drawCircle(Color.White, 6 * u, o); drawCircle(CLAY_DARK, 6 * u, o, style = Stroke(2 * u))
                    // The way runs straight to the middle of each slab, bends there, and runs straight out.
                    var dir = 0.0; val at = ArrayList<Offset>(); at += o; for ((i, c) in (if (laying) "" else piece).withIndex()) { dir += if (c == 'L') Way.BEND else -Way.BEND; at += v.at(mids[i]); at += v.at(Way.end(piece.take(i + 1), 1).first) }
                    if (ring && !laying) { val m = v.at(mids[0]); foam(m, 0.0, Way.BEND.toDouble(), 0.7f * v.u, u); drawLine(Hue.ink, m, m + ray(0.0) * (1.6f * v.u), 2 * u, StrokeCap.Round, dashes(u)) }
                    if (!laying) { drawPath(pathOf(at, false), Color.White.copy(alpha = 0.95f), style = Stroke(3 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)); if (at.size > 1) arrowTo(at.last(), at.last() + ray(dir) * (24 * u + if (stage.still) 0f else 3 * u * sin(t * 4)), u, Color(0xFF9C3A14), 3.4f); if (ring) stamp(set, "${Way.BEND}°", v.at(mids[0]) + ray(Way.BEND / 2.0) * (1.25f * v.u), u, size = 17f) }
                    if (laying && !over) { val k = (on.toInt()).coerceAtMost(total - 1); val c = slabs[k].reduce(P::plus) / 5.0; val e = slabs[(k + 1).coerceAtMost(total - 1)].reduce(P::plus) / 5.0; ant(v.at(mix(c, e, (on - k).toDouble().coerceIn(0.0, 1.0))), if (e == c) 0.0 else (e - c).dir, u * 1.1f) } }
                // The bends gather as foam in the middle of the ring, where the path leaves room for it.
                if (laying && copies != 0 && hole > 34 * u) { val r = min(40 * u, hole * 0.8f); val c = v.at(heart); var bend = 0; for (i in 0 until on.toInt().coerceAtMost(total)) bend += if (piece[i % piece.length] == 'L') Way.BEND else -Way.BEND; val turned = if (net < 0) -bend else bend
                    drawCircle(Color.White.copy(alpha = 0.45f), r, c); val part = if (turned != 0 && turned % 360 == 0) 360 else turned % 360; if (part != 0) foam(c, 0.0, part.toDouble(), r, u); drawCircle(Hue.foamEdge, r, c, style = Stroke(1.4f * u)); stamp(set, deg(turned), c, u, size = 16f) } }
            if (!ring) Row(Modifier.align(Alignment.TopCenter).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 4.dp).semantics(mergeDescendants = true) { contentDescription = "Your piece: " + if (piece.isEmpty()) "empty" else piece.map { if (it == 'L') "left" else "right" }.joinToString(", ") }, Arrangement.spacedBy(2.dp)) { for (i in 0 until Way.MOST) Canvas(Modifier.size(34.dp)) { val c = piece.getOrNull(i); if (c == null) drawCircle(Color(0xFFBDBBD8), 3.dp.toPx()) else bend(c, Color(0xFF9C3A14)) } } } } }

/** One slab of baked clay. It drops the last bit as it is laid. */
private fun DrawScope.slab(o: List<Offset>, first: Boolean, g: Float, u: Float, big: Float) { val c = o.reduce(Offset::plus) / 5f; val k = 1.25f - 0.25f * g; val q = o.map { c + (it - c) * k }; val p = pathOf(q); val e = (big / 20f).coerceIn(0.5f * u, 1.3f * u); val tone = if (first) CLAY else Color(0xFFE9A06F)
    drawPath(pathOf(q.map { it + Offset(1.5f * e, (2.5f + 9 * (1 - g)) * e) }), Color(0xFF27244A).copy(alpha = 0.2f * g)); drawPath(p, Brush.linearGradient(listOf(lerpWhite(tone, 0.25f), tone), p.getBounds().topLeft, p.getBounds().bottomRight), alpha = g); drawPath(pathOf(q.map { c + (it - c) * 0.82f }), Color.White.copy(alpha = 0.25f * g), style = Stroke(1.6f * e, join = StrokeJoin.Round)); drawPath(p, CLAY_DARK.copy(alpha = g), style = Stroke(1.5f * e, join = StrokeJoin.Round)) }
/** An arrow that bends left or right. */
private fun DrawScope.bend(way: Char, color: Color) { val u = density; val s = if (way == 'L') -1f else 1f; val c = center; val p = Path().apply { moveTo(c.x - s * 4 * u, c.y + 11 * u); quadraticTo(c.x - s * 4 * u, c.y - 3 * u, c.x + s * 5 * u, c.y - 6 * u) }; drawPath(p, color, style = Stroke(3 * u, cap = StrokeCap.Round)); val tip = Offset(c.x + s * 12 * u, c.y - 8.5f * u); val d = (tip - Offset(c.x + s * 3 * u, c.y - 5 * u)).let { it / it.getDistance() }; val n = Offset(-d.y, d.x); drawPath(pathOf(listOf(tip, tip - d * (9 * u) + n * (6 * u), tip - d * (9 * u) - n * (6 * u))), color) }
@Composable private fun Bend(way: Char, on: Boolean, onClick: () -> Unit) = Press(onClick, Modifier.semantics { contentDescription = if (way == 'L') "Bend left" else "Bend right" }, shape = RoundedCornerShape(15.dp), border = Color(0x33000000), enabled = on) { Canvas(Modifier.size(68.dp, 52.dp)) { bend(way, if (on) Color(0xFF9C3A14) else Color(0xFFBBB3C4)) } }
