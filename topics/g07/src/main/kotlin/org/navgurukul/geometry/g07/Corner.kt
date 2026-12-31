package org.navgurukul.geometry.g07

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.norm
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans

private enum class At { BET, MARK, PULL, MEND, HOLE, PAPERS, LAST }
/** The four places corner A can go, in the order they are tried: on B, on D, on C, or nowhere. */
internal val PLACES = listOf(1, 3, 2, 0)

/**
 * "Where can this corner land?": pull a corner of a paper parallelogram, and see what does not match. Whoever comes back says it first: at depth 2 of the leaning shape,
 * where every place misses; at depth 3 of a rectangle or a rhombus, where two match and two only halve it.
 */
@Composable internal fun CornerHome(stage: Stage) { val deep = stage.depth > 2
    var at by remember { mutableStateOf(if (stage.depth == 1) At.BET else At.MARK) }; var bet by remember { mutableStateOf<Boolean?>(null) }; val box = remember { stage.rng.nextBoolean() }; val start = remember { stage.pose().pose(if (!deep) Shapes.famous else if (box) Shapes.leaning(5.0, 90.0) else Shapes.leaning(8.0, 60.0), stage.rng) }
    var ps by remember { mutableStateOf(start) }; val tried = remember { mutableStateListOf<Int>() }; var shown by remember { mutableStateOf<Landing?>(null) }; val marks = remember { mutableStateListOf<Int>() }; val homes = remember { Homes(start) }
    val famous = remember { Cutout(start) }; val found = remember { mutableStateListOf<Triple<Cutout, Int, Int>>() }
    when (at) {
        At.BET -> BenchRoom("Could one straight 'fold' make the two halves match?", hands = quietHigh(), pad = { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { QuietButton("Yes, it could", { bet = true; at = At.PULL }); QuietButton("No fold will", { bet = false; at = At.PULL }) } }) { PullBench(start, tried, {}, {}, stage.depth, Modifier.fillMaxWidth().tall(330, 1.15f), live = false) }
        At.MARK -> { LaunchedEffect(Unit) { stage.asked() }; fun hand() { stage.answered(homes, homes.write(marks), guess = 0.07, look = Look.of(start), stage = 2); at = At.PULL }
            BenchRoom(if (deep) "In your head: where can 'A' land, so that all the rest fits?" else "Where could 'A' land, so that all the rest fits too?", "Mark every place, before you fold.", pad = { if (marks.isEmpty()) QuietButton("Nowhere", { hand() }) else MainButton(if (marks.size == 1) "Only there" else "These ${marks.size} places", { hand() }) }) {
                PullBench(start, tried, {}, {}, stage.depth, Modifier.fillMaxWidth().tall(318, 1.12f), live = false); Tries(PLACES.map { null }, stage.depth, null, marks = marks, asking = true) { i -> PLACES[i].let { if (!marks.remove(it)) marks += it } } } }
        At.PULL -> { val l = shown; fun fold(k: Int) { shown = Landing(start, k); if (k !in tried) tried += k }; val all = tried.size == 4; val good = homes.good; val right = marks.toSet() == good
            val say = when { l != null -> landed(l, stage.depth); all -> if (good.isEmpty()) "Four places, four misses: no fold can match." else if (right) "Just the two you marked: ${homes.say(good)}." else "Only two match: ${homes.say(good)}."; tried.isEmpty() -> if (stage.depth == 1) "Pull one 'corner' onto another." else "Now fold it, and see."; else -> "Where else could 'A' land?" }
            val under = when { all && l == null -> if (good.isEmpty()) "A corner must land on a corner." else "The other two only make equal halves."; l != null -> remember(l) { l.crease.let { (a, b) -> Over7(start, a, b, start[l.pull.second]).say } }; tried.isEmpty() -> if (stage.depth > 1) (if (marks.isEmpty()) "You marked none: try all four." else "Pull a corner, or tap a card.") else if (bet == true) "You think there is one: find it." else "Be sure: try them all."; else -> "Pull a corner, or tap a card." }
            BenchRoom(say, under, pad = { if (all && l == null) MainButton("So bend it", { shown = null; at = At.MEND }) else QuietButton(if (shown != null) "Open it again" else "Fold A onto a corner", { if (shown != null) shown = null else fold(PLACES.first { i -> i !in tried }) }) }) {
                PullBench(start, tried, { got -> shown = got; if (got != null && got.k !in tried) tried += got.k }, { }, stage.depth, Modifier.fillMaxWidth().tall(318, 1.12f), shown = shown)
                Tries(PLACES.map { k -> if (k in tried) Landing(start, k) else null }, stage.depth, shown?.k, marks = marks) { fold(PLACES[it]) } } }
        At.MEND -> { val ls = PLACES.map { Landing(ps, it) }; val good = ls.count { it.matches }; var most by remember { mutableIntStateOf(0) }; if (good > most) most = good; val want = if (deep) 4 else 2
            val square = ls[0].matches; val even = ls[2].matches
            val say = when { good == 4 -> "Now all four folds match."; square -> "'A' is square: two folds match."; even -> "AD = AB: two folds match."; most > 0 -> "Too far: the folds are gone again."; else -> "Pull 'D' until a 'fold' matches." }
            // One line each, whatever is said: the paper must not move away under the finger that pulls it.
            BenchRoom(say, when { good == 4 -> "Each one is a 'line of symmetry'."; square -> if (deep) "Pull 'D' until all four do." else "Side goes onto side: now get all four."; good > 0 -> if (deep) "Pull 'D' until all four do." else "Corner goes onto corner: now get all 4."; else -> "The four creases move with the paper." }, hands = bothHigh(), pad = { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { MendKeys(ps, { ps = it }) }; MainButton("Next: its hole", { at = At.HOLE }, enabled = most >= want) }) {
                MendBench(ps, start, { ps = it }, Modifier.fillMaxWidth().tall(312, 1.12f)); Tries(ls, stage.depth, null, live = true) {} } }
        At.HOLE -> Holes(famous, if (deep) "The first paper again: how often does it drop into its hole?" else "Turn the paper by its rim. When does it drop into its hole?", { u, d -> if (d == 0) "It never drops in with orange up. So up $u, down 0." else if (d != null) "Up $u, down $d. Each orange fit is a fold line too." else if (u != null) "In one full turn it drops in $u times: 'turn symmetry of order $u'." else null }, "Next paper") { u, d -> found += Triple(famous, u, d); at = At.PAPERS }
        At.PAPERS -> Papers(stage, found) { at = At.LAST }
        At.LAST -> { val p = remember { fresh(stage) }; Question(stage, p, "Keep this") { stage.done(keep(if (!deep) null else if (box) "rectangle" else "rhombus")) } }
    } }
