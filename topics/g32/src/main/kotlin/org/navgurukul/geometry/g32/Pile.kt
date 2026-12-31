package org.navgurukul.geometry.g32

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.Eye
import org.navgurukul.geometry.kit.geo.Scene3
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.geo.rememberTilt
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** The three photos, and the paint of the crate sides that each one shows. */
internal enum class Shot(val word: String, val paint: Color, val turn: Double, val lift: Double) { FRONT("front", Color(0xFFE9873B), 0.0, 0.0), SIDE("side", Color(0xFF2E9C95), 90.0, 0.0), TOP("top", Color(0xFFF4C64A), 0.0, 90.0);
    /** Which squares it shows filled, as columns from the left and rows from the bottom. */
    fun of(p: Pile): Set<Cell> = when (this) { FRONT -> p.front.flatMapIndexed { x, h -> (0 until h).map { x to it } }.toSet(); SIDE -> p.side.flatMapIndexed { y, h -> (0 until h).map { y to it } }.toSet(); TOP -> p.h.indices.filter { p.h[it] > 0 }.map { it % p.w to it / p.w }.toSet() }
    fun wide(p: Pile) = if (this == SIDE) p.d else p.w; fun high(p: Pile) = if (this == TOP) p.d else 3 }
internal fun said(s: Shot, p: Pile) = when (s) { Shot.FRONT -> "Front photo: columns ${p.front.joinToString(", ")} high"; Shot.SIDE -> "Side photo: columns ${p.side.joinToString(", ")} high"; Shot.TOP -> "Top photo, rows from the front: ${(0 until p.d).joinToString("; ") { y -> (0 until p.w).filter { p.at(it, y) > 0 }.joinToString(" ") { "${it + 1}" }.ifEmpty { "empty" } }}" }

/** A printed photo. [p] null: not taken yet. [mine]: what it would show now, where that is different. */
@Composable internal fun Photo(s: Shot, p: Pile?, hour: Hour, side: Int = 72, mine: Pile? = null, alarm: Boolean = false, tick: Boolean = false, /** Says which side it is, where that matters. */ right: Boolean = false, modifier: Modifier = Modifier) = Column(modifier.semantics(mergeDescendants = true) { contentDescription = if (p == null) "No ${s.word} photo yet" else said(s, p) + if (tick) ". It matches" else "" }, horizontalAlignment = Alignment.CenterHorizontally) {
    Canvas(Modifier.size(side.dp)) { val w = 1.dp.toPx(); drawRoundRect(Color(0x33000000), Offset(2 * w, 3 * w), size, CornerRadius(4 * w)); drawRoundRect(if (p == null) Color(0x66FFFFFF) else Color(0xFFFFFDF6), cornerRadius = CornerRadius(4 * w)); if (p == null) { drawRoundRect(hour.ink.copy(alpha = 0.5f), cornerRadius = CornerRadius(4 * w), style = Stroke(1.5f * w, pathEffect = DASH)); return@Canvas }
        val n = maxOf(s.wide(p), s.high(p), 3); val k = size.width / (n + 0.7f); val left = (size.width - s.wide(p) * k) / 2; val base = (size.height + (if (s == Shot.TOP) p.d else n) * k) / 2; fun at(c: Cell) = Offset(left + c.first * k, base - (c.second + 1) * k)
        val was = s.of(p); val now = mine?.let(s::of) ?: was; for (c in was + now) { val both = c in was && c in now; if (c in was) drawRect(if (both) s.paint else s.paint.copy(alpha = 0.35f), at(c), Size(k, k)); drawRect(Color(0xFF4A2E12), at(c), Size(k, k), style = Stroke(1.6f * w)); if (!both) { drawLine(hour.cut, at(c) + Offset(k * 0.22f, k * 0.22f), at(c) + Offset(k * 0.78f, k * 0.78f), 3 * w, StrokeCap.Round); drawLine(hour.cut, at(c) + Offset(k * 0.78f, k * 0.22f), at(c) + Offset(k * 0.22f, k * 0.78f), 3 * w, StrokeCap.Round) } }
        if (s != Shot.TOP) drawLine(Color(0xFF4A2E12), Offset(left - 4 * w, base), Offset(left + s.wide(p) * k + 4 * w, base), 2.4f * w); if (alarm) drawRoundRect(hour.cut, cornerRadius = CornerRadius(4 * w), style = Stroke(4 * w)); if (tick) { val o = Offset(size.width - 13 * w, 13 * w); drawCircle(hour.fold, 10 * w, o); drawLine(Color.White, o + Offset(-4 * w, 0f), o + Offset(-1 * w, 4 * w), 2.6f * w, StrokeCap.Round); drawLine(Color.White, o + Offset(-1 * w, 4 * w), o + Offset(5 * w, -4 * w), 2.6f * w, StrokeCap.Round) } }
    T(if (right && s == Shot.SIDE) "right side" else s.word, sans(14.sp, hour.ink, FontWeight.SemiBold)) }

