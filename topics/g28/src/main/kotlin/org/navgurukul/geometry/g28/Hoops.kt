package org.navgurukul.geometry.g28

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.corners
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
import kotlin.random.Random

// Way 5. Four posts in a pool, and a hoop that grows between them until a post stops it. Does it touch all four?

/** Four posts, anticlockwise from A. */
internal class Posts(val name: String, val ps: List<P>) { val sizes = corners(ps).map { Math.round(it).toDouble() }; val hoop = Hoop(ps[0], ps[1]); val stop = hoop.first(ps.drop(2)); val low = max(stop - 0.95, 0.0).coerceAtMost(stop - 0.3); val fits = fits(ps)
    /** The post that stops the tube: C or D; both when it fits. */
    val hit: List<Int> = listOf(2, 3).filter { abs(hoop.reaches(ps[it]) - stop) < 1e-6 }
    val round = hoop.at(stop)
    /** Easy to see: no two posts on top of each other, and one that is left out stands well away from the hoop. */
    val clear: Boolean get() = (0..3).all { i -> (0 until i).all { (ps[i] far ps[it]) > 0.5 * round.r } } && (fits || listOf(2, 3).filter { it !in hit }.all { (round.c far ps[it]) > round.r * 1.12 })
    /** What must stay in view, from the first hoop to the last, with the posts. */
    val all: Circle = run { val first = hoop.at(low); val n = (ps[1] - ps[0]).left.unit; val c = ((first.c - n * first.r) + (round.c + n * round.r)) / 2.0; Circle(c, maxOf((round.c far c) + round.r, (first.c far c) + first.r, ps.maxOf { it far c })) } }
internal object Pool {
    val BOX = Posts("a rectangle", listOf(P(-0.75, -0.5), P(0.75, -0.5), P(0.75, 0.5), P(-0.75, 0.5)))
    val LEAN = Posts("a leaning box", listOf(70.0, 110.0, 70.0, 110.0).let { c -> val h = P.polar(1.15, c[0]); val a = P(-0.75, -0.55); val b = P(0.65, -0.55); listOf(a, b, b + h, a + h) })
    val KITE = Posts("a kite with two square corners", listOf(P(0.0, -1.0), P.polar(1.0, 14.0), P(0.0, 1.0), P.polar(1.0, 166.0)))
    val SLANT = Posts("a shape with two equal slopes", listOf(P.polar(1.0, 210.0), P.polar(1.0, -30.0), P.polar(1.0, 60.0), P.polar(1.0, 120.0)))
    /** Corners told by number only: other ones each time. One hoop takes them all, or a post stands well clear of it. */
    fun some(fit: Boolean, rng: Random): Posts = generateSequence { val a = 55.0 + 5 * rng.nextInt(15); val b = 55.0 + 5 * rng.nextInt(15); val off = if (fit) 0 else listOf(-30, -20, 20, 30).random(rng); listOf(a, b, 180 - a + off, 180 - b - off) }.take(400)
        .filter { cs -> cs.all { it in 55.0..125.0 && it != 90.0 } }.mapNotNull { cs -> (if (fit) onRing(cs, rng) else boxOf(cs, rng))?.let(::whole) }.firstOrNull { it.fits == fit && it.clear } ?: made(if (fit) listOf(75.0, 100.0, 105.0, 80.0) else listOf(110.0, 80.0, 95.0, 75.0), Random(5))
    private fun whole(ps: List<P>): Posts { val o = around(ps[0], ps[1], ps[2])!!; return Posts("four posts", ps.map { (it - o.c) / o.r }) }
    /** Any four corners, by their sizes, as big as the others. */
    fun made(cs: List<Double>, rng: Random): Posts { val ps = (if (abs(cs[0] + cs[2] - 180) < 1e-6) onRing(cs, rng) else boxOf(cs, rng))!!; return whole(ps) }
}
private enum class H { BET, SWELL, SEEN, SUM, NUMBERS, PULL }

