package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.gap
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.Geo
import org.navgurukul.geometry.kit.geo.rayBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Sweet Water. One well is sweet, the rest are salt, and a rope laid over the ground hums when sweet water lies under it. A rope that stops
 * at its posts hears little, one that runs on hears far: whoever knows what a segment, a ray and a line cover knows where to dig.
 */
@Composable
internal fun SweetWater(stage: Stage) { var level by remember { mutableIntStateOf(((stage.level() - 0.12) / 0.14).toInt().coerceIn(0, 5)) }; var round by remember { mutableIntStateOf(0) }; var lost by remember { mutableIntStateOf(0) }; var own by remember { mutableStateOf<Field?>(null) }; var same by remember { mutableStateOf<Field?>(null) }; var making by remember { mutableStateOf(false) }; var found by remember { mutableIntStateOf(0) }; var lucky by remember { mutableStateOf(false) }
    fun leave() = stage.done(Keepsake("A 'ray' starts at its first letter, runs through the second, and on. A 'line' runs on both ways.", rayBar("BA"), when (found) { 0 -> if (lucky) "You dug into sweet water by luck." else "The sweet well stayed hidden this time."; 1 -> "Your ropes found the sweet well."; else -> "Your ropes found $found sweet wells." }))
    key(round, making) { if (making) MakeLand({ own = it; making = false; round++ }) { making = false; round++ } else { val f = remember { own ?: same ?: Wells.field(stage.rng, level) }; own = null; same = null
        Land(stage, f, level, first = round == 0) { won, sure, then -> if (won) { if (sure) found++ else lucky = true }; when (then) { After.STOP -> leave(); After.MAKE -> making = true; After.SAME -> { same = f; round++ }; After.NEW -> { if (won) { lost = 0; level = min(5, level + 1) } else if (++lost >= 2) { lost = 0; level = (level - 1).coerceAtLeast(0) }; round++ } } } } } }
private enum class After { NEW, SAME, MAKE, STOP }

/** "Well 3", "Wells 3 and 5". */
private fun wells(ws: Collection<Int>) = ws.sorted().map { "${it + 1}" }.let { (if (it.size == 1) "Well " else "Wells ") + if (it.size == 1) it[0] else it.dropLast(1).joinToString(", ") + " and " + it.last() }

/** The board: 6 by 6 steps, as large as fits. */
private class Yard(size: Size, dp: Float) { val k = min(54 * dp, (min(size.width, size.height) - 36 * dp) / 6); private val o = Offset(size.width / 2 - 3 * k, size.height / 2 + 3 * k); fun at(p: P) = o + Offset((p.x * k).toFloat(), (-p.y * k).toFloat()); val box = Rect(o.x - 17 * dp, o.y - 6 * k - 17 * dp, o.x + 6 * k + 17 * dp, o.y + 17 * dp) }

