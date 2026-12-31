package org.navgurukul.geometry.g13

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.corners
import org.navgurukul.geometry.core.geo.holds
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.latest
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

// Masons at Dawn. At night the crate is shut and only the numbers of sides are known. The learner shares the tiles among the posts; at dawn the masons lay them, and the floor shows what was right.

private val PLUM = Color(0xFF3E4384); private val CHIP = Color(0xFFFFF1CC); private val CHIP_EDGE = Color(0xFF9A6A00); private val PALE = Color(0xFFC9CCEF)

@Composable
internal fun MasonsAtDawn(stage: Stage) { var floor by remember { mutableIntStateOf(nightFor(stage.level())) }; var round by remember { mutableIntStateOf(0) }; var kept by remember { mutableStateOf("For example: 60° + 60° + 120° + 120° = 360°") }
    val stop = { stage.done(Keep.post(kept)) }; val label = { floor = 6; round++; Unit }
    fun won(first: Boolean, sum: String?) { sum?.let { kept = it }; floor = if (floor >= 6) 5 else if (first) maxOf(floor + 1, nightFor(stage.level())).coerceAtMost(5) else maxOf(1, minOf(floor, nightFor(stage.level()))); round++ }
    androidx.compose.runtime.key(round) { when (floor) { 1 -> OnePost(stage, ::won, stop); 2, 3 -> CrateNight(stage, floor, ::won, stop, label); 4 -> StonesNight(stage, ::won, stop); 5 -> HeapsNight(stage, ::won, stop, label); else -> WriteALabel(stage, { won(false, null) }, stop) } } }

/** What a number on a tile means. */
private fun sized(n: Int) = "Tile $n has $n equal sides and corners."
/** Four numbers for every star: across, down, when it twinkles and how big it is. */
private val STARS = Random(12).let { r -> FloatArray(46 * 4) { r.nextFloat() } }
/** Night sky, and at [k] = 1 the morning. */
private fun DrawScope.sky(k: Float, t: Float) { val u = density
    fun c(a: Color, b: Color) = androidx.compose.ui.graphics.lerp(a, b, k)
    drawRect(Brush.verticalGradient(listOf(c(Ground.NIGHT.top, Ground.DAWN.top), c(Color(0xFF232A5C), Color(0xFFFFD1B0)), c(Ground.NIGHT.low, Ground.DAWN.low))))
    if (k < 1) for (i in 0 until 46) { val p = Offset(STARS[4 * i] * size.width, size.height * (0.17f + 0.63f * STARS[4 * i + 1])); drawCircle(Color.White, (0.7f + STARS[4 * i + 3]) * u, p, (1 - k) * (0.35f + 0.3f * sin(t * 1.4f + STARS[4 * i + 2] * 6))) }
    if (k > 0) drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3C4).copy(alpha = 0.85f * k), Color(0x00FFE3A0)), Offset(size.width * 0.5f, size.height * (1.05f - 0.2f * k)), size.width * 0.75f), size.width * 0.75f, Offset(size.width * 0.5f, size.height * (1.05f - 0.2f * k))) }
@Composable private fun Floor(stage: Stage, say: String, k: Float, under: String = "", lines: Int = 2, pad: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit, scene: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) { val awake = rememberAwake(); val time = rememberFrames(!stage.still, awake); val now = latest(k); Box(Modifier.wakes(awake)) { Deck(say, if (k > 0.5f) Ground.DAWN else Ground.NIGHT, under, lines, { sky(now.f, time.value) }, pad, scene) } }

/** A tile that is only a number: how many sides it has. */
private fun DrawScope.chip(set: GeoSetter, n: Int, c: Offset, u: Float, r: Float = 21f, lit: Boolean = false, alpha: Float = 1f, more: Int = 0) { if (alpha <= 0.02f) return; if (more > 1) drawRoundRect(Color(0xFFD9BE7A).copy(alpha = alpha), c - Offset(r * u - 4 * u, r * u - 4 * u), Size(2 * r * u, 2 * r * u), CornerRadius(12 * u)); if (lit) drawRoundRect(Color(0xFFFFD36B).copy(alpha = 0.55f * alpha), c - Offset((r + 6) * u, (r + 6) * u), Size((2 * r + 12) * u, (2 * r + 12) * u), CornerRadius(16 * u))
    drawRoundRect(Color(0x55000000).copy(alpha = 0.3f * alpha), c - Offset(r * u, (r - 3) * u), Size(2 * r * u, 2 * r * u), CornerRadius(12 * u)); drawRoundRect(CHIP.copy(alpha = alpha), c - Offset(r * u, r * u), Size(2 * r * u, 2 * r * u), CornerRadius(12 * u)); drawRoundRect(CHIP_EDGE.copy(alpha = alpha), c - Offset(r * u, r * u), Size(2 * r * u, 2 * r * u), CornerRadius(12 * u), style = Stroke((if (lit) 2.6f else 1.4f) * u)); write(set, "$n", c, Color(0xFF3A2413), if (r > 18) 20f else 17f, alpha) }