/** What is worth keeping, with the papers that were really turned: the leaning shape and a square, or the [first] paper and a fan. */
internal fun keep(first: String?) = Keepsake("Fold on a 'line of symmetry' and nothing sticks out. Equal halves are not enough.", "order n ⇒ 0 or n fold lines", if (first == null) "A leaning parallelogram: up 2, down 0. A square: up 4, down 4." else "A $first: up 2, down 2. A fan with 3 blades: up 3, down 0.")
/** A shape that was not on the bench yet, with at least one tempting wrong line. */
internal fun fresh(stage: Stage): Problem7 { val kinds = if (stage.depth == 1) listOf(Shapes.house, Shapes.arrow, Shapes.dart) else listOf(Shapes.step, Shapes.dart, regular(5), Shapes.fan(4)) + if (stage.depth == 2) listOf(listOf(P(-5, -2.5), P(5, -2.5), P(5, 2.5), P(-5, 2.5))) else emptyList(); return CountFolds(Shapes.tidy(kinds.random(stage.rng))) }
internal typealias Problem7 = org.navgurukul.geometry.kit.Problem

internal fun letter(i: Int) = LandsOn.letter(i)
/** What is seen when a corner has landed: who sits where, and who misses. */
internal fun landed(l: Landing, depth: Int): String { val (i, d) = l.worst; val (a, b) = l.pull; val head = "'${letter(a)}' sits on '${letter(b)}'"; if (l.matches) return "$head, and all the rest fits too."
    val j = l.partner(i); return if (i == j) "$head, but ${letter(i)} slips away" + (if (depth > 1) " ${cm(d)}." else ".") else "$head, but ${letter(i)} misses ${letter(j)}" + (if (depth > 1) " by ${cm(d)}." else ".") }