@Composable
internal fun HoopWay(stage: Stage) { var ask by remember { mutableStateOf(false) }; val deep = stage.depth >= 3; val sets = remember { if (!deep) emptyList() else stage.rng.nextBoolean().let { listOf(Pool.some(it, stage.rng), Pool.some(!it, stage.rng)) } }
    if (ask) { val q = remember { Make.four(stage.rng, Make.round(stage.rng, stage.world), find = deep, neat = false) }; AskView(stage, q) { stage.done(Keep.hoop(sets)) } } else if (deep) PoolByNumbers(stage, sets) { ask = true } else PoolTour(stage) { ask = true } }

@Composable
private fun PoolTour(stage: Stage, onDone: () -> Unit) { val all = remember { listOf(Pool.BOX, Pool.LEAN, Pool.KITE, Pool.SLANT) }; var nth by remember { mutableIntStateOf(0) }; var sums by remember { mutableStateOf(false) }
    if (sums) PostSums(stage, all, onDone) else androidx.compose.runtime.key(nth) { Swim(stage, all[nth], first = nth == 0, seen = nth) { if (nth == all.lastIndex) sums = true else nth++ } } }

/** One set of posts: say what you think, swell the tube, see. With [numbers] the corners are shown first, without the posts. */
@Composable
internal fun Swim(stage: Stage, posts: Posts, first: Boolean, seen: Int, numbers: Boolean = false, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = remember { stage.pose().lean(stage.rng, posts.ps) }
    var step by remember { mutableStateOf(H.BET) }; var bet by remember { mutableIntStateOf(-1) }; var high by remember { mutableDoubleStateOf(posts.low) }; var goal by remember { mutableStateOf<Double?>(null) }; var held by remember { mutableStateOf(false) }
    fun swell(to: Double) { if (step != H.SWELL) return; high = to.coerceIn(posts.low, posts.stop); if (high >= posts.stop - 1e-9) { step = H.SEEN; goal = null; held = false; buzz(); if (posts.fits) sound.good() else sound.thud() } }
    val t by rememberFrames(!stage.still, awake) { dt -> goal?.let { g -> val n = min(g, high + dt * 0.9); if (n >= g) goal = null; swell(n); awake.stir() } }
    fun more() { val g = (goal ?: high) + (posts.stop - posts.low) / 2.5; if (stage.still) swell(g) else { goal = min(g, posts.stop); awake.stir() } }
    val c = posts.sizes; val names = "ABCD"; val out = listOf(2, 3).firstOrNull { it !in posts.hit }; val right = (bet == 0) == posts.fits
    val words = when (step) { H.BET -> if (numbers) (if (seen == 0) "Four posts, with these corners in order." else "Four other posts, the corners in order.") + " Can s'one hoop' touch all four?" else if (first) "A round hoop grows between four posts. Can s'one hoop' touch all four?" else "Now ${posts.name}. Can one hoop touch all four?"
        H.SWELL -> "You say ${if (bet == 0) "yes" else "no"}. 'Pull the hoop' and let it grow."
        else -> (if (right) "Yes, as you said: " else "Look: ") + (if (posts.fits) "it touches s'all four'." else "it stops at ${names[posts.hit[0]]}, and ${names[out!!]} is s'left out'.") + if (posts.name.startsWith("a kite")) " Even though its sides are so different." else "" }
    Place(words, { Tiles() }, high = 134, pad = { when (step) {
        H.BET -> { Reach { Pick("Yes, all four", on = bet == 0) { bet = 0 }; Pick("No, one is left out", on = bet == 1) { bet = 1 } }; Go("Let it grow", bet >= 0) { step = H.SWELL; sound.pop() } }
        H.SWELL -> Pick("Grow a little") { more() }
        else -> { if (numbers) Reach { Sum("A + C = ${deg(c[0] + c[2])}", 18, Hue.rim, true); Sum("B + D = ${deg(c[1] + c[3])}", 18, Hue.home, true) }; Go("Go on", onClick = onDone) } } }) {
        val size = constraints.box(); val d = k.d; val v = poolView(size, d, posts, turn); val top = posts.hoop.at(high).let { it.c + (posts.ps[1] - posts.ps[0]).left.unit * it.r }; val g = v.at(top)
        Canvas(Modifier.fillMaxSize().testTag("pool").wakes(awake).semantics { contentDescription = if (step == H.SEEN) "The hoop touches " + (if (posts.fits) "all four posts" else "A, B and ${names[posts.hit[0]]}. ${names[out!!]} is outside") else if (numbers) "Four corners in order: ${c.joinToString { nice(it) + " degrees" }}" else "Four posts in a pool: ${posts.name}. A hoop is held by A and B" }
            .fingerFor(step, onDown = { q -> if (step == H.SWELL && (near(q, g, 70 * d) || abs((q - v.at(posts.hoop.at(high).c)).getDistance() - v.px(posts.hoop.at(high).r)) < 34 * d)) { held = true; goal = null; true } else false }, onMove = { q, _ -> val m = (posts.ps[0] + posts.ps[1]) / 2.0; val n = (posts.ps[1] - posts.ps[0]).left.unit; val far = (v.back(q) - m) dot n; val half = (posts.ps[0] far posts.ps[1]) / 2; if (far > 0.05) swell(max(high, (far * far - half * half) / (2 * far))) }, onUp = { _, _ -> held = false })) {
            if (numbers && step == H.BET) { fourCards(k, size, c); return@Canvas }
            val circle = posts.hoop.at(high); val now = v.at(circle.c); tube(k, now, v.px(circle.r)); val done = step == H.SEEN
            if (done) { drawPath(k.path.lay(v, posts.ps), Color.White.copy(alpha = 0.55f), style = k.pen(2.2f)); if (numbers) for (i in 0..3) between(k, v.at(posts.ps[i]), v.at(posts.ps[(i + 1) % 4]), v.at(posts.ps[(i + 3) % 4]), if (i % 2 == 0) Hue.rim else Hue.home, 22f, deg(c[i]), size = 15f) }
            for (i in 0..3) post(k, v.at(posts.ps[i]), names[i].toString(), (posts.ps[i] - posts.round.c).dir + turn, touched = i < 2 || done && i in posts.hit)
            if (done && out != null && !numbers) { val p = v.at(posts.ps[out]); val u = (p - now).let { it / it.getDistance() }; drawLine(Hue.lathDark, now + u * (v.px(circle.r) + 8 * d), p - u * 12f * d, 3 * d, StrokeCap.Round, k.dash) }
            if (step == H.SWELL) { val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat(); drawCircle(Hue.go.copy(alpha = if (held) 0.3f else 0.12f + 0.16f * beat), 28 * d, g); grip(k, g) } }
        if (step == H.SWELL) QuietSpot("The handle of the hoop", g) { more() } } }