/** A post in the morning: its tiles laid one after the other, clipped to the round place; [k] runs from 0 to 1. */
private fun DrawScope.morning(ns: List<Int>, c: Offset, r: Float, from: Double, u: Float, set: GeoSetter, k: Float) { val left = bare(ns); val v = View(c, P.O, r * 0.66f); val all = ns.sorted(); val tiles = ring(all, 1.0, from); val n = all.size; val full = abs(left) < 1e-9
    clipPath(Path().apply { addOval(square(c, r)) }) { var a = 0.0; for (i in tiles.indices) { val g = part(k, 0.6f * i / max(1, n), 0.6f * i / max(1, n) + 0.22f); val over = a + cornerOf(all[i]) > 360.001; if (g > 0) glazed(tiles[i].map(v::at), all[i], u, 14 * (1 - g) + if (over) 5f else 0f, g * if (over) 0.85f else 1f); a += cornerOf(all[i]); if (over) break }
        val g = part(k, 0.75f, 0.95f); if (left > 0.01 && g > 0) empty(c, from + 360 - left, left, r * 0.95f, u, alpha = g) else if (left < -0.01 && g > 0) empty(c, from, min(-left, 359.0), r * 0.6f, u, alpha = g) }
    var a = from; for (x in all) { val w = cornerOf(x); if (a - from + w <= 360.001) stamp(set, "${if (360 % x == 0) "" else "≈"}${Math.round(w)}°", c + ray(a + w / 2) * (r * 0.66f * min(middle(x), 0.85f)), u, size = if (r < 75 * u) 13f else 15f, alpha = part(k, 0.5f, 0.8f)); a += w }
    post(c, u); if (!full && n > 0) stamp(set, if (left > 0) "${nice(left)}° bare" else "${nice(-left)}° too wide", c + Offset(0f, r + 2 * u), u, Hue.coral, size = 16f, alpha = part(k, 0.8f, 1f), ring = Hue.coral) }

@Composable private fun Ending(first: Boolean, next: (Boolean) -> Unit, stop: () -> Unit, label: (() -> Unit)? = null) { Go("Next floor") { next(first) }; Bar { if (label != null) Tab("Write one for Ella") { label() }; Tab("Stop here") { stop() } } }

// ---------------------------------------------------------------------------------------------------- one post

@Composable
private fun OnePost(stage: Stage, won: (Boolean, String?) -> Unit, stop: () -> Unit) { val q = remember { var x: Post; do { val set = (if (stage.level() < 0.2) SETS.filter { s -> s.all { it in listOf(3, 4, 6, 12) } } else SETS).random(stage.rng); val i = stage.rng.nextInt(set.size); x = Post((set.take(i) + set.drop(i + 1)).shuffled(stage.rng), set[i], true, 0.0) } while (x.laid.size > 4); x }; var typed by remember { mutableStateOf("") }; var said by remember { mutableStateOf<Int?>(null) }; var tries by remember { mutableIntStateOf(0) }; var hint by remember { mutableIntStateOf(0) }; val sounds = LocalSounds.current; val turn = remember { stage.rng.nextDouble() * 360 }; LaunchedEffect(Unit) { stage.asked() }
    val k by rememberRun(said, stage.still, 2000, said != null); val right = said == q.out; val set = if (said == null) q.laid else q.laid + said!!
    fun lay(n: Int) { typed = ""; said = n; tries++; val ok = n == q.out; if (tries == 1) stage.answered(q, "$n", ok, hints = hint, look = Look.PLAIN, stage = 3, turned = 0.0); if (ok) sounds.good() else sounds.thud() }
    val say = if (said == null) "Which tile fills the last 'place'?" else if (k < 0.9f) "Dawn. The masons lay your floor." else if (right) "The post is 'full'. All its corners make 360°." else if (said!! < 3) "No tile has $said sides." else if (bare(set) > 0) "There is still a 'gap' at the post." else "Your tile will not go 'in'."
    Floor(stage, say, if (said == null) 0f else ease(k * 2.5f), if (said != null) "" else if (hint > 0) q.hints[(hint - 1).coerceAtMost(2)] else sized(q.laid[0]), pad = { if (said == null) Typing(typed, "sides", { typed = it }, max = 2, extra = { if (hint < 3) Tab(if (hint == 0) "Nudge" else "More", says = "Give me a nudge") { hint++ } }) { lay(it) } else if (k > 0.9f) { if (right) { Sum(q.cs.plus(q.gap).sorted().joinToString(" + ") { "$it°" } + " = 360°"); Ending(tries == 1, { won(it, q.cs.plus(q.gap).sorted().joinToString(" + ") { c -> "$c°" } + " = 360°") }, stop) } else { Go("Choose another tile") { said = null }; Tab("Stop here") { stop() } } } }) {
        val s = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("night").semantics { contentDescription = "A post with tiles of ${q.laid.joinToString(", ")} sides" + if (said == null) " and one empty place" else " and $said sides" }) { val u = density; val c = Offset(size.width / 2, size.height / 2 - 6 * u); val r = min(min(size.width, size.height) / 2 - 26 * u, 150 * u); medallion(c, r, u, said == null)
            if (said == null) { val n = q.laid.size + 1; for (i in 0 until n) { val e = c + ray(turn + i * 360.0 / n) * (r * 0.62f); drawLine(PALE.copy(alpha = 0.4f), c, e, 1.6f * u); if (i < n - 1) chip(s, q.laid[i], e, u, 24f) else { drawRoundRect(Color(0x33FFFFFF), e - Offset(24 * u, 24 * u), Size(48 * u, 48 * u), CornerRadius(13 * u)); drawRoundRect(Color(0xFFFFD36B), e - Offset(24 * u, 24 * u), Size(48 * u, 48 * u), CornerRadius(13 * u), style = Stroke(2.4f * u, pathEffect = dashes(u))); write(s, if (typed.isEmpty()) "?" else typed, e, Color(0xFFFFD36B), 24f) } }; post(c, u) }
            else if (said!! >= 3) morning(set, c, r, turn, u, s, k) else post(c, u) } } }