/** Where A can go, each with what came of it. Places in [marks] were named by the learner before any fold; [asking]: they are being named now. */
@Composable private fun Tries(ls: List<Landing?>, depth: Int, shown: Int?, live: Boolean = false, marks: Collection<Int> = emptyList(), asking: Boolean = false, onTry: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) { val set = rememberGeo()
    ls.forEachIndexed { i, l -> val name = PLACES[i].let { if (it == 0) "A stays" else "A on ${letter(it)}" }; val ok = l?.matches == true; val mine = PLACES[i] in marks; val on = shown != null && l?.k == shown || asking && mine
        val miss = l?.worst?.second ?: 0.0; val say = if (asking) (if (mine) "marked" else "not marked") else if (l == null) "not tried" else if (ok) "a line of symmetry" else "misses by ${cm(miss)}"
        Press({ onTry(i) }, Modifier.weight(1f).height(58.dp).semantics { contentDescription = "$name: $say" }, color = if (ok) Color(0xFFF3E3EF) else Color.White, shape = RoundedCornerShape(14.dp), border = if (on || ok) Cut.line else Ella.edge, borderWidth = if (on || ok) 2.dp else 1.dp, enabled = !live) {
            Canvas(Modifier.matchParentSize()) { val c = center; geo(set, name, Offset(c.x, size.height * 0.31f), sans(15.sp, Ella.ink, androidx.compose.ui.text.font.FontWeight.SemiBold)); val y = size.height * 0.70f
                if (mine && !asking) drawCircle(Cut.line, 4 * density, Offset(size.width - 9 * density, 9 * density))
                if (asking) { drawCircle(if (mine) Cut.line else Color.White, 9 * density, Offset(c.x, y)); drawCircle(Cut.line, 9 * density, Offset(c.x, y), style = Stroke(1.8f * density)); if (mine) tickMark(Offset(c.x, y), 5.5f * density, Color.White) }
                else if (l == null) drawLine(Ella.muted, Offset(c.x - 12 * density, y), Offset(c.x + 12 * density, y), 2 * density, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3 * density, 5 * density)))
                else if (ok) tickMark(Offset(c.x, y), 9 * density, Cut.line) else if (depth == 1) crossMark(Offset(c.x, y), 9 * density, Cut.orangeDeep) else geo(set, "${cm(miss)} off", Offset(c.x, y), sans(13.sp, Cut.orangeDeep, androidx.compose.ui.text.font.FontWeight.SemiBold)) } } } }

/**
 * Paper whose corners can be pulled. The fold follows the finger: the crease lies halfway, square-on to the way the corner went. Near another corner
 * it catches. [shown] is a landing to show folded; [onLand] hears which one the finger made (null when a corner is picked up again).
 */
