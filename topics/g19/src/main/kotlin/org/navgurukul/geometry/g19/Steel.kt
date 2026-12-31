package org.navgurukul.geometry.g19

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.math.Rat
import org.navgurukul.geometry.core.math.r
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Spot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.inCorner
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// "One Shape of Steel": a press cuts triangles of one shape on any beam. Plan them all, cut, and see whether the right beam fits the gap.

private val STEEL = Color(0xFF9DB2C8); private val STEEL_LIT = Color(0xFFE6EEF6); private val EMBER = Color(0xFFFF9A47); private val ROCK = Color(0xFF6A5A52)

@Composable
internal fun Steel(stage: Stage) { val sounds = LocalSounds.current; var level by remember { mutableIntStateOf((1 + (stage.level() * 6).toInt()).coerceIn(1, 6)) }; var round by remember { mutableIntStateOf(0) }; var best by remember { mutableStateOf("") }
    fun end() = stage.done(Keepsake("In triangles of one 'shape', one number does every side. Go from beam to beam, and the numbers multiply.", "AB/DE = BC/EF = CA/FD", best))
    if (level >= 6) SetForElla(stage, round) { best = it; end() } else Bridge(stage, level, round, { best = it }, { round++; level = (level + 1).coerceAtMost(6); sounds.pop() }, ::end) }

/** The bridge site: two rocks with stone slots, the gap between them, the beam that is dropped in, the bus. [drop]: how far down the beam is, 0 to 1; [fit]: its length compared to the gap. */
private fun DrawScope.gorge(set: GeoSetter, path: Path, box: Rect, gap: String, drop: Float, fit: Double?, bus: Float) { val d = density; val l = box.left + box.width * 0.27f; val r = box.left + box.width * 0.73f; val y = box.top + box.height * 0.56f; val w = r - l
    drawRect(Brush.verticalGradient(listOf(Color(0xFF47506B), Color(0xFFB4694A)), box.top, box.bottom), box.topLeft, box.size); path.rewind(); path.moveTo(box.left, y - 26 * d); path.lineTo(box.width * 0.2f, y - 46 * d); path.lineTo(box.width * 0.42f, y - 18 * d); path.lineTo(box.width * 0.62f, y - 50 * d); path.lineTo(box.width * 0.86f, y - 22 * d); path.lineTo(box.right, y - 38 * d); path.lineTo(box.right, box.bottom); path.lineTo(box.left, box.bottom); path.close(); drawPath(path, Color(0x552B2A3A))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A3340), Color(0xFF15161C)), y, box.bottom), Offset(l, y), Size(w, box.bottom - y)); for (s in 0..1) { val x0 = if (s == 0) box.left else r; val x1 = if (s == 0) l else box.right; path.rewind(); path.moveTo(x0, y); path.lineTo(x1, y); if (s == 0) { path.lineTo(x1 - 8 * d, box.bottom); path.lineTo(x0, box.bottom) } else { path.lineTo(x1, box.bottom); path.lineTo(x0 + 8 * d, box.bottom) }; path.close(); drawPath(path, ROCK); drawRect(Color(0xFF8D7A6C), Offset(x0, y), Size(x1 - x0, 5 * d)) }
    val slot = 9 * d; for (x in listOf(l - slot, r)) drawRect(Color(0xFF2A2426), Offset(x, y), Size(slot, 11 * d))
    val dim = y + 30 * d; drawLine(Color.White, Offset(l + 3 * d, dim), Offset(r - 3 * d, dim), 1.5f * d); for (x in listOf(l + 2 * d, r - 2 * d)) drawLine(Color.White, Offset(x, dim - 6 * d), Offset(x, dim + 6 * d), 2 * d); pill(set, gap, Offset((l + r) / 2, dim), Color(0xFF15161C), Color.White, 19)
    if (fit != null) { val full = w + 2 * slot - 2 * d; val long = (full * fit).toFloat(); val rest = if (abs(fit - 1) < 1e-9) y else if (fit > 1) y - 11 * d else y + (box.bottom - y) * 0.7f; val by = box.top + 8 * d + (rest - box.top - 8 * d) * drop; drawRoundRect(EMBER.copy(alpha = 0.35f), Offset((l + r) / 2 - long / 2 - 3 * d, by - 3 * d), Size(long + 6 * d, 16 * d), CornerRadius(4 * d)); drawRoundRect(if (abs(fit - 1) < 1e-9) STEEL_LIT else Color(0xFFFFB08A), Offset((l + r) / 2 - long / 2, by), Size(long, 10 * d), CornerRadius(2 * d)) }
    val bx = box.left + 10 * d + (box.width - 62 * d) * bus; drawRoundRect(Color(0xFFFFC94A), Offset(bx, y - 25 * d), Size(42 * d, 20 * d), CornerRadius(4 * d)); for (i in 0..2) drawRect(Color(0xFF2C4A63), Offset(bx + (5 + 12 * i) * d, y - 21 * d), Size(9 * d, 8 * d)); for (i in 0..1) drawCircle(Color(0xFF1A1A1F), 4.5f * d, Offset(bx + (10 + 22 * i) * d, y - 4.5f * d)) }