@Composable
private fun Land(stage: Stage, f: Field, level: Int, first: Boolean, onEnd: (won: Boolean, sure: Boolean, After) -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val dig = remember { Dig(f, stage.rng.nextInt(f.wells.size)) }; val coil = rememberCoil(); val hum = rememberGlide(start = 1f); val water = rememberGlide()
    var asked by remember { mutableIntStateOf(0) }; var asking by remember { mutableStateOf(false) }; val gone = remember { mutableStateListOf<Int>() }; var pick by remember { mutableIntStateOf(-1) }; var dug by remember { mutableIntStateOf(-1) }; var news by remember { mutableStateOf<String?>(null) }
    val left = f.ropes - asked; val over = dug >= 0; val name = coil.laid?.name { f.letter(it) }
    fun ask() { val l = coil.laid ?: return; if (asking || over || left <= 0) return; asking = true; pick = -1; news = null
        coil.again(650) { val yes = dig.ask(l); asked = dig.asked.size; val n = l.name { f.letter(it) }.said; news = if (yes) "It hums: the sweet well is 'on' $n." else "No sound: the sweet well is 'not' on $n."; if (yes) { sounds.good(); buzz(); hum.set(0f); hum.to(1f, 1100) } else sounds.thud(); coil.drop(); asking = false } }
    fun touch(w: Int) { if (over || asking) return; pick = if (pick == w) -1 else w; coil.drop(); sounds.pop() }
    fun dig() { val w = pick; if (w < 0 || over) return; if (dig.fits().size == 1) { val q = LeftOver(dig, level); stage.answered(q, "well ${w + 1}", guess = 1.0 / f.wells.size, stage = 2) }; dug = w; pick = -1; if (w == dig.sweet) sounds.good() else sounds.pop(); water.to(1f, 1500) }
    val fits = if (over) dig.fits() else emptyList(); val won = dug == dig.sweet && over; val no = if (over && !won) dig.against(dug) else null
    val say = when {
        over && won -> { val also = fits - dug; if (also.isEmpty()) "Sweet water! Only well ${dug + 1} fitted 'all' you heard." else "Sweet water, but by 'luck': ${wells(also).lowercase()} fitted too." }
        no != null -> { val n = no.first.name { f.letter(it) }.said; if (no.second) "Salt. That rope hummed, and well ${dug + 1} is 'not' on $n." else "Salt. That rope was silent, and well ${dug + 1} is 'on' $n." }
        over -> "Salt: ${wells(fits).lowercase()} ${if (fits.size == 2) "both" else "all"} fitted. ${if (left > 0) "Ask more before you dig." else "Choose ropes that 'split' the wells."}"
        asking -> "The rope runs out..."; pick >= 0 -> if (pick in gone) "You crossed out well ${pick + 1}." else "Well ${pick + 1}: is it the 'sweet' one?"
        name != null -> when (name.sort) { Sort.SEGMENT -> "'Segment' ${name.letters} stops at both posts."; Sort.RAY -> "'Ray' ${name.letters} starts at ${name.a} and runs past ${name.b}."; Sort.LINE -> "'Line' ${name.letters} runs past both posts." }
        news != null -> news!!; first -> "Find the one 'sweet' well: a rope hums if it lies over it."; else -> "Which rope will tell you most about the wells?" }
    val more = when { over || asking -> null; pick >= 0 -> null; name != null -> null; news != null -> if (left == 0) "No rope left: dig where it all fits." else "Tap a well to cross it out, or to dig."; first -> null; else -> "Stop at a post, or run past it." }
    Place(say, more, Land.DUSK, pad = {
        Row(Modifier.heightIn(min = 58.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { if (name != null && !asking) Sign(name) else if (first && news == null && !asking && !over) Say2("Draw from post to post.") else for ((l, yes) in dig.asked.take(asked)) Row(Modifier.semantics(mergeDescendants = true) { contentDescription = l.name { f.letter(it) }.said + if (yes) ": it hummed" else ": no sound" }, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Geo(l.name { f.letter(it) }.sign, style = display(25.sp, Salt.ink)); Canvas(Modifier.size(20.dp)) { mark(center, yes, 8.dp.toPx()) } } }
        if (over) { Go(if (won) "Next land" else "Another land", !water.busy) { onEnd(won, fits.size == 1, After.NEW) }; Bar { if (!won) Tag("This land again", enabled = !water.busy, size = 15f) { onEnd(won, fits.size == 1, After.SAME) }; if (won && level >= 2) Tag("Make a land", enabled = !water.busy, size = 15f) { onEnd(won, fits.size == 1, After.MAKE) }; Tag("Stop here", enabled = !water.busy, size = 15f) { onEnd(won, fits.size == 1, After.STOP) } } }
        else if (pick >= 0) Bar { Go("Dig here", wide = 130.dp) { dig() }; Tag(if (pick in gone) "Put it back" else "Cross it out") { if (pick in gone) gone -= pick else gone += pick; pick = -1; sounds.pop() } }
        else Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) { Canvas(Modifier.size((34 * f.ropes).dp, 40.dp).semantics { contentDescription = "$left ropes left" }) { for (i in 0 until f.ropes) bundle(Offset((17 + 34 * i).dp.toPx(), center.y), i < left) }; Go("Ask", coil.laid != null && left > 0 && !asking) { ask() } } }) { size -> val y = remember(size) { Yard(size, dp) }; val spots = remember(size) { f.posts.map { y.at(it) } }
        RopeBoard(coil, spots, y.box, f::letter, !over && !asking && left > 0, short = !asking, what = dig, onStart = { pick = -1; news = null }, onTapAt = { o -> f.wells.indices.minBy { (y.at(f.wells[it]) - o).getDistance() }.let { w -> if ((y.at(f.wells[w]) - o).getDistance() < 27 * dp) { touch(w); true } else false } }, onLaid = { pick = -1; news = null },
            under = { yard(y); dig.asked.take(asked).forEachIndexed { i, (l, yes) -> val last = i == asked - 1; val a = spots[l.a]; val b = spots[l.b]; if (yes) { if (last && hum.at < 1f) humming(a, b, l, y.box, hum.at) else rope(a, b, if (l.openA) 1f else 0f, if (l.openB) 1f else 0f, y.box, 13 * dp, 5 * dp, Salt.sweet, Salt.sweetDark, Salt.sweetWash) } else rope(a, b, if (l.openA) 1f else 0f, if (l.openB) 1f else 0f, y.box, 13 * dp, 3.5f * dp, Salt.stone, Salt.stoneDark, Salt.white, alpha = 0.55f) }
                if (over && no != null) { val l = no.first; val u = (spots[l.b] - spots[l.a]).unit(); val p = if (l.openA) spots[l.a] - u * toEdge(spots[l.a], -u, y.box) else spots[l.a]; val q = if (l.openB) spots[l.b] + u * toEdge(spots[l.b], u, y.box) else spots[l.b]; drawLine(Salt.sun.copy(alpha = 0.5f), p, q, 15 * dp, StrokeCap.Round) } }) { set ->
            f.wells.forEachIndexed { i, w -> val on = i == dug; well(set, y.at(w), i + 1, i in gone && !over, i == pick || on && !won, if (on) androidx.compose.ui.graphics.lerp(Salt.deep, if (won) Salt.sweet else Salt.white, water.at) else Salt.deep, if (on && won) water.at else 0f, over && i in fits && !(on && won), if (on && !won && water.at > 0.5f) Salt.ink else Salt.white) }
            f.posts.forEachIndexed { i, _ -> peg(set, spots[i], "${f.letter(i)}", 13 * dp) }
            // The travellers wait at the edge, and go to drink when the water is sweet.
            if (over && won) { val w = y.at(f.wells[dug]); val from = Offset(if (w.x < size.width / 2) y.box.right else y.box.left, y.box.bottom); val u = (w - from).unit(); for (i in 0 until 3) { val go = (water.at * 1.25f - i * 0.1f).coerceIn(0f, 1f); val end = w - (u * (30 * dp)) + u.left * ((i - 1) * 24 * dp); walker(mix(from, end, go), u, if (go < 1f) go * 6 else 0f, listOf(Salt.rani, Salt.blue, Salt.sunDark)[i], 8 * dp) } } }
        if (!over && !asking) Here { f.wells.forEachIndexed { i, w -> Hush("Well ${i + 1}" + if (i in gone) ", crossed out" else "", y.at(w)) { touch(i) } } } } }
@Composable private fun Say2(text: String) = org.navgurukul.geometry.kit.T(text, org.navgurukul.geometry.kit.sans(16.sp, Salt.soft))

/** The ground of the game: a marked square on the salt. */
private fun DrawScope.yard(y: Yard) { val d = density; drawRoundRect(Salt.white.copy(alpha = 0.32f), y.box.topLeft, y.box.size, androidx.compose.ui.geometry.CornerRadius(16 * d)); for (i in 0..6) for (j in 0..6) drawCircle(Salt.ink.copy(alpha = 0.13f), 1.8f * d, y.at(P(i, j))) }
/** One rope left: a small coil; or the place where one was. */
private fun DrawScope.bundle(at: Offset, full: Boolean) { val d = density; if (!full) { drawCircle(Salt.ink.copy(alpha = 0.18f), 10 * d, at, style = Stroke(1.6f * d)); return }; drawCircle(Salt.shade, 12 * d, at + Offset(1 * d, 2.5f * d)); for ((r, c) in listOf(11f to Salt.ropeDark, 9.5f to Salt.rope, 7.5f to Salt.ropeDark, 6.2f to Salt.rope)) drawCircle(c, r * d, at); drawCircle(Salt.ropeDark, 3 * d, at) }
/** A rope over sweet water shakes like a string, less and less. */
private fun DrawScope.humming(a: Offset, b: Offset, l: Laid, box: Rect, t: Float) { val d = density; val u = (b - a).unit(); val n = u.left; val p = if (l.openA) a - u * toEdge(a, -u, box) else a; val q = if (l.openB) b + u * toEdge(b, u, box) else b; val long = (q - p).getDistance(); val waves = (long / (46 * d)).toInt().coerceAtLeast(2); val push = sin(t * 34f) * (1 - t) * 6 * d
    val path = pen; path.rewind(); for (i in 0..waves * 6) { val s = i / (waves * 6f); val o = mix(p, q, s) + n * (push * sin(s * waves * PI).toFloat()); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; drawPath(path, Salt.sweetDark, style = Stroke(6 * d, cap = StrokeCap.Round)); drawPath(path, Salt.sweet, style = Stroke(4 * d, cap = StrokeCap.Round)) }

/** Building a land for others: the phone works out how many ropes the best digger needs, or which wells no rope can tell apart. */
@Composable
private fun MakeLand(onPlay: (Field) -> Unit, onBack: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val set = rememberGeo(); val posts = remember { mutableStateListOf(P(2, 2), P(4, 3)) }; val wells = remember { mutableStateListOf(P(0, 1), P(5, 1)) }
    val f = Field(posts.toList(), wells.toList(), 1); val ready = posts.size >= 2 && wells.size >= 2; val need = remember(posts.toList(), wells.toList()) { if (ready) f.need() else 0 }; val twins = remember(posts.toList(), wells.toList()) { if (ready) f.twins().firstOrNull() else null }
    val hair = wells.indices.firstOrNull { w -> posts.indices.any { i -> (0 until i).any { j -> gap(wells[w], posts[i], posts[j]).let { it > 1e-6 && it < 0.3 } } } }
    var mine by remember { mutableStateOf(false) }; fun tap(p: P) { mine = true; sounds.pop(); when (p) { in posts -> { posts -= p; if (wells.size < 7) wells += p }; in wells -> wells -= p; else -> if (posts.size < 4) posts += p else if (wells.size < 7) wells += p } }
    val good = ready && hair == null && need in 1..6; val say = when { !ready -> "Put down at least 'two' posts and 'two' wells."; hair != null -> "Well ${hair + 1} is almost on a rope. Move it, so that all can see."; twins != null -> "No rope can tell ${wells(twins).lowercase()} apart. Move a post or a well."; else -> "A sharp digger needs $need ${if (need == 1) "rope" else "ropes"} here." }
    Place(say, if (good) "Each tap changes a dot: post, well, empty." else null, Land.DUSK, pad = { Bar { Go("Play it", good && mine) { onPlay(Field(posts.toList(), wells.toList(), need)) }; Tag("Go back") { onBack() } } }) { size -> val y = remember(size) { Yard(size, dp) }
        Canvas(Modifier.fillMaxSize().testTag("make").semantics { shows(f); contentDescription = "Your land: ${posts.size} posts and ${wells.size} wells" }.finger(onDown = { true }, onUp = { o, _ -> ALL.minBy { (y.at(it) - o).getDistance() }.let { if ((y.at(it) - o).getDistance() < y.k * 0.6f) tap(it) } })) { yard(y); for (i in posts.indices) for (j in 0 until i) { val a = y.at(posts[i]); val u = (y.at(posts[j]) - a).unit(); thin(a - u * toEdge(a, -u, y.box), a + u * toEdge(a, u, y.box), Salt.ropeDark, 1.4f * dp, true, 0.5f) }; wells.forEachIndexed { i, w -> well(set, y.at(w), i + 1, chosen = i == hair, fits = twins != null && i in twins) }; posts.forEachIndexed { i, p -> peg(set, y.at(p), "${f.letter(i)}", 13 * dp) } }
        Here { for (p in ALL) Hush(when (p) { in posts -> "Post ${f.letter(posts.indexOf(p))}"; in wells -> "Well ${wells.indexOf(p) + 1}"; else -> "Dot ${p.x.toInt()}, ${p.y.toInt()}" }, y.at(p), 46.dp) { tap(p) } } } }
private val ALL = (0..6).flatMap { x -> (0..6).map { y -> P(x, y) } }