@Composable internal fun PullBench(ps: List<P>, creases: List<Int>, onLand: (Landing?) -> Unit, onFree: () -> Unit, depth: Int, modifier: Modifier = Modifier, shown: Landing? = null, live: Boolean = true) {
    val pens = rememberPens(); val set = rememberGeo(); val buzz = rememberBuzz(); val sound = LocalSounds.current; val still = LocalStill.current; val scope = rememberCoroutineScope(); val dp = LocalDensity.current.density
    var box by remember { mutableStateOf(IntSize.Zero) }; val n = ps.size; val mid = remember(ps) { centroid(ps) }
    var held by remember { mutableStateOf<Int?>(null) }; var to by remember { mutableStateOf(P.O) }; var caught by remember { mutableStateOf<Int?>(null) }; val open = remember { Animatable(0f) }; var picked by remember { mutableStateOf<Int?>(null) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    /** What is folded now: from which corner to which place. It stays drawn while the paper opens again. */
    var fold by remember { mutableStateOf<Pair<Int, P>?>(null) }; var last by remember { mutableStateOf<Landing?>(null) }; fun land(a: Int, b: Int) = Landing(ps, (a + b) % n, a to b)
    LaunchedEffect(shown) { if (held != null) return@LaunchedEffect
        if (shown != null) { val (a, b) = shown.pull; if (last === shown && open.value > 0.99f) return@LaunchedEffect; fold = a to ps[b]; last = shown; if (still) open.snapTo(1f) else { open.snapTo(0f); open.animateTo(1f, tween(620)) }; sound.pop() }
        else if (fold != null) { if (still) open.snapTo(0f) else open.animateTo(0f, tween(260)); fold = null; last = null } }
    val wide = remember(ps) { maxOf(6.7, ps.maxOf { it far mid } + 1.02) }; val marks = creases.toList(); val lines = remember(ps, marks) { marks.map { Landing(ps, it).crease } }
    fun plot(s: Size) = Plot.fit(Span(mid - P(wide, wide), mid + P(wide, wide)), s, 6 * dp)
    fun size() = Size(box.width.toFloat(), box.height.toFloat())
    fun tab(p: Plot, i: Int): Offset { val o = p.at(ps[i]); return o + (o - p.at(mid)).unit() * (17 * dp) }
    fun place(at: Offset) { val h = held ?: return; val p = plot(size()); val here = p.at(ps[h]) + (at - grab); val near = ps.indices.filter { it != h }.minBy { (p.at(ps[it]) - here).getDistance() }; val hit = (p.at(ps[near]) - here).getDistance() < 13 * dp
        val q = if (hit) near else null; if (q != null && q != caught) { buzz(); sound.thud() }; caught = q; to = if (q != null) ps[q] else p.back(here); fold = if (to far ps[h] < p.steps(5 * dp)) null else h to to }
    androidx.compose.foundation.layout.Box(modifier) {
        Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("paper").semantics { contentDescription = "A paper shape with corners ${ps.indices.joinToString(", ") { letter(it) }}" }.finger(
            onDown = { at -> if (!live) return@finger false; val p = plot(size()); val i = ps.indices.minBy { minOf((p.at(ps[it]) - at).getDistance(), (tab(p, it) - at).getDistance()) }; if (minOf((p.at(ps[i]) - at).getDistance(), (tab(p, i) - at).getDistance()) > 34 * dp) return@finger false
                scope.launch { open.snapTo(1f) }; held = i; grab = at; caught = null; to = ps[i]; if (shown != null) onLand(null); fold = null; last = null; true },
            onMove = { at, _ -> place(at) },
            onUp = { _, tapped -> val h = held; held = null; val c = caught; caught = null; if (h == null) return@finger
                if (tapped) { fold = null; val was = picked; if (was != null && was != h) { picked = null; onLand(land(was, h)) } else picked = if (was == h) null else h }
                else if (c != null) { picked = null; fold = h to ps[c]; val l = land(h, c); last = l; onLand(l) } else { picked = null; onFree(); scope.launch { if (still) open.snapTo(0f) else open.animateTo(0f, tween(300)); if (held == null) fold = null } } })) {
            bench(); val p = plot(size); val f = fold
            with(pens) { hole(p, ps); if (f == null) paper(p, ps, lift = if (live) 1.5f else 0f) else { val (a, b) = halfway(ps[f.first], f.second); folded(p, ps, a, b, f.second, open.value, if (held != null && caught == null) 0f else 1f) }
                if (f == null) for ((a, b) in lines) crease(p, ps, a, b, false) }
            for (i in ps.indices) badge(set, letter(i), tab(p, i), ink = if (picked == i || held == i) Color.White else Ella.ink, fill = if (picked == i || held == i) Cut.line else Color.White, r = 12.dp)
            if (f != null) { val (a, b) = halfway(ps[f.first], f.second); val from = p.at(ps[f.first]); val end = p.at(f.second)
                if (depth > 1 && held != null) { val m = (from + end) / 2f; val u = (end - from).unit(); val v = Offset(-u.y, u.x); drawLine(Cut.line, from, end, 1.6f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * density, 4 * density))); for (s in listOf((from + m) / 2f, (m + end) / 2f)) drawLine(Cut.line, s - v * (5 * density), s + v * (5 * density), 2.4f * density, StrokeCap.Round) }
                val folded = if (open.value > 0.99f) ps.indices.filter { i -> ((b - a) cross (ps[i] - a)) * ((b - a) cross (ps[f.first] - a)) > 1e-9 } else emptyList(); val mark = ps.indices.firstOrNull { ps[it].near(f.second, 1e-6) }
                for (i in folded) { val q = p.at(flip(ps[i], a, b)); val inward = (p.at(flip(mid, a, b)) - q).unit(); badge(set, letter(i), q + inward * (15 * density), fill = Color(0xFFFFE3C4), ink = Cut.orangeDeep, r = 10.dp) }
                if (mark != null && open.value > 0.99f) { val l = land(f.first, mark); if (l.matches) with(pens) { crease(p, ps, a, b, true) } else { val (i, d) = l.worst; val s = p.at(flip(ps[i], a, b)); val e = p.at(ps[l.partner(i)]); if (i !in folded && l.partner(i) !in folded && !flip(ps[i], a, b).near(ps[i], 1e-6)) { val m = 13 * density; clipRect(m, m, size.width - m, size.height - m) { with(pens) { outline(p, ps.map { flip(it, a, b) }, Ella.missText.copy(alpha = 0.55f), 1.6.dp, dash = true) } }; badge(set, letter(i), s + (s - p.at(flip(mid, a, b))).unit() * (15 * density), ink = Ella.missText, r = 10.dp) } // neither is on the flap: where a whole folded copy would lie
                    drawLine(Color.White, s, e, 6 * density, StrokeCap.Round); drawLine(Ella.missText, s, e, 3 * density, StrokeCap.Round); for (o in listOf(s, e)) drawCircle(Ella.missText, 4.5f * density, o); if (depth > 1) pill(set, cm(d), (s + e) / 2f, fill = Color.White, ink = Ella.missText) } } } }
        if (box != IntSize.Zero && live) { val p = plot(size()); for (i in ps.indices) QuietSpot("corner ${letter(i)}", tab(p, i)) { val was = picked; if (was != null && was != i) { picked = null; onLand(land(was, i)) } else picked = if (was == i) null else i } } } }