/** After the tour: the sizes of the corners, of all four sets at once. */
@Composable
private fun PostSums(stage: Stage, all: List<Posts>, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; var typed by remember { mutableStateOf("") }; var told by remember { mutableStateOf<String?>(null) }; val solved = told == "180"
    val extra = remember { Pool.some(stage.rng.nextBoolean(), stage.rng) }; val sum = extra.sizes; val red = "${deg(sum[0])} + ${deg(sum[2])}"; val made = deg(sum[0] + sum[2]); var bet by remember { mutableIntStateOf(-1) }; var last by remember { mutableStateOf(false) }
    val words = if (!last) { if (solved) "Whenever a hoop fits, opposite corners make r'180°' together." else if (told != null) "Take one fitting shape. Add the r'red' corners, then the h'blue' ones." else "When the hoop fits, what do two r'opposite corners' add up to?" } else if (bet < 0) "Only the corners of a new set, in order. Can one hoop touch all four?" else (if ((bet == 0) == extra.fits) "Right: " else "Look: ") + if (extra.fits) "$red is r'180°'. One hoop touches all four." else "$red is r'$made', not 180°. One post is left out."
    Place(words, { Tiles() }, high = 134, pad = { if (!last) { if (!solved) Keys(typed, { typed = it }) { told = nice(it.toDouble()); if (told == "180") sound.good() else { typed = ""; sound.thud() } } else { Reach { Sum("∠A + ∠C = 180°", 18, Hue.rim, true); Sum("∠B + ∠D = 180°", 18, Hue.home, true) }; Go("Try one with numbers") { last = true } } }
        else if (bet < 0) Reach { Pick("Yes, all four") { bet = 0 }; Pick("No, one is left out") { bet = 1 } } else { Reach { Sum("$red = $made", 18, Hue.rim, true) }; Go("Go on", onClick = onDone) } }) {
        val size = constraints.box(); Canvas(Modifier.fillMaxSize().testTag("sums").semantics { contentDescription = if (last) "Four corners in order: ${sum.joinToString { nice(it) + " degrees" }}" else all.joinToString(". ") { "${it.name}: " + it.sizes.joinToString { x -> nice(x) } + if (it.fits) ", the hoop fits" else ", the hoop does not fit" } }) {
            if (last) { fourCards(k, size, sum); return@Canvas }; val w = size.width / 2; val h = size.height / 2
            for ((i, p) in all.withIndex()) { val c = Offset(w * (i % 2) + w / 2, h * (i / 2) + h / 2); val v = V(c, (min(w, h) / 2 - 20 * k.d) / 1.02f, 0.0, p.round.c); val r = v.px(p.round.r); drawCircle(Color.White.copy(alpha = 0.35f), r, c); drawCircle(if (p.fits) Hue.gold else Hue.lathDark, r, c, style = if (p.fits) k.pen(4f) else k.dashed(3f)); drawPath(k.path.lay(v, p.ps), Color.White.copy(alpha = 0.6f)); drawPath(k.path.lay(v, p.ps), Hue.ink, style = k.pen(1.8f))
                for (j in 0..3) { val at = v.at(p.ps[j]); drawCircle(Hue.ink, 4 * k.d, at); val m = v.at(p.round.c.let { o -> p.ps[j] + (((p.ps[(j + 1) % 4] - p.ps[j]).unit + (p.ps[(j + 3) % 4] - p.ps[j]).unit).unit) * (17.0 * k.d / v.u) * (if (p.sizes[j] < 80) 1.45 else 1.1) }); tag(k, deg(p.sizes[j]), m, if (j % 2 == 0) Hue.rim else Hue.home, 14f, if (j % 2 == 0) Color(0xFFFFE9E3) else Color(0xFFE6EEFF)) } } } } }