// ---------------------------------------------------------------------------------------------------- two or three posts

@Composable
private fun CrateNight(stage: Stage, posts: Int, won: (Boolean, String?) -> Unit, stop: () -> Unit, label: () -> Unit) { val crate = remember { Crate.make(stage.rng, posts) }; val tiles = remember { crate.tiles.sorted() }; val at = remember { mutableStateListOf<Int>().apply { addAll(List(tiles.size) { -1 }) } }; var sel by remember { mutableIntStateOf(-1) }; var laid by remember { mutableIntStateOf(0) }; var day by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }; var drag by remember { mutableStateOf<Offset?>(null) }; var from by remember { mutableIntStateOf(-1) }
    val sounds = LocalSounds.current; val buzz = rememberBuzz(); val turns = remember { List(posts) { stage.rng.nextDouble() * 360 } }; val k by rememberRun(laid, stage.still, 2600, day); LaunchedEffect(Unit) { stage.asked() }
    fun on(p: Int) = tiles.indices.filter { at[it] == p }.map { tiles[it] }
    val sets = (0 until posts).map { on(it) }; val right = day && crate.right(sets); val shelf = tiles.indices.filter { at[it] == -1 }
    fun put(i: Int, p: Int) { if (i < 0 || day) return; if (p >= 0 && at[i] != p && on(p).size >= 6) { note = "A post has room for 'six' tiles at most."; sounds.thud(); return }; note = ""; val n = tiles[i]; val was = at[i]; at[i] = p; buzz(); sounds.note(if (p < 0) 240.0 else 330.0 + 70 * p, 130, 0.22f); sel = if (was == -1 && p >= 0) tiles.indices.firstOrNull { at[it] == -1 && tiles[it] == n } ?: -1 else -1 }
    fun pick(i: Int) { if (day) return; note = ""; sel = if (sel >= 0 && tiles[sel] == tiles[i] && at[sel] == at[i]) -1 else i; sounds.pop() }
    fun lay() { day = true; laid++; sel = -1; val ok = crate.right((0 until posts).map { on(it) }); if (laid == 1) stage.answered(crate, canon((0 until posts).map { on(it) }), ok, stage = 3, look = Look.PLAIN, turned = 0.0) }
    LaunchedEffect(k >= 1f && day) { if (k >= 1f && day) { if (right) sounds.good() else sounds.thud() } }
    val big = crate.best.maxBy { it.max() }.sorted(); val help = "The ${big.last()} has a corner of ${wholeCorner(big.last())}°. Which '${inWords(big.size - 1)}' tiles make the other ${360 - wholeCorner(big.last())!!}°?"
    val say = when { day && k < 0.95f -> "Dawn. The masons lay your floor."; right -> "Every post is 'full', and nothing is left over."; day -> "The masons are stuck. Go back, and 'move' a tile."; note.isNotEmpty() -> note; sel >= 0 && at.all { it == -1 } -> "Now tap the 'post' where it should go."; shelf.isEmpty() -> "The crate is empty. Will every post be 'full'?"; laid > 0 -> "Every post needs exactly '360°'."; else -> "Share 'all' the tiles, so that every post is full." }
    Floor(stage, say, if (!day) 0f else ease(k * 3f), if (day) "" else if (laid >= 2) help else if (laid == 0 && note.isEmpty() && shelf.isNotEmpty()) sized(tiles.max()) else "", pad = { if (day && k >= 0.95f) { if (right) Ending(laid == 1, { won(it, sets.maxBy { s -> s.max() }.sorted().joinToString(" + ") { n -> "${wholeCorner(n)}°" } + " = 360°") }, stop, if (posts >= 3) label else null) else { Go("Back to the crate") { day = false }; Tab("Stop here") { stop() } } } else if (!day) Go("Lay the floor", shelf.isEmpty()) { lay() } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val kinds = tiles.distinct(); val row = min(6, kinds.size); val rows = (kinds.size + 5) / 6; val low = if (day) 14 * d else rows * 56 * d + 14 * d; val set = rememberGeo()
            val high = h - low; val r = (if (posts == 2) min(high / 4 - 8 * d, w / 2 - 20 * d).coerceAtLeast(min(w / 4 - 8 * d, high / 2 - 14 * d)) else min(w / 4 - 14 * d, high / 4 - 9 * d)).coerceAtMost(112 * d); val stacked = posts == 2 && high / 4 - 8 * d >= w / 4 - 8 * d
            val c = if (posts == 2) (if (stacked) listOf(Offset(w / 2, high * 0.25f), Offset(w / 2, high * 0.75f)) else listOf(Offset(w * 0.26f, high / 2), Offset(w * 0.74f, high / 2))) else listOf(Offset(w * 0.27f, high * 0.25f), Offset(w * 0.73f, high * 0.25f), Offset(w * 0.5f, high * 0.75f))
            fun shelfAt(j: Int): Offset { val y = j / 6; val inRow = if (y < rows - 1) 6 else kinds.size - 6 * (rows - 1); val gap = min(57 * d, (w - 12 * d) / 6); return Offset(w / 2 + (j % 6 - (inRow - 1) / 2f) * gap, high + 32 * d + y * 56 * d) }
            fun seatAt(i: Int): Offset { val p = at[i]; if (p < 0) return shelfAt(kinds.indexOf(tiles[i])); val all = tiles.indices.filter { at[it] == p }; val n = all.size; return if (n == 1) c[p] + Offset(0f, -r * 0.5f) else c[p] + ray(90.0 - all.indexOf(i) * 360.0 / n) * (r * 0.62f) }
            fun hit(o: Offset): Int? = (tiles.indices.filter { at[it] >= 0 } + kinds.mapNotNull { n -> shelf.firstOrNull { tiles[it] == n } }).minByOrNull { (seatAt(it) - o).getDistance() }?.takeIf { near(seatAt(it), o, 27 * d) }
            Canvas(Modifier.fillMaxSize().testTag("crate").semantics { contentDescription = "Post by post: " + sets.joinToString("; ") { if (it.isEmpty()) "empty" else it.joinToString(", ") } }
                .finger(onDown = { o -> if (day) false else { from = hit(o) ?: -1; true } }, onMove = { o, _ -> if (from >= 0) drag = o }, onUp = { o, tapped -> if (tapped) { val p = c.indices.firstOrNull { near(c[it], o, r) }; if (sel >= 0 && p != null && at[sel] != p) put(sel, p) else if (from >= 0) pick(from) else if (sel >= 0 && at[sel] >= 0 && o.y > high) put(sel, -1) else sel = -1 }
                    else if (from >= 0) { val p = c.indices.firstOrNull { near(c[it], o, r * 1.15f) }; if (p != null) put(from, p) else if (at[from] >= 0) put(from, -1) }; from = -1; drag = null })) { val u = density
                if (!day) { drawRoundRect(Color(0xFF6B4726), Offset(6 * u, high + 2 * u), Size(size.width - 12 * u, low - 6 * u), CornerRadius(12 * u)); drawRoundRect(Color(0xFF8F6236), Offset(6 * u, high + 2 * u), Size(size.width - 12 * u, low - 6 * u), CornerRadius(12 * u), style = Stroke(3 * u)); for (y in 1..rows) drawLine(Color(0xFF523418), Offset(10 * u, high + y * 56 * u + 4 * u), Offset(size.width - 10 * u, high + y * 56 * u + 4 * u), 1.4f * u) }
                for (p in c.indices) { medallion(c[p], r, u, !day); if (day) morning(sets[p], c[p], r, turns[p], u, set, k) else { if (sel >= 0) drawCircle(Color(0xFFFFD36B).copy(alpha = 0.8f), r + 3 * u, c[p], style = Stroke(2.4f * u, pathEffect = dashes(u))); post(c[p], u); if (sets[p].isEmpty()) write(set, "post ${p + 1}", c[p] + Offset(0f, 24 * u), PALE, 15f) } }
                if (!day) { for ((j, n) in kinds.withIndex()) { val left = shelf.count { tiles[it] == n } - if (from >= 0 && drag != null && at[from] == -1 && tiles[from] == n) 1 else 0; val e = shelfAt(j); if (left > 0) { chip(set, n, e, u, 21f, sel >= 0 && at[sel] == -1 && tiles[sel] == n, more = left); if (left > 1) { drawCircle(Color(0xFFD8432B), 10 * u, e + Offset(19 * u, -17 * u)); write(set, "×$left", e + Offset(19 * u, -17 * u), Color.White, 12f) } } else drawRoundRect(Color(0x22FFFFFF), e - Offset(21 * u, 21 * u), Size(42 * u, 42 * u), CornerRadius(12 * u), style = Stroke(1.4f * u, pathEffect = dashes(u, 4f, 4f))) }
                    for (i in tiles.indices) if (at[i] >= 0 && !(i == from && drag != null)) chip(set, tiles[i], seatAt(i), u, if (sets[at[i]].size > 4 || r < 84 * u) 17f else 20f, i == sel); drag?.let { if (from >= 0) chip(set, tiles[from], it - Offset(0f, 26 * u), u, 24f, true) } } }
            if (!day) { for (n in kinds) shelf.firstOrNull { tiles[it] == n }?.let { i -> QuietSpot("Pick a tile with $n sides, ${shelf.count { tiles[it] == n }} left" + if (sel >= 0 && at[sel] == -1 && tiles[sel] == n) ", picked" else "", shelfAt(kinds.indexOf(n))) { pick(i) } }; for (p in c.indices) QuietSpot("Post ${p + 1}", c[p]) { if (sel >= 0) put(sel, p) }; for (i in tiles.indices) if (at[i] >= 0) QuietSpot("Lift the ${tiles[i]} from post ${at[i] + 1}" + if (i == sel) ", picked" else "", seatAt(i), 40.dp) { pick(i) }; if (sel >= 0 && at[sel] >= 0) QuietSpot("Back into the crate", Offset(w / 2, high + low / 2)) { put(sel, -1) } } } } }