// ---- Mend it ----

private fun bent(ps: List<P>, long: Double, deg: Double): List<P> { val d = ps[0] + P.polar(long, (ps[1] - ps[0]).dir + deg); return listOf(ps[0], ps[1], ps[1] + d - ps[0], d) }
/** How far the paper can lean, in degrees at A. */
private val LEAN = 50..110
private fun lean(ps: List<P>) = norm((ps[3] - ps[0]).dir - (ps[1] - ps[0]).dir)
/** Pulled to [to], and caught by a square corner or by AD as long as AB. */
internal fun pulledTo(ps: List<P>, to: P): List<P> { val v = to - ps[0]; val ab = ps[1] - ps[0]; var deg = norm(v.dir - ab.dir); if (deg > 260) deg = 0.0; deg = deg.coerceIn(LEAN.first.toDouble(), LEAN.last.toDouble()); if (kotlin.math.abs(deg - 90) < 3.5) deg = 90.0; var l = v.len.coerceIn(3.0, 8.6); if (kotlin.math.abs(l - ab.len) < 0.4) l = ab.len; return bent(ps, l, deg) }
@Composable private fun MendKeys(ps: List<P>, onChange: (List<P>) -> Unit) { val l = ps[0] far ps[3]; val deg = lean(ps); fun go(dl: Double, dd: Double) = onChange(bent(ps, (Math.round(l + dl).toDouble()).coerceIn(3.0, 8.0), (Math.round((deg + dd) / 10) * 10.0).coerceIn(LEAN.first.toDouble(), LEAN.last.toDouble())))
    RoundKey("turn AD left", onTap = { go(0.0, 10.0) }) { turnArrow(Cut.glow, false) }
    RoundKey("make AD longer", onTap = { go(1.0, 0.0) }) { along(true) }; RoundKey("make AD shorter", onTap = { go(-1.0, 0.0) }) { along(false) }
    RoundKey("turn AD right", onTap = { go(0.0, -10.0) }) { turnArrow(Cut.glow, true) } }