/** Depth 3: numbers first, and then a post that can be moved. */
@Composable
private fun PoolByNumbers(stage: Stage, sets: List<Posts>, onDone: () -> Unit) { var nth by remember { mutableIntStateOf(0) }
    if (nth < 2) androidx.compose.runtime.key(nth) { Swim(stage, sets[nth], first = false, seen = nth, numbers = true) { nth++ } } else PullPost(stage, onDone) }

/** The hoop is held by A, B and C. Pull D until it touches, and watch what the corners do. Also the end of a repair. */
@Composable
internal fun PullPost(stage: Stage, onDone: () -> Unit) { val k = rememberKit(); val sound = LocalSounds.current; val buzz = rememberBuzz(); val awake = rememberAwake(); val turn = remember { stage.pose().lean(stage.rng) }
    val fix = remember { listOf(P.polar(1.0, 200.0), P.polar(1.0, -35.0), P.polar(1.0, 48.0)) }; var p by remember { mutableStateOf(P.polar(0.52, 128.0)) }; var moved by remember { mutableStateOf(false) }; var on by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var out by remember { mutableStateOf(false) }
    val ps = fix + p; val b = angle(ps[0], ps[1], ps[2]); val dd = angle(ps[2], ps[3], ps[0])
    fun put(q: P, magnet: Boolean) { var n = P.polar(q.len.coerceIn(0.42, 1.32), q.dir.coerceIn(78.0, 170.0)); if (abs(n.len - 1) < 0.022 && magnet) n = n.unit; if (!convex(fix + n)) return; p = n; moved = true; if (n.len > 1.12) out = true; val was = on; on = abs(n.len - 1) < 1e-9; if (on && !was) { buzz(); sound.note(523.3) } }
    val t by rememberFrames(!stage.still, awake); val x = Math.round(b + dd).toInt(); val done = on && !held
    val words = if (done) "It touches at exactly h'180°'. So s'180° means one hoop', every time." else if (!moved) "'Pull D' until the hoop touches it, too. Watch B + D." else if (p.len < 1) "D is inside, and its corner is too h'wide'." else "D is outside, and its corner is too h'narrow'."
    Place(words, { Tiles() }, high = 134, pad = { Flank({ Pick("Inward", says = "Pull D inward") { put(P.polar(if (p.len > 1 && p.len < 1.09) 1.0 else p.len - 0.08, p.dir), true) } }, { Pick("Outward", says = "Pull D outward") { put(P.polar(if (p.len < 1 && p.len > 0.91) 1.0 else p.len + 0.08, p.dir), true) } }) { Sum("B + D = $x°", 19, Hue.home, on) }; Go("Go on", done, onClick = onDone) }) {
        val size = constraints.box(); val d = k.d; val v = V(Offset(size.width / 2, size.height / 2), fit(size, 1.3, 8 * d), turn)
        Canvas(Modifier.fillMaxSize().testTag("pull").wakes(awake).semantics { contentDescription = "A hoop held by A, B and C. The corner at B is ${nice(Math.round(b).toDouble())} degrees, the one at D ${nice(Math.round(dd).toDouble())}" }
            .fingerFor(Unit, onDown = { q -> if (near(q, v.at(p), 56 * d)) { held = true; true } else false }, onMove = { q, _ -> put(v.back(q), true) }, onUp = { _, _ -> held = false; if (abs(p.len - 1) < 0.03) put(p, true).also { if (!on) put(p.unit, true) } })) {
            tube(k, v.at(P.O), v.px(1.0)); drawPath(k.path.lay(v, ps), Color.White.copy(alpha = 0.35f)); drawPath(k.path.lay(v, ps), Hue.ink, style = k.pen(2.2f)); between(k, v.at(ps[1]), v.at(ps[2]), v.at(ps[0]), Hue.home, 26f, deg(Math.round(b).toDouble())); between(k, v.at(ps[3]), v.at(ps[0]), v.at(ps[2]), Hue.home, 26f, deg((x - Math.round(b)).toDouble()))
            for (i in 0..2) post(k, v.at(ps[i]), "ABC"[i].toString(), ps[i].dir + turn, true); val g = v.at(p); val beat = if (stage.still || awake.asleep) 0.5f else (0.5 + 0.5 * sin(t * 3.4)).toFloat(); if (!moved || held) drawCircle(Hue.go.copy(alpha = 0.14f + 0.16f * beat), 28 * d, g); post(k, g, "D", p.dir + turn, on); if (!on) drawCircle(Hue.go, 15 * d, g, style = k.pen(2.6f)) } } }