/** A crate in the air: over which stack, how high it stood, and whether it is coming back. */
internal class Flying(val x: Int, val y: Int, val k: Int, val back: Boolean)
@Stable internal class Yard(first: Pile, turn: Double, lift: Double, val still: Boolean) { val eye = Eye(turn, lift); var pile by mutableStateOf(first); var flying by mutableStateOf<Flying?>(null); var air by mutableFloatStateOf(0f)
    /** The biggest pile it has to have room for. */
    val room = first.copy(h = first.h.map { maxOf(it, 2) })
    fun sight(size: Size): Scene3 { val w = first(room.w); val d = first(room.d); val r = kotlin.math.sqrt(w * w + d * d + TALL * TALL) / 2; return sight(eye.turn, eye.lift, V3(w / 2, d / 2, TALL / 2 * 0.92), Offset(size.width / 2, size.height / 2), min(size.width, size.height) * 0.47f / r.toFloat()) }
    private fun first(n: Int) = n.toDouble(); companion object { const val TALL = 2.6 }
    fun send(x: Int, y: Int, k: Int, back: Boolean) { air = if (still) 1f else 0f; flying = if (still && !back) null else Flying(x, y, k, back) }
    fun step(dt: Float) { if (flying == null) return; air += dt / 0.75f; if (air >= 1f) { air = 0f; flying = null } } }

/** The four corners of one side of the crate that stands at (x, y, z): 0 top, 1 front, 2 right, 3 back, 4 left. */
private fun crate(x: Double, y: Double, z: Double, f: Int): List<V3> { val s = 0.965; val a = x + 1 - s; val b = x + s; val c = y + 1 - s; val d = y + s; val t = z + 0.985; return when (f) { 0 -> listOf(V3(a, c, t), V3(b, c, t), V3(b, d, t), V3(a, d, t)); 1 -> listOf(V3(a, c, z), V3(b, c, z), V3(b, c, t), V3(a, c, t)); 2 -> listOf(V3(b, c, z), V3(b, d, z), V3(b, d, t), V3(b, c, t)); 3 -> listOf(V3(b, d, z), V3(a, d, z), V3(a, d, t), V3(b, d, t)); else -> listOf(V3(a, d, z), V3(a, c, z), V3(a, c, t), V3(a, d, t)) } }
/** The sides that can be seen, the furthest first: (stack, crate from below, side). */
private fun seen(v: Scene3, p: Pile): List<Triple<Int, Int, Int>> { val xs = if (v.toward.x > 0) (0 until p.w) else (p.w - 1 downTo 0); val ys = if (v.toward.y > 0) (0 until p.d) else (p.d - 1 downTo 0); val sx = if (v.toward.x > 0) 2 else 4; val sy = if (v.toward.y > 0) 3 else 1; val out = ArrayList<Triple<Int, Int, Int>>()
    for (y in ys) for (x in xs) for (k in 0 until p.at(x, y)) { if (abs(v.toward.y) > 1e-3) out += Triple(x + y * p.w, k, sy); if (abs(v.toward.x) > 1e-3) out += Triple(x + y * p.w, k, sx); if (v.toward.z > 1e-3 && k == p.at(x, y) - 1) out += Triple(x + y * p.w, k, 0) }; return out }