/** Two heads apart (longer) or together (shorter). */
private fun DrawScope.along(longer: Boolean) { val w = 3 * density; val h = 5.5f * density; val m = center; val far = size.width * 0.44f; val near = size.width * 0.1f
    for (s in listOf(-1f, 1f)) { val tip = m + Offset(s * (if (longer) far else near), 0f); val tail = m + Offset(s * (if (longer) near else far), 0f); drawLine(Cut.glow, tail, tip, w, StrokeCap.Round); val back = if (longer) -s else s; drawLine(Cut.glow, tip, tip + Offset(back * h, -h), w, StrokeCap.Round); drawLine(Cut.glow, tip, tip + Offset(back * h, h), w, StrokeCap.Round) } }

@Composable private fun MendBench(ps: List<P>, start: List<P>, onChange: (List<P>) -> Unit, modifier: Modifier = Modifier) { val pens = rememberPens(); val set = rememberGeo(); val dp = LocalDensity.current.density; val buzz = rememberBuzz(); val sound = LocalSounds.current; var box by remember { mutableStateOf(IntSize.Zero) }; var held by remember { mutableStateOf(false) }; var grab by remember { mutableStateOf(Offset.Zero) }
    // One view with room for every shape it can be pulled into.
    val all = remember(start) { listOf(3.0, 8.6).flatMap { l -> (LEAN.first..LEAN.last step 5).flatMap { bent(start, l, it.toDouble()) } } }
    fun plot(s: Size) = Plot.fit(all, s, 36 * dp)
     val ls = PLACES.map { Landing(ps, it) }; val count = ls.count { it.matches }; var was by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) { if (count > was) { buzz(); sound.good() }; was = count }
    androidx.compose.foundation.layout.Box(modifier) { if (box != IntSize.Zero) { val p = plot(Size(box.width.toFloat(), box.height.toFloat())); for (i in ps.indices) androidx.compose.foundation.layout.Spacer(Modifier.offset { p.at(ps[i]).let { androidx.compose.ui.unit.IntOffset(it.x.toInt(), it.y.toInt()) } }.testTag("mend ${letter(i)}")) }
    Canvas(Modifier.matchParentSize().onSizeChanged { box = it }.testTag("mend").semantics { contentDescription = "Corner D can be pulled. $count folds match." }.finger(
        onDown = { at -> val o = plot(Size(box.width.toFloat(), box.height.toFloat())).at(ps[3]); held = (o - at).getDistance() < 40 * dp; grab = at - o; held }, onMove = { at, _ -> onChange(pulledTo(ps, plot(Size(box.width.toFloat(), box.height.toFloat())).back(at - grab))) }, onUp = { _, _ -> held = false })) {
        bench(); val p = plot(size); val mid = p.at(centroid(ps)); with(pens) { paper(p, ps, lift = 1.5f); for (l in ls) { val (a, b) = l.crease; crease(p, ps, a, b, l.matches) } }
        for (i in ps.indices) if (i != 3) { val o = p.at(ps[i]); badge(set, letter(i), o + (o - mid).unit() * (17 * density), r = 12.dp) }
        val o = p.at(ps[3]); drawCircle(Cut.orange.copy(alpha = 0.25f), (if (held) 27 else 20) * density, o); badge(set, "D", o, fill = Cut.orangeDeep, ink = Color.White, r = 14.dp)
        if (ls[0].matches) { val u = (p.at(ps[1]) - p.at(ps[0])).unit() * (13 * density); val v = (p.at(ps[3]) - p.at(ps[0])).unit() * (13 * density); val a = p.at(ps[0]); drawLine(Color.White, a + u, a + u + v, 2.4f * density); drawLine(Color.White, a + v, a + u + v, 2.4f * density) }
        if (ls[2].matches) for (i in ps.indices) { val a = p.at(ps[i]); val b = p.at(ps[(i + 1) % 4]); val q = (a + b) / 2f; val u = (b - a).unit(); val v = Offset(-u.y, u.x) * (6 * density); drawLine(Color.White, q - v, q + v, 5 * density, StrokeCap.Round); drawLine(Cut.line, q - v, q + v, 2.6f * density, StrokeCap.Round) } } } }