/** One beam as a chip: its number, or the side of the triangle that will make it. */
internal class Chip(val text: String, val from: Pair<Int, Int>?)

@Composable
private fun Bridge(stage: Stage, level: Int, round: Int, onBest: (String) -> Unit, onNext: () -> Unit, onEnd: () -> Unit) { val t = Hue.works; val board = remember(level, round) { Board.make(level, stage.rng) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val names = rememberNames(); val path = remember { Path() }; val scope = rememberCoroutineScope(); val q = remember(round) { stage.asked(); board.asked() }
    val poses = remember(round) { board.dies.map { d -> val ps = sided(d[0].toDouble(), d[1].toDouble(), d[2].toDouble()); val f = if (level >= 2 && stage.rng.nextBoolean()) ps.map { P(-it.x, it.y) } else ps; f.map(stage.sits(f, if (level >= 2) 0.5 else 0.2)) } }; val look = remember(round) { Look.of(poses[0]) }
    val plan = remember(round) { mutableStateListOf<Lay>() }; var sel by remember(round) { mutableIntStateOf(0) }; var cut by remember(round) { mutableIntStateOf(-1) }; var beat by remember(round) { mutableStateOf("PLAN") }; var tries by remember(round) { mutableIntStateOf(0) }; var helped by remember(round) { mutableIntStateOf(0) }; var ghost by remember(round) { mutableStateOf<Offset?>(null) }; val drop = rememberEase(0.0, stage.still, round); val bus = rememberEase(0.0, stage.still, round); var shown by remember(round) { mutableStateOf(false) }
    val beams = board.beams(plan); val near = if (plan.size == board.count) board.nearest(beams) else 0; val live = beat == "PLAN"; val full = plan.size == board.count; fun known(i: Int) = i == 0 || cut >= (i - 1) / 2;
        fun left(d: Int) = board.uses - plan.count { it.die == d }
    val worn = level == 5; val need = board.gap / beams[near]
    fun lay(die: Int, side: Int) { if (!live || full || left(die) <= 0) { sounds.thud(); return }; plan += Lay(die, side, sel); sel = plan.size * 2 - 1; buzz(); sounds.pop() }
    fun go() { beat = "CUT"; tries++; scope.launch { for (i in 0 until board.count) { if (!stage.still) delay(620); cut = i; sounds.note(260.0 + 60 * i, 200) }; if (!stage.still) delay(500); val got = board.beams(plan)[board.nearest(board.beams(plan))]; val ok = got == board.gap; if (tries == 1 && !shown) stage.answered(q, num(got), ok, hints = helped, guess = board.luck, look = look, stage = q.stage)
        drop.go(1.0, 900) { if (ok) { beat = "WON"; sounds.good(); onBest("${board.start} m made ${num(board.gap)} m: " + plan.map { l -> "${board.dies[l.die][l.side]}" }.joinToString(", ") { "side $it laid down" } + "."); bus.go(1.0, 1700) } else { beat = "MISS"; sounds.thud() } } } }
    fun again() { plan.clear(); sel = 0; cut = -1; drop.set(0.0); beat = "PLAN" }
    val got = beams[near]; val k = num(need); val far = num(board.gap / board.start.r)
    val say = when (beat) { "PLAN" -> if (helped > 0) (when (helped) { 1 -> "How many 'times' as long as your ${board.start} m must the last beam be?"; 2 -> "${num(board.gap)} is '$far times' ${board.start}. " + if (board.count == 1) "Which two sides of the steel go together like that?" else "Your ${if (board.count == 2) "two" else "three"} steps together must make that."; else -> key(board) }) else if (full) "The plan is ready. Will one of the new beams be '${num(board.gap)} m' long?" else if (plan.isNotEmpty()) "Two new beams, not measured yet. Pick 'any' beam below, then a side to lay on it." else when (level) { 1 -> "The gap needs a beam of '${num(board.gap)} m'. The press cuts this 'shape' in any size."; 2 -> "Cut 'two' triangles of this shape, to end with a beam of '${num(board.gap)} m'."; 3 -> "Two 'different' shapes, one triangle of each, to end with '${num(board.gap)} m'."; 4 -> "'Three' triangles of one shape, to end with a beam of '${num(board.gap)} m'."; else -> "The numbers are 'worn off' the steel. Find each side by the corner it faces." }
        "CUT" -> "The press is cutting."; "WON" -> "It drops in. " + if (board.count == 1) "${board.start} ${times(board.gap / board.start.r)} is ${num(board.gap)}." else "Step by step: " + road(board, plan) + "."; else -> "${num(got)} m ${if (got < board.gap) "falls short" else "sticks out"}. It must be '$k times' as long." }
    val under = if (beat == "PLAN" && helped == 0 && plan.isEmpty()) "Tap the side to lay on your beam, or drag the beam there." else ""
    Place(t, say, under, low = 380, pad = { when (beat) { "PLAN" -> Line { if (plan.isNotEmpty()) Key("Take back", Icon.BACK, repeats = false) { plan.removeAt(plan.lastIndex); sel = sel.coerceAtMost(plan.size * 2) } else if (tries > 0 && helped < 3 || helped in 1..2) Card("Hint") { helped++; if (helped == 3) shown = true }; Go(t, "Cut", full) { go() } }
        "CUT" -> Go(t, "Cut", false) {}; "WON" -> Line { Go(t, "Next bridge", onTap = onNext); Card("Enough") { onEnd() } }; else -> Line { Go(t, "Try again") { again() }; Card("Hint") { helped = (helped + 1).coerceAtMost(3); if (helped == 3) shown = true; again() }; Card("Enough") { onEnd() } } } }) { area -> val dens = LocalDensity.current; val d = dens.density
        val site = Rect(0f, 0f, area.width, area.height * 0.33f); val n = board.dies.size; val rows = 1 + (board.count * 2) / 5; val rack = 58 * d * rows; val mid = Rect(0f, site.bottom + 6 * d, area.width, area.height - rack - 6 * d); val plots = remember(area, round) { poses.mapIndexed { i, ps -> val x = Rect(mid.left + mid.width * i / n, mid.top, mid.left + mid.width * (i + 1) / n, mid.bottom); fitIn(ps, x, (if (n == 1) 40 else 30) * d) } }
        val count = 1 + plan.size * 2; val per = 5; val slotW = min((area.width - 14 * d) / per, 74 * d); fun chip(i: Int): Offset { val row = i / per; val inRow = min(per, count - row * per); return Offset(area.width / 2 + (i % per - (inRow - 1) / 2f) * slotW, mid.bottom + 6 * d + 29 * d + row * 58 * d) }
        fun sideMid(die: Int, s: Int): Offset { val (a, b) = facing(poses[die], s); return plots[die].at((a + b) / 2.0) }
        fun nearestSide(o: Offset): Pair<Int, Int>? = (0 until n).flatMap { i -> (0..2).map { i to it } }.map { (i, s) -> val (a, b) = facing(poses[i], s); val x = plots[i].at(a); val y = plots[i].at(b); val u = y - x; val v = o - x; val k1 = ((u.x * v.x + u.y * v.y) / u.getDistanceSquared()).coerceIn(0f, 1f); (i to s) to (o - x - u * k1).getDistance() }.minBy { it.second }.takeIf { it.second < 34 * d }?.first
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A gorge ${num(board.gap)} metres wide, a press for steel triangles, and your beams"; shows(Seen(beat, { Offset.Zero }, board, plan.toList())) }.fingerFor(beat to round, { o -> val i = (0 until count).minByOrNull { (chip(it) - o).getDistance() }; if (live && i != null && (chip(i) - o).getDistance() < 34 * d) { sel = i; ghost = o; true } else live && nearestSide(o) != null }, { o, _ -> if (ghost != null) ghost = o }, { o, tap -> val g = ghost; ghost = null; val s = nearestSide(o); if (s != null && (tap || g != null)) lay(s.first, s.second) })) {
            gorge(set, path, site, "${num(board.gap)} m", drop.v.toFloat(), if (beat == "PLAN" || cut < board.count - 1) null else (got / board.gap).toDouble(), bus.v.toFloat())
            val over = ghost?.let { nearestSide(it) }; for (i in 0 until n) { val pl = plots[i]; pl.ink.clear(); val ps = poses[i]; val c = centroid(ps); val out = left(i) <= 0; path.again(3, true) { pl.at(ps[it]) }; drawPath(path, STEEL.copy(alpha = if (out) 0.18f else 0.30f)); for (s in 0..2) { val (a, b) = facing(ps, s); val hot = over == i to s; drawLine(Color.Black.copy(alpha = 0.4f), pl.at(a), pl.at(b), 11 * d, StrokeCap.Round); drawLine(if (hot) EMBER else if (out) STEEL.copy(alpha = 0.62f) else STEEL, pl.at(a), pl.at(b), 8 * d, StrokeCap.Round); if (!out) drawLine(STEEL_LIT, pl.at(a), pl.at(b), 2 * d, StrokeCap.Round); pl.ink.line(pl.at(a), pl.at(b), 8 * d) }
                val tags = if (!worn) (0..2).map { s -> facing(ps, s).let { (a, b) -> onSide("${board.dies[i][s]}", a, b, c, Color.White, 22f, "$i s$s") } } else { val deg = corners3(ps); val seen = (0..2).sortedBy { deg[it] }.take(2); for (s in seen) corner(pl, ps[(s + 1) % 3], ps[s], ps[(s + 2) % 3], Hue.LIT[s], fill = false); seen.map { s -> inCorner("${deg[s].roundToInt()}°", ps[(s + 1) % 3], ps[s], ps[(s + 2) % 3], color = Color.White, size = 17f, key = "c$s") } }
                names(pl, names, tags, t.mid); if (board.uses > 1 || n > 1) pill(set, if (out) "used" else "${left(i)} left", Offset(mid.left + mid.width * (i + 0.5f) / n, mid.top + 10 * d), Color(0xFF15161C), if (out) STEEL else EMBER, 14) }
            if (worn) { val deg = corners3(poses[0]); (0..2).sortedBy { deg[it] }.forEachIndexed { j, s -> pill(set, "${board.dies[0][s]} faces ${deg[s].roundToInt()}°", Offset(area.width * (0.18f + 0.32f * j), mid.bottom - 6 * d), Color(0xFF15161C), STEEL_LIT, 14) } }
            val most = max(board.gap.toDouble(), (0 until count).filter { known(it) }.maxOf { beams[it].toDouble() }); for (i in 0 until count) beam(set, chip(i), slotW, if (known(i)) num(beams[i]) else "?", if (known(i)) (beams[i].toDouble() / most).toFloat() else 0f, if (i == 0) null else plan[(i - 1) / 2].let { l -> val others = (0..2).filter { it != l.side }; "${board.dies[l.die][l.side]} → ${board.dies[l.die][others[(i - 1) % 2]]}" }, i == sel && live && !full, i == near && beat != "PLAN" && cut == board.count - 1)
            ghost?.let { g -> drawLine(EMBER.copy(alpha = 0.85f), g - Offset(34 * d, 0f), g + Offset(34 * d, 0f), 9 * d, StrokeCap.Round) } }
        if (live) { for (i in 0 until n) for (s in 0..2) org.navgurukul.geometry.kit.QuietSpot(if (worn) "Side ${"abc"[s]} of the steel" else if (n > 1) "Side ${board.dies[i][s]} of steel ${i + 1}" else "Side ${board.dies[i][s]} of the steel", sideMid(i, s)) { lay(i, s) }; for (i in 0 until count) org.navgurukul.geometry.kit.QuietSpot("Beam ${i + 1}" + if (known(i)) ", ${num(beams[i])} metres" else ", not measured", chip(i), 52.dp) { sel = i; buzz() } } } }