internal fun poolView(size: Size, d: Float, posts: Posts, turn: Double) = V(Offset(size.width / 2, size.height / 2), fit(size, posts.all.r, 26 * d), turn, posts.all.c)
/** Four corners told by size only, in order. */
internal fun DrawScope.fourCards(k: Kit28, size: Size, c: List<Double>) { val o = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) * 0.30f; for (i in 0..3) { val g = 225.0 + 90 * i; val at = o.toward(g, r); val q = o.toward(g + 90, r); drawLine(Hue.goDark.copy(alpha = 0.55f), mix(at, q, 0.36f), mix(at, q, 0.64f), 2.6f * k.d, StrokeCap.Round); val e = mix(at, q, 0.64f); val w = at.dirTo(q); for (s in listOf(145, -145)) drawLine(Hue.goDark.copy(alpha = 0.55f), e, e.toward(w + s, 9 * k.d), 2.6f * k.d, StrokeCap.Round)
    drawCircle(Color.Black.copy(alpha = 0.15f), 39 * k.d, at + Offset(0f, 3 * k.d)); drawCircle(Hue.snow, 39 * k.d, at); drawCircle(if (i % 2 == 0) Hue.rim else Hue.home, 39 * k.d, at, style = k.pen(3f)); tag(k, deg(c[i]), at + Offset(0f, 7 * k.d), if (i % 2 == 0) Hue.rim else Hue.home, 23f, Color.Transparent); tag(k, "ABCD"[i].toString(), at - Offset(0f, 18 * k.d), Hue.ink, 15f, Color.Transparent) } }