// ---- Into the hole ----

/** One paper and its hole: once round with blue up, then over, then once round with orange up. [say] gives the words for what is known so far. */
@Composable internal fun Holes(cut: Cutout, first: String, say: (Int?, Int?) -> String?, button: String, under: String = "", after: (Int, Int) -> Unit) { val t = remember(cut) { Turning(cut) }; val h = rememberHand(t); val u = t.ups.size.takeIf { t.upKnown }; val d = t.downs.size.takeIf { t.downKnown }
    val known = u != null && d != null
    BenchRoom(say(u, d.takeIf { known }) ?: first, if (known) under else if (t.over) "Now all the way round, orange side up." else if (u != null) "Would it also drop in with its back up?" else "", hands = bothHigh(), pad = { if (!known) TurnKeys(h); if (known) MainButton(button, { after(u!!, d!!) }) else if (u != null && !t.over) MainButton("Flip it over", { h.over() }) }) {
        HoleBench(h, Modifier.fillMaxWidth().tall(316, 1.1f)); Card7(u, d, Modifier.fillMaxWidth().height(48.dp)) } }

/** The same two questions for other papers, until the pattern in the numbers shows. */
@Composable private fun Papers(stage: Stage, found: MutableList<Triple<Cutout, Int, Int>>, after: () -> Unit) {
    val todo = remember { (when (stage.depth) { 1 -> listOf(listOf(P(-3, -3), P(3, -3), P(0, 4.5)), regular(4)); 2 -> listOf(listOf(P(-3, -3), P(3, -3), P(0, 4.5)), Shapes.fan(3), regular(4)); else -> listOf(Shapes.fan(3), Shapes.star(5)) }).map { Shapes.tidy(it).posed(stage.pose(), stage.rng) } }
    var i by remember { mutableIntStateOf(0) }; val star = stage.depth > 2 && i == todo.size - 1
    if (i >= todo.size) { BenchRoom("Down is always 0, or the same as up.", "One orange fit gives all the others.", pad = { MainButton("One fresh shape", after) }) { Ledger(found, Modifier.fillMaxWidth().tall(250)) }; return }
    val c = todo[i]
    if (star) OrangeLeft(stage, c) { u, d -> found += Triple(c, u, d); i++ }
    else androidx.compose.runtime.key(i) { Holes(c, "Another paper. Turn it all the way round.", { u, d -> if (d != null) (if (d == 0) "Up $u, down 0. It turns, but no fold will match." else if (d == 1) "Up 1, down 1. The full turn counts, so we write 1." else "Up $u, down $d. Every flip is a fold line too.") else if (u != null) (if (u == 1) "Only the full turn brings it home: 'order 1'." else "It drops in $u times: 'order $u'.") else null }, "Next") { u, d -> found += Triple(c, u, d); i++ } } }