// ---------------------------------------------------------------------------------------------------- crooked stones

/** Where a stone lies when its corner [i] is turned to a post at [o]: the middle of that corner looks in direction [dir], its tip [off] away. */
internal fun turnedTo(ps: List<P>, i: Int, dir: Double, off: Double): List<P> { val n = ps.size; val by = dir - ((ps[(i + 1) % n] - ps[i]).dir + corners(ps)[i] / 2); val tip = P.polar(off, dir); return ps.map { tip + spin(it - ps[i], P.O, by) } }

@Composable
private fun StonesNight(stage: Stage, won: (Boolean, String?) -> Unit, stop: () -> Unit) { val s = remember { Stones.make(stage.rng) }; val fig = remember { s.shapes.map { fitted(it, 122.0) } }; val at = remember { mutableStateListOf<Int>().apply { addAll(List(3) { i -> (0..3).first { c -> s.wins.none { w -> w[i] == c } || c == 3 } }) } }; val spun = remember { mutableStateListOf(1f, 1f, 1f) }; var laid by remember { mutableIntStateOf(0) }; var day by remember { mutableStateOf(false) }; var moved by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); LaunchedEffect(Unit) { stage.asked() }
    val k by rememberRun(laid, stage.still, 2200, day); val total = s.total(at); val right = total == 360; val look = listOf(90.0, 210.0, 330.0)
    rememberFrames(!stage.still, awake) { dt -> for (i in 0..2) if (spun[i] < 1f) { awake.stir(); spun[i] = min(1f, spun[i] + dt * 4) } }
    fun turn(i: Int) { if (day) return; at[i] = (at[i] + 1) % 4; if (!stage.still) spun[i] = 0f; moved = true; buzz(); sounds.pop(); awake.stir() }
    fun lay() { day = true; laid++; if (laid == 1) stage.answered(s, if (right) s.answer else at.joinToString(" "), right, stage = 3, look = Look.PLAIN, turned = 0.0); if (right) sounds.good() else sounds.thud() }
    val sum = at.indices.joinToString(" + ") { "${s.cs[it][at[it]]}°" } + " = $total°"
    val say = when { day && k < 0.9f -> "Dawn. The masons push the stones together."; day && right -> "They close round the post: '360°'."; day -> if (total < 360) "'${360 - total}°' stay bare. Turn a stone, then lay them once more." else "They are '${total - 360}°' too wide. Turn a stone, then lay them once more."; laid > 0 -> "A stone's 'four' corners make 360°. So what is its lost number?"; !moved -> "Tap a stone to turn it. Make the corners at the 'post' fill it."; else -> "Each stone has 'lost' one number. Which one can you work out?" }
    Floor(stage, say, if (!day) 0f else ease(k * 2.5f), pad = { if (day && k >= 0.9f) { Sum(sum); if (right) Ending(laid == 1, { won(it, sum) }, stop) else { Go("Turn them again") { day = false }; Tab("Stop here") { stop() } } } else if (!day) Go("Lay the stones", moved) { lay() } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val v = View(Offset(w / 2, h * 0.52f), P.O, min(w / 332f, h / 340f).coerceAtMost(1.35f * d)); val set = rememberGeo(); val stray = 27.0
            fun place(i: Int): List<P> { val now = turnedTo(fig[i], at[i], look[i], stray); if (spun[i] >= 1f) return now; val was = turnedTo(fig[i], (at[i] + 3) % 4, look[i], stray); val a = centroid(was); val b = centroid(now); val by = half((now[1] - now[0]).dir - (was[1] - was[0]).dir); val t = ease(spun[i]).toDouble(); val m = mix(a, b, t); return was.map { m + spin(it - a, P.O, by * t) } }
            fun tight(i: Int): List<P> { var a = look[0] - s.cs[0][at[0]] / 2.0; for (j in 0 until i) a += s.cs[j][at[j]]; return turnedTo(fig[i], at[i], a + s.cs[i][at[i]] / 2.0, 0.0) }
            fun whole(i: Int, t: Double): List<P> { val x = turnedTo(fig[i], at[i], look[i], stray); val y = tight(i); val a = centroid(x); val b = centroid(y); val by = half((y[1] - y[0]).dir - (x[1] - x[0]).dir); return x.map { mix(a, b, t) + spin(it - a, P.O, by * t) } }
            Canvas(Modifier.fillMaxSize().testTag("stones").wakes(awake).semantics { contentDescription = "Three crooked stones. At the post: " + at.indices.joinToString(", ") { if (at[it] == s.blank[it]) "a corner without a number" else "${s.cs[it][at[it]]} degrees" } }.finger(onDown = { !day }, onUp = { o, tapped -> if (tapped) { val p = v.back(o); (0..2).firstOrNull { holds(place(it), p) }?.let(::turn) ?: (0..2).minBy { centroid(place(it)) far p }.let { if (centroid(place(it)) far p < 62) turn(it) } } })) { val u = density; val g = if (day) ease(k / 0.6f).toDouble() else 0.0; val dark = !day
                if (day && !right && k > 0.6f) { val a = look[0] - s.cs[0][at[0]] / 2.0; if (total < 360) empty(v.at(P.O), a + total, 360.0 - total, 70 * u, u, alpha = part(k, 0.6f, 0.9f)) }
                for (i in 0..2) { val ps = if (day) whole(i, g) else place(i); val o = ps.map(v::at); val p = pathOf(o); val tone = listOf(Color(0xFFB9A58D), Color(0xFFA3AFBF), Color(0xFFC59A86))[i]; translate(2 * u, 4 * u) { drawPath(p, Color(0x44000000)) }; drawPath(p, Brush.linearGradient(listOf(lerpWhite(tone, 0.3f), tone), p.getBounds().topLeft, p.getBounds().bottomRight), alpha = if (day && total > 360 && i == 2) 0.85f else 1f); clipPath(p) { val r = Random(i + 3); repeat(26) { drawCircle(Color(0xFF3B3244).copy(alpha = 0.16f), (0.8f + 2 * r.nextFloat()) * u, p.getBounds().topLeft + Offset(r.nextFloat() * p.getBounds().width, r.nextFloat() * p.getBounds().height)) } }; drawPath(p, Color(0xFF463A3A), style = Stroke(2 * u, join = StrokeJoin.Round))
                    if (day || spun[i] > 0.5f) for (c in 0..3) { val by = corners(ps)[c]; val from = (ps[(c + 1) % 4] - ps[c]).dir; val here = c == at[i]; val lost = c == s.blank[i] && !day; if (day && !here) continue; if (here) { drawPath(wedge(o[c], from, by, 27 * u), Color(0xFFFFD36B).copy(alpha = 0.85f)); drawPath(wedge(o[c], from, by, 27 * u), Color(0xFF7A5200), style = Stroke(1.6f * u, join = StrokeJoin.Round)) }
                        stamp(set, if (lost) "?" else "${s.cs[i][c]}°", o[c] + ray(from + by / 2) * seat(by, 15 * u, 25 * u, 44 * u), u, if (lost) Hue.coral else Hue.ink, if (here) Color.White else Color(0xFFF1ECE4), if (here) 16f else 13f, ring = if (lost) Hue.coral else null) } }
                post(v.at(P.O), u); if (dark && !moved) { val c = v.at(centroid(place(0))); val r = 74 * v.u; drawArc(Color(0xFFFFD36B), -38f, 58f, false, c - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3 * u, cap = StrokeCap.Round)); arrowTo(c + ray(-18.0) * r, c + ray(-30.0) * r, u, Color(0xFFFFD36B)) } }
            if (!day) for (i in 0..2) QuietSpot("Turn stone ${i + 1}. Corners " + (0..3).joinToString(", ") { if (it == s.blank[i]) "lost" else "${s.cs[i][it]}" } + ". At the post: " + if (at[i] == s.blank[i]) "lost" else "${s.cs[i][at[i]]}", v.at(centroid(turnedTo(fig[i], at[i], look[i], stray))), 60.dp) { turn(i) } } } }