/** A steel beam on the rack: its length in metres and, once it is measured, a light bar [long] times the full width, one scale for all of them. Below it, which side it comes from. */
private fun DrawScope.beam(set: GeoSetter, at: Offset, w: Float, text: String, long: Float, from: String?, on: Boolean, hit: Boolean) { val d = density; val s = Size(w - 8 * d, 32 * d); val o = Offset(at.x - s.width / 2, at.y - 24 * d); drawRoundRect(if (on) EMBER else if (hit) STEEL_LIT else STEEL, o, s, CornerRadius(4 * d)); if (long > 0) { drawRect(Color.Black.copy(alpha = 0.45f), o + Offset(4 * d, s.height - 8 * d), Size(s.width - 8 * d, 5 * d)); drawRect(Color.White, o + Offset(4 * d, s.height - 8 * d), Size((s.width - 8 * d) * long.coerceAtMost(1f), 5 * d)) }; if (on) drawRoundRect(Color.White, o, s, CornerRadius(4 * d), style = Stroke(2.5f * d)); val m = set.set(text, org.navgurukul.geometry.kit.display(18.sp, Color(0xFF16202B))); m.draw(this, Offset(at.x - m.w / 2, o.y + (s.height - m.h) / 2 - if (long > 0) 3 * d else 0f)); if (from != null) { val f = set.set(from, sans(14.sp, Color(0xFFFFF4E8), align = TextAlign.Center)); f.draw(this, Offset(at.x - f.w / 2, o.y + s.height + 2 * d)) } }
/** The beams from the first one to the one that fits: 16 → 20 → 25. */
private fun road(b: Board, plan: List<Lay>): String { val bs = b.beams(plan); var i = bs.indexOfLast { it == b.gap }; val out = ArrayList<Rat>(); while (i > 0) { out += bs[i]; i = plan[(i - 1) / 2].beam }; return (listOf(bs[0]) + out.reversed()).joinToString(" → ") { num(it) } }
/** One way across, in words. */
private fun key(b: Board): String { val bs = b.beams(b.key); return b.key.joinToString(". ") { l -> "Lay the '${b.dies[l.die][l.side]}' on the ${num(bs[l.beam])}" } + "." }