/** A star: up 5, and one orange fit is found. How many orange fits in all? */
@Composable private fun OrangeLeft(stage: Stage, c: Cutout, after: (Int, Int) -> Unit) { val t = remember { Turning(c) }; val h = rememberHand(t); var said by remember { mutableIntStateOf(0) }; var done by remember { mutableStateOf(false) }; val p = remember { OneDown(5) }
    val met = t.over && t.downs.isNotEmpty()
    BenchRoom(when { done -> if (said == 5) "Five: each turn that worked before works again." else if (t.downKnown) "Five in all: each turn that worked before works again." else if (said < 5) "Would it fit more often than that? Turn it and see." else "Does it fit so often? Turn it and see."; met -> "It fits face down once. How many 'orange' fits in one full turn?"; t.over -> "Orange up. Find one place where it drops in."; t.upKnown -> "Up 5. Now flip it over."; else -> "The last paper. Turn it all the way round." }, if (done && t.downKnown) "Up 5, down 5." else "", hands = stripHigh(),
        pad = { if (done) { if (!t.downKnown) QuietButton("Turn it all the way", { h.by(360.0, 3200) }); MainButton("Next", { after(5, 5) }, enabled = t.downKnown) } else if (met) { Strip(said, { said = it }); MainButton("So many", { done = true; stage.answered(p, "$said", guess = 0.11, look = org.navgurukul.geometry.core.learn.Look.of(c.ps), stage = 3); if (said == 5) h.by(360.0, 3200) }, enabled = said > 0) } else { if (t.over) TurnKeys(h, "On to a fit") { h.by(t.toFit(), 1100) } else TurnKeys(h); if (t.upKnown && !t.over) MainButton("Flip it over", { h.over() }) } }) {
        LaunchedEffect(met) { if (met) stage.asked() }
        HoleBench(h, Modifier.fillMaxWidth().tall(316, 1.1f), active = !met || done); Card7(if (t.upKnown) 5 else null, if (t.downKnown) t.downs.size else null, Modifier.fillMaxWidth().height(48.dp)) } }
/** m ways up and one way down is found: how many ways down are there? */
class OneDown(m: Int) : org.navgurukul.geometry.kit.Problem { override val family = WHAT_FOLLOWS; override val difficulty = 0.58; override val answer = "$m"; override val bugAnswers = emptyMap<String, String>() }

/** Every paper so far with its two numbers. */
@Composable internal fun Ledger(rows: List<Triple<Cutout, Int, Int>>, modifier: Modifier = Modifier) { val pens = rememberPens(); val set = rememberGeo()
    Canvas(modifier.semantics { contentDescription = rows.joinToString(". ") { "Up ${it.second}, down ${it.third}" } }) { val h = (size.height - 12 * density) / rows.size; mat()
        // One paper to a row, so that its two numbers stand side by side and can be compared down the page.
        rows.forEachIndexed { i, (c, u, d) -> val r = androidx.compose.ui.geometry.Rect(10 * density, 6 * density + h * i + 4 * density, size.width - 10 * density, 6 * density + h * (i + 1) - 4 * density); drawRoundRect(Cut.sheet, r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(8 * density))
            val side = r.height - 10 * density; val p = Plot(androidx.compose.ui.geometry.Rect(Offset(r.left + 12 * density, r.top + 5 * density), Size(side, side)), Span(c.middle - P(c.reach, c.reach), c.middle + P(c.reach, c.reach))); with(pens) { paper(p, c.ps) }
            val from = r.left + 24 * density + maxOf(side, 66 * density); val w = (r.right - 10 * density - from - 8 * density) / 2; val tall = minOf(r.height - 14 * density, 46 * density)
            for ((k, v) in listOf(u, d).withIndex()) { val x = from + k * (w + 8 * density); drawRoundRect(if (k == 0) Cut.blue else Cut.orange, Offset(x, r.center.y - tall / 2), Size(w, tall), androidx.compose.ui.geometry.CornerRadius(10 * density)); geo(set, (if (k == 0) "up " else "down ") + v, Offset(x + w / 2, r.center.y + 1.5f * density), org.navgurukul.geometry.kit.display((21f / fontScale.coerceAtLeast(1f)).sp, if (k == 0) Color.White else Ella.ink)) } } } }