private fun DrawScope.crateSide(v: Scene3, o: List<Offset>, n: V3, f: Int, path: Path, goods: Goods, fade: Float) { val px = 1.dp.toPx(); val base = when (f) { 0 -> Shot.TOP.paint; 1, 3 -> Shot.FRONT.paint; else -> Shot.SIDE.paint }; val c = shaded(base, light(v, n) * 0.7f + 0.3f).copy(alpha = fade); path.shape(o); drawPath(path, c); val dark = lerp(c, Color(0xFF3A1F08), 0.62f).copy(alpha = fade)
    if (f == 0) { val r = (o[1] - o[0]).getDistance() * 0.15f; if ((o[3] - o[0]).getDistance() > r * 2.5f) for (i in 0..3) { val q = o.at(if (i % 2 == 0) 0.29 else 0.71, if (i < 2) 0.29 else 0.71); drawCircle(goods.skin.copy(alpha = fade), r, q); drawCircle(Color(0x66FFFFFF).copy(alpha = 0.4f * fade), r * 0.28f, q - Offset(r * 0.3f, r * 0.35f)) } }
    else { for (t in listOf(0.33, 0.66)) drawLine(dark.copy(alpha = 0.55f * fade), o.at(0.03, t), o.at(0.97, t), 2.2f * px); for (s in listOf(0.13, 0.87)) for (t in listOf(0.17, 0.5, 0.83)) drawCircle(dark.copy(alpha = 0.7f * fade), 1.4f * px, o.at(s, t)) }
    path.shape(o); drawPath(path, dark, style = Stroke(1.8f * px)) }
internal fun DrawScope.pile(v: Scene3, y: Yard, path: Path, goods: Goods, places: Boolean, hour: Hour, chosen: Int? = null) { val p = y.pile; val px = 1.dp.toPx(); val f = y.flying
    if (v.toward.z > 0.05) { shade(v, p.h.indices.filter { p.h[it] > 0 }.flatMap { i -> listOf(crate((i % p.w).toDouble(), (i / p.w).toDouble(), p.h[i] - 1.0, 0)) }, path, Color(0x26502C00)); if (places) for (i in p.h.indices) { val x = (i % p.w).toDouble(); val q = (i / p.w).toDouble(); path.shape(listOf(V3(x + .05, q + .05, 0.0), V3(x + .95, q + .05, 0.0), V3(x + .95, q + .95, 0.0), V3(x + .05, q + .95, 0.0)).map(v::at)); drawPath(path, Color(0x40FFFFFF)); drawPath(path, hour.ink.copy(alpha = 0.55f), style = Stroke(1.4f * px, pathEffect = DASH)) } }
    val up = if (f == null) 0.0 else if (f.back) sin(y.air * Math.PI) * 0.7 else 0.0
    for ((i, k, s) in seen(v, p)) { val lift = if (f != null && f.back && i == f.x + f.y * p.w && k == f.k) up else 0.0; val q = crate((i % p.w).toDouble(), (i / p.w).toDouble(), k + lift, s); crateSide(v, q.map(v::at), outward(q), s, path, goods, 1f) }
    if (chosen != null && p.h[chosen] > 0) { path.shape(crate((chosen % p.w).toDouble(), (chosen / p.w).toDouble(), p.h[chosen] - 1.0, 0).map(v::at)); drawPath(path, SPLASH, style = Stroke(4 * px)) }
    if (f != null && !f.back) { val z = f.k + ease(y.air.toDouble()) * 2.2; for (s in listOf(if (v.toward.y > 0) 3 else 1, if (v.toward.x > 0) 2 else 4, 0)) { val q = crate(f.x.toDouble(), f.y.toDouble(), z, s); if (outward(q) dot v.toward > 1e-3) crateSide(v, q.map(v::at), outward(q), s, path, goods, 1 - y.air) } } }