// ---------------------------------------------------------------------------------------------------- five heaps

@Composable
private fun HeapsNight(stage: Stage, won: (Boolean, String?) -> Unit, stop: () -> Unit, label: () -> Unit) { val heaps = remember { Heaps.make(stage.rng) }; val figs = remember { heaps.tiles.map { t -> t.ps.turnedBy(stage.rng.nextDouble() * 360).let { p -> val k = 1 / reach(p); val m = p.reduce(P::plus) / p.size.toDouble(); p.map { (it - m) * k } } } }; val on = remember { mutableStateListOf<Int>() }; var day by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; LaunchedEffect(Unit) { stage.asked() }; val k by rememberRun("day", stage.still, 2600, day); val yes = heaps.tiles.indices.filter { heaps.tiles[it].yes }.toSet(); val right = on.toSet() == yes; val off = heaps.tiles.indices.count { (it in on) != (it in yes) }
    val floors = remember { heaps.tiles.mapIndexed { i, t -> val q = figs[i]; if (!t.yes) null else when (t.kind) { Kind13.REGULAR -> Paving.regular(t.n, q[0] far q[1])?.let { p -> val a = (q[1] - q[0]).dir; Paving(p.tiles.map { x -> x.map { q[0] + spin(it, P.O, a) } }, spin(p.u, P.O, a), spin(p.v, P.O, a)) }; Kind13.HOUSE -> Paving.house(q); else -> Paving.byHalfTurns(q) }?.around(q[0], 1.7) } }
    fun tap(i: Int) { if (day) return; if (!on.remove(i)) on += i; sounds.pop() }
    fun lay() { day = true; stage.answered(heaps, Heaps.write(on), right, guess = 1.0 / 32, stage = 3, look = Look.PLAIN, turned = 0.0); if (right) sounds.good() else sounds.thud() }
    val say = when { !day -> "Tap every heap of tiles that could 'cover' a whole floor."; k < 0.9f -> "Dawn. The masons try all five."; right -> "You knew all 'five'. What counts is 360° at the post."; off == 1 -> "All but 'one'. Look at its post: do the corners make 360°?"; off == 5 -> "All went the 'other' way. Do the corners at the post make 360°?"; else -> "${inWords(off).replaceFirstChar { it.uppercase() }} went the 'other' way. Do the corners at the post make 360°?" }
    Floor(stage, say, if (!day) 0f else ease(k * 2.5f), pad = { if (!day) Go("Lay them all", on.isNotEmpty()) { lay() } else if (k >= 0.9f) Ending(right, { won(it, null) }, stop, label) }) { BoxWithConstraints(Modifier.fillMaxSize()) { val d = LocalDensity.current.density; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val r = min(w / 4 - 13 * d, h / 6 - 5 * d); val c = listOf(Offset(w * 0.27f, h / 6), Offset(w * 0.73f, h / 6), Offset(w * 0.5f, h / 2), Offset(w * 0.27f, h * 5 / 6), Offset(w * 0.73f, h * 5 / 6)); val set = rememberGeo()
        Canvas(Modifier.fillMaxSize().testTag("heaps").semantics { contentDescription = "Five heaps of tiles" }.finger(onDown = { !day }, onUp = { o, tapped -> if (tapped) c.indices.minBy { (c[it] - o).getDistance() }.let { if (near(c[it], o, r * 1.1f)) tap(it) } })) { val u = density; for (i in c.indices) { val t = heaps.tiles[i]; val chosen = i in on; medallion(c[i], r, u, !day); val v = View(c[i], P.O, r * 1.25f)
            if (!day) { for (j in 2 downTo 0) glazed(figs[i].map { v.at(it) + Offset(3f * j * u, 3.5f * j * u) }, i + 1, u, 1f) } else clipPath(Path().apply { addOval(square(c[i], r)) }) { val z = View(c[i], figs[i][0], r * 0.95f); val f = floors[i]; if (f != null) for ((j, p) in f.withIndex()) { val g = part(k, 0.6f * j / f.size, 0.6f * j / f.size + 0.25f); if (g > 0) glazed(p.ps.map(z::at), if (heaps.tiles[i].kind != Kind13.REGULAR || t.n == 3) p.which + i else p.tone + i, u, alpha = g, floor = true) }
                else { val a = (figs[i][1] - figs[i][0]).dir; val x = cornerOf(t.n); val m = (360 / x + 1e-9).toInt(); val side = figs[i][0] far figs[i][1]; for (j in 0 until m) { val g = part(k, 0.2f * j, 0.2f * j + 0.25f); if (g > 0) glazed(tile(t.n, side).turnedBy(a + j * x).map { z.at(figs[i][0] + it) }, i + j, u, 9 * (1 - g), g) }; empty(c[i], a + m * x, 360 - m * x, r * 0.95f, u, alpha = part(k, 0.7f, 0.9f)) } }
            if (day) post(c[i], u); if (chosen) drawCircle(if (day) Hue.ink else Color(0xFFFFD36B), r + 2 * u, c[i], style = Stroke(5 * u)); if (chosen || day && k > 0.9f) { val e = c[i] + Offset(r * 0.72f, -r * 0.72f); if (!day || chosen) { drawCircle(if (day) Hue.ink else Color(0xFFFFD36B), 13 * u, e); drawPath(pathOf(listOf(e + Offset(-6 * u, 0f), e + Offset(-1.5f * u, 5 * u), e + Offset(6.5f * u, -5 * u)), false), if (day) Color.White else Color(0xFF3A2413), style = Stroke(3 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            stamp(set, if (!day) (when (t.kind) { Kind13.REGULAR -> "${t.n} equal sides"; Kind13.THREE -> "3 sides, uneven"; Kind13.FOUR -> "4 sides, crooked"; Kind13.DENTED -> "4 sides, a dent"; Kind13.HOUSE -> "two walls, a roof" }) else if (t.yes) "covers" else "a gap", c[i] + Offset(0f, r - 4 * u), u, if (day && !t.yes) Hue.coral else Hue.ink, size = 14f, alpha = if (day) part(k, 0.8f, 1f) else 1f) } }
        if (!day) for (i in c.indices) QuietSpot("Heap ${i + 1}" + if (i in on) ", chosen" else "", c[i], 90.dp) { tap(i) } } } }

// ---------------------------------------------------------------------------------------------------- a label for Ella

private val SIZES = listOf(3, 4, 5, 6, 8, 9, 10, 12, 15, 18, 20, 24)
@Composable
private fun WriteALabel(stage: Stage, next: () -> Unit, stop: () -> Unit) { val tiles = remember { mutableStateListOf<Int>() }; var given by remember { mutableIntStateOf(0) }; var day by remember { mutableStateOf(false) }; val sounds = LocalSounds.current; val k by rememberRun(given, stage.still, 2200, day); val ways = remember(given) { if (day) Share.ways(tiles) else emptyList() }; val turns = remember { List(4) { stage.rng.nextDouble() * 360 } }; val total = tiles.sumOf { wholeCorner(it)!! }
    val say = when { !day -> "Write a label for Ella that she can share in just 'one' way."; ways.isEmpty() -> if (total % 360 != 0) "Ella counts $total°. That is no 'whole' number of full turns." else "$total° would be right for ${total / 360} posts. But no sharing 'fills' them all."; ways.size == 1 -> if (ways[0].size == 1) "One post, one way. Can you do it with 'two' posts?" else "Just 'one' way to share it. A fine label!"; else -> "Ella finds '${inWords(ways.size)}' ways. Can you leave her only one?" }
    Floor(stage, say, if (!day) 0f else ease(k * 2.5f), pad = { if (!day) { androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp), maxItemsInEachRow = 6) { for (n in SIZES) Press({ if (tiles.size < Label.MOST) { tiles += n; sounds.pop() } }, Modifier.semantics { contentDescription = "Add a tile with $n sides" }, color = CHIP, shape = RoundedCornerShape(13.dp), border = CHIP_EDGE) { Box(Modifier.size(50.dp, 48.dp), Alignment.Center) { org.navgurukul.geometry.kit.T("$n", display(20.sp, Color(0xFF3A2413))) } } }; Bar { Tab("Take one off", enabled = tiles.isNotEmpty()) { tiles.removeAt(tiles.size - 1) }; Go("Give it to Ella", tiles.size >= 3) { day = true; given++; if (Label.ways(tiles) > 0) sounds.good() else sounds.thud() } } } else { Go("Change the label") { day = false }; Bar { Tab("Next floor") { next() }; Tab("Stop here") { stop() } } } }) {
        val set = rememberGeo(); Canvas(Modifier.fillMaxSize().testTag("label").semantics { contentDescription = if (tiles.isEmpty()) "An empty label" else "Your label: " + tiles.sorted().joinToString(", ") }) { val u = density; if (!day || ways.isEmpty()) { val b = Rect(20 * u, size.height * 0.5f - 84 * u, size.width - 20 * u, size.height * 0.5f + 84 * u); drawRoundRect(Color(0xFF6B4726), b.topLeft, b.size, CornerRadius(12 * u)); for (y in 1..3) drawLine(Color(0xFF523418), Offset(b.left, b.top + y * 42 * u), Offset(b.right, b.top + y * 42 * u), 2 * u); val c = b.deflate(16 * u); drawRoundRect(Color(0xFFFFF8E3), c.topLeft, c.size, CornerRadius(6 * u)); val s = tiles.sorted(); if (s.isEmpty()) write(set, "?", c.center, Color(0xFFB9A98F), 34f); val gap = min(40 * u, (c.width - 12 * u) / 7); for ((i, n) in s.withIndex()) { val row = i / 7; val rows = (s.size + 6) / 7; val inRow = if (row < rows - 1) 7 else s.size - 7 * (rows - 1); write(set, "$n", Offset(c.center.x + (i % 7 - (inRow - 1) / 2f) * gap, c.center.y + (row - (rows - 1) / 2f) * 44 * u), Color(0xFF3A2413), 24f) } }
            else { val s = ways[0]; val n = s.size; val r = (if (n == 1) min(size.width, size.height) / 2 - 24 * u else min(size.width / 4, size.height / 4) - 10 * u).coerceAtMost(130 * u); val cs = when (n) { 1 -> listOf(Offset(0.5f, 0.5f)); 2 -> listOf(Offset(0.27f, 0.5f), Offset(0.73f, 0.5f)); 3 -> listOf(Offset(0.27f, 0.25f), Offset(0.73f, 0.25f), Offset(0.5f, 0.75f)); else -> listOf(Offset(0.27f, 0.25f), Offset(0.73f, 0.25f), Offset(0.27f, 0.75f), Offset(0.73f, 0.75f)) }; for (i in 0 until n) { val c = Offset(cs[i].x * size.width, cs[i].y * size.height); medallion(c, r, u); morning(s[i], c, r, turns[i % 4], u, set, k) } } } } }