/** Water over small tiles. */
@Composable internal fun Tiles() { val k = rememberKit(); Plain(Color(0xFF9FE3E6), Color(0xFF5FC3CF)); Canvas(Modifier.fillMaxSize()) { val s = 34 * k.d; val p = k.path; p.rewind(); var x = s / 2; while (x < size.width) { p.moveTo(x, 0f); var y = 0f; while (y < size.height) { p.quadraticTo(x + 3 * k.d, y + s / 4, x, y + s / 2); p.quadraticTo(x - 3 * k.d, y + s * 0.75f, x, y + s); y += s }; x += s }; var y = s / 2; while (y < size.height) { p.moveTo(0f, y); x = 0f; while (x < size.width) { p.quadraticTo(x + s / 4, y - 3 * k.d, x + s / 2, y); p.quadraticTo(x + s * 0.75f, y + 3 * k.d, x + s, y); x += s }; y += s }; drawPath(p, Color.White.copy(alpha = 0.34f), style = k.pen(1.4f)) } }
/** The tube: red and white, floating. */
internal fun DrawScope.tube(k: Kit28, o: Offset, r: Float) { drawCircle(Color(0xFF12656F).copy(alpha = 0.22f), r, o + Offset(0f, 5 * k.d), style = k.flat(13f)); drawCircle(Color.White, r, o, style = k.flat(12f)); for (i in 0 until 12) if (i % 2 == 0) bow(o, r, i * 30.0, 30.0, Hue.lath, k.flat(12f)); drawCircle(Color.White.copy(alpha = 0.45f), r + 2.6f * k.d, o, style = k.flat(1.8f)); drawCircle(Color.Black.copy(alpha = 0.16f), r - 5 * k.d, o, style = k.flat(1.6f)); drawCircle(Color(0xFF7D1E10).copy(alpha = 0.6f), r, o, style = k.flat(1f)) }
internal fun DrawScope.post(k: Kit28, at: Offset, name: String, away: Double, touched: Boolean) { drawCircle(Color.Black.copy(alpha = 0.22f), 12 * k.d, at + Offset(0f, 3 * k.d)); if (touched) drawCircle(Hue.goldLight, 14 * k.d, at); drawCircle(Color(0xFF5A3D26), 11 * k.d, at); drawCircle(Color(0xFFB98A58), 8.4f * k.d, at); drawCircle(Color(0xFF8A6238), 4.6f * k.d, at, style = k.flat(1.4f)); tag(k, name, at.toward(away, 28 * k.d), Hue.ink, 16f) }