/** Crates one can walk round and tap. */
@Composable internal fun BoxWithConstraintsScope.PileBench(y: Yard, hour: Hour, goods: Goods, walk: Boolean, onStack: ((Int, Int) -> Unit)? = null, places: Boolean = false, lift: () -> Double? = { null }, onLook: () -> Unit = {}, arrows: Boolean = walk) { val size = constraints.box(); val px = dp(1.dp); val path = remember { Path() }; val scope = rememberCoroutineScope()
    rememberFrames(on = y.flying != null) { y.step(it) }
    fun view(): Scene3 { lift()?.let { l -> if (abs(l - y.eye.lift) > 0.2) { val v = Eye(y.eye.turn, l); return Yard(y.pile, v.turn, v.lift, true).sight(size) } }; return y.sight(size) }
    fun hit(at: Offset): Int? { val v = view(); val p = y.pile; seen(v, p).asReversed().firstOrNull { (i, k, s) -> holds(crate((i % p.w).toDouble(), (i / p.w).toDouble(), k.toDouble(), s).map(v::at), at) }?.let { return it.first }; return if (places && v.toward.z > 0.05) p.h.indices.firstOrNull { i -> holds(listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 1.0).map { (a, b) -> v.at(V3(i % p.w + a, i / p.w + b, 0.0)) }, at) } else null }
    Canvas(Modifier.fillMaxSize().testTag("pile").semantics { contentDescription = "A pile of crates" }.fingerFor(walk to (onStack != null), { true }, { _, by -> if (walk) { y.eye.turn -= by.x / px * 0.5; lift()?.let { y.eye.lift = it }; y.eye.lift = (y.eye.lift + by.y / px * 0.4).coerceIn(0.0, 90.0); onLook() } }, { at, tapped -> if (tapped && onStack != null) hit(at)?.let { onStack(it % y.pile.w, it / y.pile.w) } })) {
        val v = view(); drawRect(SUN, Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3)); floor(v, hour.ink.copy(alpha = 0.10f), 1.0, 7); pile(v, y, path, goods, places, hour) }
    if (onStack != null) for (i in y.pile.h.indices) key(i) { val a = i % y.pile.w; val b = i / y.pile.w; Ghost("Place ${a + 1} from the left, ${b + 1} from the front: ${y.pile.h[i]}", { view().at(V3(a + 0.5, b + 0.5, y.pile.h[i].toDouble())) }, 40.dp) { onStack(a, b) } }
    if (arrows) { fun by(t: Double) { onLook(); if (y.still) y.eye.turn += t else scope.launch { y.eye.go(y.eye.turn + t, y.eye.lift, 300) } }; Pick("‹", says = "Walk left", modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) { by(-45.0) }; Pick("›", says = "Walk right", modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)) { by(45.0) } } }
private val SUN = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0x33FFFFFF), Color.Transparent))
internal fun holds(o: List<Offset>, p: Offset): Boolean { var side = 0; for (i in o.indices) { val a = o[i]; val b = o[(i + 1) % o.size]; val c = (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x); val s = if (c > 0) 1 else if (c < 0) -1 else 0; if (s != 0) { if (side == 0) side = s else if (side != s) return false } }; return true }