// ------------------------------------------------------------------------------------------------ set a gap for Ella

@Composable
private fun SetForElla(stage: Stage, round: Int, onEnd: (String) -> Unit) { val t = Hue.works; val sounds = LocalSounds.current; val set = rememberGeo(); val names = rememberNames(); val path = remember { Path() }; val start = remember { listOf(12, 16, 18, 24, 32, 36).random(stage.rng) }; var shape by remember { mutableIntStateOf(-1) }; val plan = remember { mutableStateListOf<Lay>() }; var sel by remember { mutableIntStateOf(0) }; var gap by remember { mutableIntStateOf(-1) }; var tries by remember { mutableIntStateOf(0) }; var over by remember { mutableStateOf(false) }; var found by remember { mutableStateOf(false) }; var fit by remember { mutableDoubleStateOf(1.0) }; val drop = rememberEase(0.0, stage.still); val bus = rememberEase(0.0, stage.still); val scope = rememberCoroutineScope()
    val shapes = remember { Board.SHAPES.shuffled(stage.rng).take(3) }; val dies = listOf(shapes[shape.coerceAtLeast(0)]); val beams = Board.beams(start, dies, plan); val board = if (gap >= 0) Board(6, start, dies, 2, beams[gap], plan.toList()) else null; val three = remember { shapes.map { d -> val ps = sided(d[0].toDouble(), d[1].toDouble(), d[2].toDouble()); ps.map(stage.sits(ps, 0.3)) } }; val pose = three[shape.coerceAtLeast(0)]
    // Side by side there is more room upwards, so there each stands on end.
    val tall3 = remember { three.map { ps -> val long = (0..2).map { facing(ps, it) }.maxBy { (a, b) -> a far b }; val turn = 80 - (long.second - long.first).dir; ps.map { P.polar(it.len, it.dir + turn) } } }; val all = remember(gap) { board?.plans().orEmpty() }
    fun ella() { val b = board ?: return; tries = 1; scope.launch { val tried = b.ella(stage.rng); for ((i, p) in tried.withIndex()) { tries = i + 1; val bs = b.beams(p); fit = (bs[b.nearest(bs)] / b.gap).toDouble(); drop.set(if (i == tried.lastIndex) 0.0 else 1.0); sounds.note(240.0 + 8 * tries, 60, 0.1f); if (!stage.still) delay(110) }; found = b.crosses(tried.last()); over = true; drop.go(1.0, 800) { if (found) { sounds.good(); bus.go(1.0, 1500) } else sounds.thud() } } }
    val say = if (over) (if (found) "Ella found it on try '$tries'. " else "Ella tried '$tries' plans, and her bus still waits. ") + "${board!!.wins.size} of ${all.size} plans ${if (board.wins.size == 1) "crosses" else "cross"}" + (if (board.luck < 0.05) ": hard to guess, easy to 'work out'." else ".") else if (tries > 0) "Ella is trying plan '$tries'." else if (gap >= 0) "The gap is '${num(beams[gap])} m' wide. Will Ella find a way from $start m?" else if (plan.size == 2) "Which of your beams shall be the 'gap'?" else if (shape < 0) "Now 'you' set a gap for Ella, who starts with $start m. Pick a 'shape' of steel." else if (plan.isEmpty()) "Make beams from the $start m one: tap a 'side' to lay it down." else "One more triangle. Pick a beam, then a side."
    Place(t, say, if (gap < 0 && plan.size == 2) "Take one that is not easy to guess." else "", low = 340, pad = { if (over) Go(t, "Keep this", !bus.busy && !drop.busy) { onEnd("From $start m to ${num(board!!.gap)} m: " + road(board, plan) + ".") } else if (tries > 0) Go(t, "Let her try", false) {} else if (gap >= 0) Line { Go(t, "Let her try") { ella() }; Key("Take back", Icon.BACK, repeats = false) { gap = -1 } } else if (shape < 0) Line { shapes.forEachIndexed { i, s -> Card(s.joinToString("-")) { shape = i; sounds.pop() } } } else if (plan.isNotEmpty()) Key("Take back", Icon.BACK, repeats = false) { plan.removeAt(plan.lastIndex); sel = 0 } }) { area -> val dens = LocalDensity.current; val d = dens.density; val site = Rect(0f, 0f, area.width, area.height * 0.33f); val mid = Rect(0f, site.bottom + 6 * d, area.width, area.height - 66 * d); val pl = remember(area, shape) { fitIn(pose, mid, 40 * d) }; val trio = remember(area) { List(3) { i -> fitIn(tall3[i], Rect(mid.left + mid.width * i / 3, mid.top, mid.left + mid.width * (i + 1) / 3, mid.bottom), 27 * d) } }; val count = 1 + plan.size * 2; val sw = min((area.width - 14 * d) / 5, 74 * d); fun chip(i: Int) = Offset(area.width / 2 + (i - (count - 1) / 2f) * sw, area.height - 32 * d)
        fun lay(s: Int) { if (plan.size < 2) { plan += Lay(0, s, sel); sel = plan.size * 2 - 1; sounds.pop() } }
        Canvas(Modifier.fillMaxSize().testTag("scene").semantics { contentDescription = "A gorge, a press for steel triangles, and your beams"; shows(Seen("SET", { Offset.Zero }, board, listOf(plan.toList(), found))) }) { gorge(set, path, site, if (gap >= 0) "${num(beams[gap])} m" else "?", drop.v.toFloat(), if (tries > 0) fit else null, bus.v.toFloat()); if (shape < 0) shapes.forEachIndexed { i, dd -> val ps = tall3[i]; val p3 = trio[i]; p3.ink.clear(); path.again(3, true) { p3.at(ps[it]) }; drawPath(path, STEEL.copy(alpha = 0.3f)); val c = centroid(ps); for (s in 0..2) { val (a, b) = facing(ps, s); drawLine(STEEL, p3.at(a), p3.at(b), 6 * d, StrokeCap.Round); p3.ink.line(p3.at(a), p3.at(b), 6 * d) }; names(p3, names, (0..2).map { s -> facing(ps, s).let { (a, b) -> onSide("${dd[s]}", a, b, c, Color.White, 19f, "$i s$s") } }, t.mid) }
            if (shape >= 0) { pl.ink.clear(); path.again(3, true) { pl.at(pose[it]) }; drawPath(path, STEEL.copy(alpha = 0.3f)); val c = centroid(pose); for (s in 0..2) { val (a, b) = facing(pose, s); drawLine(STEEL, pl.at(a), pl.at(b), 8 * d, StrokeCap.Round); drawLine(STEEL_LIT, pl.at(a), pl.at(b), 2 * d, StrokeCap.Round); pl.ink.line(pl.at(a), pl.at(b), 8 * d) }; names(pl, names, (0..2).map { s -> facing(pose, s).let { (a, b) -> onSide("${dies[0][s]}", a, b, c, Color.White, 22f, "s$s") } }, t.mid) }
            val most = beams.maxOf { it.toDouble() }; for (i in 0 until count) beam(set, chip(i), sw, num(beams[i]), (beams[i].toDouble() / most).toFloat(), null, i == sel && plan.size < 2 && shape >= 0, i == gap) }
        if (shape < 0) for (i in 0..2) Spot("Steel of ${shapes[i].joinToString(", ")}", Offset(mid.left + mid.width * (i + 0.5f) / 3, mid.center.y), 96.dp) { shape = i; sounds.pop() }
        if (shape >= 0 && gap < 0) { if (plan.size < 2) for (s in 0..2) { val (a, b) = facing(pose, s); Spot("Side ${dies[0][s]} of the steel", pl.at((a + b) / 2.0), 56.dp) { lay(s) } }; for (i in 0 until count) if (plan.size < 2 || beams[i] != start.r) Spot("Beam ${i + 1}, ${num(beams[i])} metres", chip(i), 52.dp) { if (plan.size < 2) sel = i else { gap = i; sounds.pop() } } } } }