private enum class On { GUESS, WALK, SHOOT, BET, TAKE, SAVED, CHECK, BUILD, FULL }
private fun lost(a: Pile, b: Pile) = Shot.entries.firstOrNull { it.of(a) != it.of(b) }
/** A pile that must look the same from three sides, with as few crates as will do. */
@Composable internal fun LookWay(stage: Stage) { val hour = Hour.NOON; val rng = stage.rng; val depth = stage.depth; val goods = remember { Goods.of(stage.scene().life) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val scope = rememberCoroutineScope()
    val full = remember { Pile.full(if (depth <= 1) 2 else 3) }; val goal = remember { if (depth < 3) full else generateSequence { Pile.any(3, 3, rng, rng.nextBoolean()).fullest() }.first { it.total - it.leanest().total in 3..9 && it.front.max() == 3 } }; val least = remember { goal.leanest().total }
    val y = remember { if (depth <= 1) Yard(full, 0.0, 0.0, stage.still) else Yard(if (depth < 3) full else goal.copy(h = goal.h.map { 0 }), 30.0, 32.0, stage.still) }
    var on by remember { mutableStateOf(if (depth <= 1) On.GUESS else if (depth == 2) On.BET else On.BUILD) }; var bet by remember { mutableIntStateOf(0) }; var note by remember { mutableStateOf("") }; var taken by remember { mutableStateOf(if (depth <= 1) emptySet() else Shot.entries.toSet()) }; var alarm by remember { mutableStateOf<Pair<Shot, Pile>?>(null) }; val back = remember { ArrayList<Pile>() }; var taking by remember { mutableStateOf(false) }; var told by remember { mutableStateOf(false) }; var walked by remember { mutableFloatStateOf(0f) }; var small by remember { mutableIntStateOf(99) }
    val tilt = rememberTilt(); var lean by remember { mutableStateOf(!stage.still && !stage.moving) }
    fun lift(): Double? = if (on == On.SHOOT && lean) tilt.value?.let { (90 - it.pitch).coerceIn(0.0, 90.0) } else null
    fun nowAt(): Shot? { val l = lift() ?: y.eye.lift; val t = ((y.eye.turn % 360) + 540) % 360 - 180; return Shot.entries.firstOrNull { it !in taken && if (it == Shot.TOP) l > 74 else l < 15 && (abs(t - it.turn) < 15 || it == Shot.SIDE && abs(t + it.turn) < 15) } }
    val ready by remember { derivedStateOf { nowAt() } }
    fun click(s: Shot) { sounds.pop(); buzz(); taken = taken + s; y.eye.turn = if (s == Shot.SIDE && y.eye.turn < 0) -s.turn else s.turn; y.eye.lift = s.lift; lean = !stage.still && !stage.moving; if (taken.size == 3) { on = On.TAKE; note = ""; lean = false; if (stage.still) { y.eye.turn = 30.0; y.eye.lift = 32.0 } else scope.launch { y.eye.go(30.0, 32.0, 700) } } }
    fun take(a: Int, b: Int) { if (y.flying != null) return; val p = y.pile; val h = p.at(a, b); alarm = null; if (on == On.TAKE) { if (h == 0) return; val next = p.with(a, b, -1); val l = lost(full, next); if (l == null) { back += p; y.pile = next; y.send(a, b, h - 1, false); sounds.pop(); note = "" } else { alarm = l to next; y.send(a, b, h - 1, true); sounds.thud(); note = "Then the '${l.word}' photo would change. It goes back." } }
        else if (on == On.BUILD || on == On.FULL) { if (taking) { if (h == 0 || on == On.FULL) return; back += p; y.pile = p.with(a, b, -1); y.send(a, b, h - 1, false) } else { if (h == 3) return; val next = p.with(a, b, 1); if (on == On.FULL) { val l = lost(goal, next); if (l != null) { alarm = l to next; sounds.thud(); note = "One more there, and the '${l.word}' photo would change."; return } }; back += p; y.pile = next; y.send(a, b, h, true); sounds.pop(); note = "" } } }
    val gone = full.total - y.pile.total; val stuck = on == On.TAKE && y.pile.spare().isEmpty(); val best = y.pile.total == least; val match = Shot.entries.filter { it.of(y.pile) == it.of(goal) }
    val say = when (on) { On.GUESS -> "A pile of crates, seen from the 'front'. How many crates are in it?"
        On.WALK -> if (walked < 40) "You said $bet. Now walk round the pile: drag 'sideways'." else if (bet == 8) "'8' crates, as you said. The front photo hides 4 of them." else "There are '8' crates. The front photo hides the 4 behind."
        On.SHOOT -> if (taken.isEmpty()) "Photograph it from 'front', 'side' and 'top'. Drag, or tilt the phone." else "Now from the ${Shot.entries.filter { it !in taken }.joinToString(" and the ") { "'${it.word}'" }}."
        On.BET -> "How many of 27 crates can you take away without 'changing' a photo?"
        On.TAKE -> note.ifEmpty { if (gone == 0) "Tap a crate to take it away. All three photos must stay the 'same'." else if (!stuck) "$gone gone, and the photos are the 'same'. Another?" else if (best) (if (depth <= 1) "No other can go. 'Six' crates look just like eight!" else "'${gone}' gone${if (bet == gone) ", as you said" else ", and you said $bet"}. Fifteen crates look like 27.") else "No other can go from here. Yet someone took away 'more': put one back and look again." }
        On.SAVED, On.CHECK -> ""
        On.BUILD -> if (told) (if (best) "'$least' it is: no pile with fewer gives these photos." else "It can be done with '$least'. Can one tall stack serve two photos?") else note.ifEmpty { if (y.pile.total == 0) "These are photos of a pile. Build one like it, with the 'fewest' crates." else if (match.size < 3) "Tap a place to add a crate, until all three photos 'match'." else "All three match. Is that the 'fewest' crates that will do?" }
        On.FULL -> note.ifEmpty { if (y.pile.total == goal.total) "'${goal.total}' is the most: the same photos, from $least up to ${goal.total} crates." else "And the 'most'? Add crates as long as all three photos stay the same." } }
    if (on == On.CHECK) { val pile = remember { generateSequence { Pile.any(3, 2, rng, false) }.first { it.side.toSet().size == 2 && it.side != it.front.take(2) } }; val q = remember { Make.photos(pile, Task.Shot.SIDE).also { stage.asked() } }; AskOne(stage, q, false, { t -> stage.answered(q, t.given, t.right, guess = t.guess, stage = 1) }) { stage.done(Keep.pile(1, 8, 6)) }; return }
    Place(say, hour, high = 128, pad = { when (on) {
        On.GUESS -> { Tally(12, bet, if (bet == 1) "crate" else "crates", hour) { bet = it }; Go("That many", enabled = bet > 0) { on = On.WALK } }
        On.WALK -> { Sum(if (walked < 40) "front photo: 4 squares" else "front photo 4,  pile '8'", hour); Go("Go on", enabled = walked >= 40) { on = On.SHOOT } }
        On.SHOOT -> Reach { for (s in Shot.entries) Pick(s.word.replaceFirstChar { it.uppercase() }, enabled = s !in taken) { lean = false; if (stage.still) click(s) else scope.launch { y.eye.go(s.turn, s.lift, 600); click(s) } }; Go("Click", enabled = ready != null) { ready?.let(::click) } }
        On.BET -> { Tally(26, bet, if (bet == 1) "crate" else "crates", hour) { bet = it }; Go("Try it", enabled = bet > 0) { stage.answered(Make.photos(full, Task.Shot.FEWEST), "${27 - bet}", stage = 3); on = On.TAKE } }
        On.TAKE -> { Sum("${full.total} − $gone = '${y.pile.total} crates'", hour); Reach { if (gone > 0) Pick("Put one back", enabled = !(stuck && best)) { back.removeLastOrNull()?.let { y.pile = it; alarm = null; note = "" } }; if (stuck && best || depth > 1 && gone >= 8 && stuck) Go(if (stuck && best) "Go on" else "That's enough") { if (depth <= 1) on = On.CHECK else stage.done(Keep.pile(2, 27, y.pile.total)) } } }
        On.BUILD -> { Sum("'${y.pile.total} crates'", hour); Reach { if (told) { if (!best) Pick("Try again") { told = false }; Go("Go on") { on = On.FULL; taking = false; told = false; note = "" } } else { Pick(if (taking) "Taking away" else "Adding", on = taking, says = if (taking) "Taking away: change to adding" else "Adding: change to taking away") { taking = !taking }; Go("The fewest", enabled = match.size == 3) { if (bet == 0) { bet = 1; stage.answered(Make.photos(goal, Task.Shot.FEWEST), "${y.pile.total}", stage = 3) }; small = min(small, y.pile.total); told = true } } } }
        On.FULL -> { Sum("fewest $least,  now '${y.pile.total} crates'", hour); Go(if (y.pile.total == goal.total) "Go on" else "That is all", enabled = y.pile.total > least) { if (y.pile.total == goal.total) stage.done(Keep.pile(3, goal.total, small, least)) else { val i = goal.h.indices.first { goal.h[it] > y.pile.h[it] }; note = "Not yet. Look at place ${i % 3 + 1} from the left, ${i / 3 + 1} from the front." } } }
        else -> {} } }) { val tall = constraints.maxHeight; val low = dp(330.dp); val photos = on != On.GUESS && on != On.WALK && on != On.BET || depth > 1
        Column(Modifier.fillMaxSize()) { if (photos) Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) { for (s in Shot.entries) Photo(s, (if (depth < 3) full else goal).takeIf { s in taken }, hour, if (tall < low) 56 else 74, mine = alarm?.takeIf { it.first == s }?.second, alarm = alarm?.first == s, tick = on == On.BUILD && s in match && y.pile.total > 0, right = depth > 2) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { PileBench(y, hour, goods, walk = on != On.GUESS, onStack = if (on == On.TAKE || on == On.BUILD && !told || on == On.FULL) ::take else null, places = depth > 2, lift = ::lift, onLook = { if (on == On.SHOOT) lean = false; if (on == On.WALK) walked = maxOf(walked, abs(y.eye.turn).toFloat()) }) } }
        LaunchedEffect(y.eye.turn) { if (on == On.WALK) { walked = maxOf(walked, abs(y.eye.turn).toFloat()); y.eye.lift = maxOf(y.eye.lift, min(26.0, abs(y.eye.turn) * 0.6)) } } }
}
