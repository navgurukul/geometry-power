package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.bar
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rayBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.sans
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/** A fresh question on which the wrong rule [bug] and the true one give different answers. */
internal fun check(bug: String, r: Random, w: World): Problem { fun make(): Problem = when (bug) { Bug.INK -> Make.onIt(r, if (r.nextBoolean()) Sort.LINE else Sort.RAY, 5, 0); Bug.EITHER, Bug.BOTH -> Make.onIt(r, Sort.RAY, 5, 0); Bug.NEW_NAME -> Make.sameRope(r, 3, rays = false, mixed = false); Bug.LEVEL -> Make.straight(r, true, n = 4); Bug.LOOKS -> Make.whoOut(r, r.nextInt(2, 4), 5); Bug.END_MARK -> Make.cutTape(r, w); else -> Make.fence(r, w) }
    lateinit var p: Problem; repeat(60) { p = make(); p.bugAnswers[bug]?.let { if (it != p.answer) return p } }; return p }

/** What stays when a wrong rule is gone. */
private fun kept(bug: String) = when (bug) {
    Bug.INK -> Keepsake("The ink stops. The 'line' runs on.", lineBar("AB"), "Far past B the pole was still hidden behind A.")
    Bug.EITHER -> Keepsake("A ray starts at its 'first' letter.", rayBar("BA"), "Water that ran from B through A never came to P.")
    Bug.BOTH -> Keepsake("A ray has 'one' end. It cannot be pulled back past it.", rayBar("BA"), "The knot at B held.")
    Bug.NEW_NAME -> Keepsake("Any two points of a line can name it. It stays 'one' line.", "${lineBar("AB")} = ${lineBar("BA")}", "Three ropes lay one on the other.")
    Bug.LEVEL -> Keepsake("'Straight' does not mean level. Turn it: it stays straight.", "", "You turned the sheet. The track did not change.")
    Bug.LOOKS -> Keepsake("To see if points are in a row, look 'along' it.", "", "From above the bead's gap hardly showed.")
    Bug.END_MARK -> Keepsake("Length is the steps 'between' two marks.", bar("AB"), "Slid back to 0, the end mark was the length.")
    else -> Keepsake("The first post costs 'no' step: gaps are one fewer than posts.", "posts − 1 = gaps", "You walked from the first post to the last.") }

@Composable
internal fun Mend(stage: Stage, bug: String) { var seen by remember { mutableStateOf(false) }; val q = remember { check(bug, stage.rng, stage.world) }; val next = { seen = true }
    if (seen) AskOne(stage, q, "Keep this") { stage.done(kept(bug)) } else when (bug) { Bug.INK -> { val who = rememberPal(stage); val deg = remember { slant(stage.pose(), stage.rng) }; Far(stage, who, deg, false, "The ink stops at B, and ${who.name} is far past it. Can you still 'hide' ${who.her} pole?", next) }
        Bug.EITHER -> Gate(stage, next); Bug.BOTH -> Knot(stage, next); Bug.NEW_NAME -> Cover(stage, next); Bug.LEVEL -> Turn(stage, next); Bug.LOOKS -> Raise(stage, next); Bug.END_MARK -> Back(stage, next); else -> Steps(stage, next) } }

/** Five posts in a row, Q A R B P, and where they go on the screen. */
private class Five(size: Size, deg: Double, dp: Float) { val at = listOf(-1.0, 0.0, 0.5, 1.0, 2.0); val fit = Fit.of(at.map { P(it, 0.0) }, Rect(Offset.Zero, size), 46 * dp, deg, 150 * dp); val spots = at.map { fit.at(it, 0.0) }; val box = Rect(Offset.Zero, size).deflate(10 * dp); companion object { const val N = "QARBP" } }

/** `start-either`: ray BA is a channel. Water let in at a post runs the way the finger pushes it, and on. What stays dry was never on the ray. */
@Composable
private fun Gate(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val set = rememberGeo(); val deg = remember { slant(stage.pose(), stage.rng) }; var from by remember { mutableIntStateOf(-1) }; var way by remember { mutableIntStateOf(0) }; val run = rememberGlide(); var push by remember { mutableFloatStateOf(0f) }; var over by remember { mutableStateOf(false) }
    val right = over && from == 3 && way < 0; val ls = Five.N
    fun open(i: Int, w: Int) { if (right) return; from = i; way = w; over = false; sounds.pop(); run.to(1f, 1300) { over = true; if (i == 3 && w < 0) sounds.good() } }
    val wrong = over && !right
    Place(when { right -> "Ray BA: from B, through A, and on. P stays 'dry'."; wrong && from == 1 && way > 0 -> "Water from A makes ray 'AB'. Ray BA starts at its first letter."; wrong && from == 3 -> "It starts at B, but runs away from A. Push it 'towards A'."; wrong -> "That water starts at ${ls[from]}. Ray BA starts at its 'first' letter."; run.busy || way != 0 -> "The water runs, and runs on."; else -> "Fill 'ray BA' with water: let it in at one post, and push it along." }, if (way == 0 && !right) "Drag from a post, or tap it." else null, pad = { Sign(Name(Sort.RAY, 'B', 'A')); Go("Next", right) { onNext() } }) { size -> val f = remember(size) { Five(size, deg, dp) }; val u = f.fit.along; val a = f.spots[0] - u * toEdge(f.spots[0], -u, f.box); val b = f.spots[4] + u * toEdge(f.spots[4], u, f.box)
        fun near(o: Offset) = f.spots.indices.minBy { (f.spots[it] - o).getDistance() }.takeIf { (f.spots[it] - o).getDistance() < 34 * dp }
        fun tap(i: Int) = open(i, if (i == 0) 1 else if (i == 3 || i == 4) -1 else 1)
        Canvas(Modifier.fillMaxSize().testTag("channel").semantics { contentDescription = "A dry channel through the posts Q, A, R, B, P" + if (over) ". Water runs from ${ls[from]}" else "" }.finger(onDown = { o -> val i = near(o); push = 0f; if (i != null && !right && !run.busy) { from = i; way = 0; over = false; run.set(0f); true } else false }, onMove = { _, by -> push += by.dot(u) }, onUp = { _, tapped -> if (from >= 0) { if (tapped || abs(push) < 16 * dp) tap(from) else open(from, if (push > 0) 1 else -1) } })) {
            drawLine(Color(0xFFCDBFA6), a, b, 23 * dp, StrokeCap.Round); drawLine(Color(0xFFA8967A), a, b, 17 * dp, StrokeCap.Round); drawLine(Color(0xFFBFAF93), a, b, 11 * dp, StrokeCap.Round)
            if (from >= 0) { val s = f.spots[from]; val end = if (way == 0) s + u * push.coerceIn(-(s - a).getDistance(), (b - s).getDistance()) else mix(s, if (way > 0) b else a, run.at); drawLine(Salt.sweet, s, end, 15 * dp, StrokeCap.Round); drawLine(Color(0xFF7FD0D0), s + u.left * (2.5f * dp), end + u.left * (2.5f * dp), 3 * dp, StrokeCap.Round); if (way != 0 && run.at > 0.9f) head(end, u * way.toFloat(), Salt.sweetDark, 15 * dp) }
            f.spots.forEachIndexed { i, o -> val wet = from >= 0 && way != 0 && (i - from) * way >= 0 && ((o - f.spots[from]).getDistance() <= (if (way > 0) (b - f.spots[from]) else (a - f.spots[from])).getDistance() * run.at + 1); val side = u.left * (if (u.left.y > 0) -30 * dp else 30 * dp); drawCircle(if (wet) Salt.sweet else Color(0xFF8F8069), 5 * dp, o); peg(set, o + side, "${ls[i]}", 14 * dp, if (i == 3) Salt.blue else if (i == 1) Salt.red else Salt.post, ring = if (wet) Salt.sweet else null, tick = if (right && i !in listOf(1, 3)) i < 3 else null) } }
        Here { if (!right) f.spots.forEachIndexed { i, o -> Hush("Let water in at ${ls[i]}", o, enabled = !run.busy) { tap(i) } } } } }

/** `both-ways`: the rope is knotted at B and free on the far side of A. Pull it back past the knot: it gives a little, and springs home. */
@Composable
private fun Knot(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val deg = remember { slant(stage.pose(), stage.rng) }; val give = rememberGlide(); var pulls by remember { mutableIntStateOf(0) }; var loose by remember { mutableStateOf(false) }; val run = rememberGlide(); var raw by remember { mutableFloatStateOf(0f) }
    fun tug() { pulls++; buzz(); sounds.thud(); give.bounce(0f) }; fun untie() { loose = true; sounds.pop(); run.to(1f, 900) { sounds.good() } }
    val name = Name(if (loose) Sort.LINE else Sort.RAY, 'B', 'A')
    Place(when { loose -> "Without its end it runs both ways, through P too: now it is 'line' BA."; pulls >= 2 -> "The knot holds. A 'ray' has one end, so P is 'not' on ray BA."; pulls == 1 -> "It springs back! Pull once more."; else -> "Ray BA is tied at B. 'Pull' its end to P." }, null, pad = { Sign(name); if (loose) Go("Next", !run.busy) { onNext() } else Bar { Tag("Pull it") { give.set(1f); tug() }; Tag("Untie the knot", enabled = pulls >= 2) { untie() } } }) { size -> val f = remember(size) { Five(size, deg, dp) }; val u = f.fit.along; val b = f.spots[3]; val a = f.spots[1]
        Canvas(Modifier.fillMaxSize().testTag("knot").semantics { contentDescription = "${name.said}, tied ${if (loose) "nowhere" else "at B"}" }.finger(onDown = { o -> raw = 0f; !loose && (o - b).getDistance() < 60 * dp }, onMove = { _, by -> raw += by.dot(u); val r = (raw / (70 * dp)).coerceAtLeast(0f); give.set(1.35f * r / (1 + r)) }, onUp = { _, _ -> if (raw > 14 * dp) tug() else give.bounce(0f) })) {
            val back = b + u * (30 * dp * give.at); val e = run.at; val far = a - u * toEdge(a, -u, f.box); cord(far - u * (-8 * dp), back, 8 * dp); head(far, -u, Salt.ropeDark, 17 * dp); if (loose) { val o = b + u * (toEdge(b, u, f.box) * e); cord(b, o - u * (8 * dp * e), 8 * dp); head(o, u, Salt.ropeDark, 17 * dp * min(1f, e * 2)) }
            f.spots.forEachIndexed { i, o -> peg(set, o, "${Five.N[i]}", 14 * dp, if (i == 3) Salt.blue else if (i == 1) Salt.red else Salt.post, ring = if (i == 4 && loose && e > 0.8f) Salt.sweet else null, tick = if (i == 4 && pulls >= 2) loose && e > 0.8f else null) }
            if (!loose) { knot(b, 18 * dp); if (give.at > 0.05f) { val p = back + u * (6 * dp); drawLine(Salt.ropeDark, b + u * (20 * dp), p + u * (14 * dp), 5 * dp, StrokeCap.Round); drawCircle(Salt.rope, 7 * dp, p + u * (18 * dp)); drawCircle(Salt.ropeDark, 7 * dp, p + u * (18 * dp), style = Stroke(2 * dp)) } else { drawCircle(Salt.rope, 7 * dp, b + u * (25 * dp)); drawCircle(Salt.ropeDark, 7 * dp, b + u * (25 * dp), style = Stroke(2 * dp)); head(b + u * (52 * dp), u, Salt.redDark, 11 * dp) } } } } }

/** `new-name`: three ropes with three names lie beside the row. Each is pushed on to its own posts, and all come to lie in one place. */
@Composable
private fun Cover(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val deg = remember { slant(stage.pose(), stage.rng, false).let { ((it + 180) % 360 - 180).coerceIn(-24.0, 24.0) } }; val names = listOf("AB", "BA", "AR"); val g = listOf(rememberGlide(start = 1f), rememberGlide(start = 1f), rememberGlide(start = 1f)); var held by remember { mutableIntStateOf(-1) }; var on by remember { mutableStateOf(setOf<Int>()) }
    fun home(i: Int) { if (i in on) return; g[i].bounce(0f) { on = on + i; sounds.thud(); buzz(); if (on.size == 3) sounds.good() } }
    val left = 3 - on.size
    Place(when (left) { 3 -> "Three names, three ropes. Push each on to 'its two posts'."; 0 -> "Three names, but only 'one' line lies there."; 2 -> "That one lies through both. Now the next."; else -> "It covers the first one 'exactly'. And the last?" }, if (left == 3) "Drag a rope, or tap it." else null, pad = { Go("Next", left == 0) { onNext() } }) { size -> val f = remember(size) { Fit.of(listOf(P(-1, 0), P(2, 0)), Rect(Offset.Zero, size), 46 * dp, deg, 92 * dp) }; val u = f.along; val dn = u.left.let { if (it.y < 0) -it else it }; val box = Rect(Offset.Zero, size).deflate(12 * dp); val mid = f.at(0.5, 0.0) - dn * min(size.height * 0.22f, 92 * dp); val gap = min(62 * dp, size.height * 0.17f); fun lane(i: Int) = mid + dn * (gap * (i + 1.05f) * g[i].at)
        fun pick(o: Offset) = (0..2).filter { it !in on }.minByOrNull { abs((o - lane(it)).dot(dn)) }?.takeIf { abs((o - lane(it)).dot(dn)) < 28 * dp }
        Canvas(Modifier.fillMaxSize().testTag("cover").semantics { contentDescription = "Ropes in place: ${on.size} of 3" }.finger(onDown = { o -> held = pick(o) ?: -1; if (held >= 0) g[held].set(g[held].at); held >= 0 }, onMove = { _, by -> if (held >= 0) g[held].set((g[held].at + by.dot(dn) / (gap * (held + 1.05f))).coerceIn(0f, 1.2f)) }, onUp = { _, tapped -> val i = held; held = -1; if (i >= 0) { if (tapped || g[i].at < 0.45f) home(i) else g[i].bounce(1f) } })) {
            val post = listOf('A' to 0.0, 'B' to 1.0, 'R' to 0.45, 'Q' to -0.8).map { it.first to mid + u * ((it.second - 0.5) * f.k) }; for (i in listOf(0, 1, 2)) { val c = lane(i); val p = c - u * toEdge(c, -u, box); val q = c + u * toEdge(c, u, box); val w = (14 - 4 * i) * dp; val col = INKS[i]; if (g[i].at > 0.02f) for (n in names[i]) { val o = post.first { it.first == n }.second; thin(o, o + dn * (c - mid).dot(dn), col, 1.6f * dp, true, 0.6f) }; val h = 9 * dp + w * 1.1f; val s = u * (h * 0.8f); drawLine(Color.White, p + s, q - s, w + 2 * dp); drawLine(col, p + s, q - s, w); head(p, -u, col, h); head(q, u, col, h) }
            for ((n, o) in post) peg(set, o, "$n", 14 * dp, ring = if (held >= 0 && n in names[held]) INKS[held] else null)
            for (i in 0..2) { val c = lane(i); val e = 1 - g[i].at.coerceIn(0f, 1f); val at = mix(c + u * min(box.width * 0.33f, toEdge(c, u, box) - 62 * dp), Offset(size.width * (0.25f + 0.25f * i), size.height - 26 * dp), e); plate(set, lineBar(names[i]), at, 21f, INKS[i], Color.White) } }
        Here { for (i in 0..2) if (i !in on) Hush("Rope ${names[i]}", lane(i) - u * (box.width * 0.3f)) { home(i) } } } }

/** `level-only`: turn the sheet until the slanted track lies level. It did not change. A bent one that lay level stays bent. */
@Composable
private fun Turn(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val lies = remember { listOf(34.0, 52.0, 118.0, 146.0).random(stage.rng) }; var turn by remember { mutableDoubleStateOf(0.0) }; var flat by remember { mutableStateOf(false) }; val pull = rememberGlide(); var moved by remember { mutableDoubleStateOf(0.0) }
    fun off() = ((lies + turn + 90) % 180 + 180) % 180 - 90
    fun by(d: Double) { if (flat) return; val was = off(); turn += d; moved += abs(d); val now = off(); if (abs(now) < 1.5 || was * now < 0 && abs(was - now) < 40) { turn -= now; flat = true; buzz(); sounds.thud(); pull.to(1f, 1200) { sounds.good() } } }
    Place(when { flat && !pull.busy -> "Track A was 'straight' all along. Track B lay level, and yet it 'bends'."; flat -> "Now pull a thread tight along each."; moved > 10 -> "Go on, until track A lies 'level'."; else -> "Track A slants. 'Turn' the sheet until it lies level." }, null, pad = { if (flat) Go("Next", !pull.busy) { onNext() } else Bar(gap = 40.dp) { Round("Turn the sheet anticlockwise", true) { by(off().let { if (it < 0 && it > -11) -it else 10.0 }) }; Round("Turn the sheet clockwise", false) { by(off().let { if (it > 0 && it < 11) -it else -10.0 }) } } }) { size -> val c = Offset(size.width / 2, size.height / 2); val r = min(size.width, size.height) / 2 - 8 * dp
        Canvas(Modifier.fillMaxSize().testTag("turn").semantics { shows(turn); contentDescription = "A round sheet with two tracks. A slants, B lies level but bends." }.finger(onDown = { !flat }, onMove = { p, b -> val a = p - b - c; val e = p - c; if (a.getDistance() > 14 * dp && e.getDistance() > 14 * dp) by(((dir(e) - dir(a) + 540) % 360) - 180) })) {
            drawCircle(Salt.shade.copy(alpha = 0.2f), r, c + Offset(2 * dp, 6 * dp)); drawCircle(Salt.sheet, r, c); drawCircle(Salt.sheetEdge, r, c, style = Stroke(2 * dp)); for (i in 0 until 24) { val u = ray(turn + i * 15); drawLine(Salt.sheetEdge, c + u * (r - 9 * dp), c + u * (r - 3 * dp), 2 * dp, StrokeCap.Round) }
            fun trackAt(deg: Double, up: Float, bulge: Double, n: String) { val u = ray(deg + turn); val m = c + ray(90 + turn) * (r * up); val h = r * 0.48f; val a = m - u * h; val b = m + u * h; val o = (bulge * 2 * h).toFloat(); for (s in listOf(-1f, 1f)) { val k = u.left * (s * 4 * dp); val q = m + u.left * (o * 2) + k; val path = shape { moveTo(a.x + k.x, a.y + k.y); quadraticTo(q.x, q.y, b.x + k.x, b.y + k.y) }; drawPath(path, Color(0xFF8A7F6C), style = Stroke(3.4f * dp, cap = StrokeCap.Round)) }
                if (pull.at > 0) { val e = mix(a, b, pull.at); drawLine(Salt.red, a, e, 3 * dp, StrokeCap.Round); drawCircle(Salt.red, 4.5f * dp, a); drawCircle(Salt.red, 4.5f * dp, e) }; peg(set, a - u * (16 * dp), n, 12 * dp, if (n == "A") Salt.sun else Salt.post, if (n == "A") Salt.ink else Color.White) }
            trackAt(lies, 0.28f, 0.0, "A"); trackAt(0.0, -0.52f, -0.09, "B") } } }

/** `looks-in-row`: from low down a bead sticks out plainly. Raise the eye, and the gap seems to go, though nothing moved. */
@Composable
private fun Raise(stage: Stage, onNext: () -> Unit) { val p = remember { Make.whoOut(stage.rng, 2, 5) }; val deg = remember { slant(stage.pose(), stage.rng) }; var high by remember { mutableFloatStateOf(0f) }; var up by remember { mutableStateOf(false) }; var again by remember { mutableStateOf(false) }; if (high > 0.95f) up = true; if (up && high < 0.1f) again = true; val c = p.letter(p.who)
    Place(when { again -> "$c never moved. It only 'looks' in a row from above."; up -> "From up here it 'looks' in a row! Now go back down."; else -> "You look 'along' the row, and $c sticks out. Now raise your eye." }, null, Land.TABLE, pad = { Slide("eye", "Raise your eye", 1 - high, thumb = { eye(it, Offset(0f, -1f), 11.dp.toPx()) }) { high = 1 - it }; Go("Next", again) { onNext() } }) { size -> Beads(p.at, p.at.indices.map { p.off(it) }, deg, 1 - high, size, out = if (again) p.who else null, letters = p::letter) } }

/** `end-mark`: slide the thing along the tape. Its ends change together, its length does not, and at 0 the end mark tells it. */
@Composable
private fun Back(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val set = rememberGeo(); val p = remember { val a = stage.rng.nextInt(3, 7); CutTape(a, stage.rng.nextInt(3, 6), 1, Tape.entries.filter { !it.road }.random(stage.rng)) }; val deg = remember { slant(stage.pose(), stage.rng, false).let { ((it + 180) % 360 - 180).coerceIn(-50.0, 50.0) } }; var at by remember { mutableDoubleStateOf(p.from.toDouble()) }; var done by remember { mutableStateOf(false) }; val hop = rememberGlide(); var was by remember { mutableIntStateOf(p.from) }
    fun put(x: Double) { if (done) return; at = x.coerceIn(0.0, p.from + 1.0); val n = at.roundToInt(); if (n != was) { was = n; sounds.pop() } }
    fun rest() { if (done) return; at = at.roundToInt().toDouble(); if (at == 0.0) { done = true; buzz(); hop.to(1f, 1100) { sounds.good() } } }
    val s = at.roundToInt(); val e = s + p.len; val u = p.what.unit; val thing = p.what.thing
    Place(if (done) "From 0, the end mark tells its length: ${p.len} $u. It was so 'all the time'." else if (s == p.from && at == p.from.toDouble()) "The $thing ends at $e, but it starts at $s. 'Slide' it back to\u00a00." else "From $s to $e. Both ends move 'together'.", null, pad = { if (done) Go("Next", !hop.busy) { onNext() } else Way("Slide it one $u back", (deg + 180) % 360) { put(at.roundToInt() - 1.0); rest() } }) { size -> val f = remember(size) { Fit.of(listOf(P(-0.6, 0.0), P(p.to + 1.4, 0.0)), Rect(Offset.Zero, size), 24 * dp, deg, 40 * dp) }
        Canvas(Modifier.fillMaxSize().testTag("slip").semantics { shows(f); contentDescription = "The $thing lies from $s to $e on the tape" }.finger(onDown = { !done }, onMove = { _, by -> put(at + by.dot(f.along) / f.k) }, onUp = { _, _ -> rest() })) { tape(set, p, f, if (done) hop.at else 0f, at - p.from, whole = true) } } }

/** `counts-posts`: walk the fence. Standing at the first post, nothing has been walked yet. */
@Composable
private fun Steps(stage: Stage, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val set = rememberGeo(); val n = remember { stage.rng.nextInt(4, 7) }; val gap = remember { stage.rng.nextInt(2, 6) }; val deg = remember { slant(stage.pose(), stage.rng) }; val at = rememberGlide(); var reach by remember { mutableIntStateOf(0) }; var steps by remember { mutableFloatStateOf(0f) }; val end = n - 1
    fun put(x: Float) { val v = x.coerceIn(0f, end.toFloat()); steps += abs(v - at.at); at.set(v); val r = (v + 0.04f).toInt(); if (r > reach) { reach = r; sounds.pop(); if (r == end) sounds.good() } }
    fun step() { if (at.busy) return; val to = min(end, at.at.toInt() + 1); at.to(to.toFloat(), 500) { put(to.toFloat()) } }
    val all = reach == end; val posts = reach + 1; val rest = !at.busy && (at.at - at.at.roundToInt()).let { abs(it) < 0.05f }
    Place(when { all -> "$n posts, but only $end 'gaps': $end × $gap m = ${end * gap} m."; reach == 0 && at.at < 0.1f -> "You are at the 'first' post, and have walked 0 m."; else -> "$posts posts, $reach ${if (reach == 1) "gap" else "gaps"}: ${reach * gap} m walked." }, if (reach == 0 && at.at < 0.1f) "Now walk: drag along the fence." else null, pad = { if (all) Go("Next", rest) { onNext() } else Go("One step") { step() } }) { size -> val f = remember(size) { Fit.of(listOf(P(0, 0), P(end, 0)), Rect(Offset.Zero, size), 48 * dp, deg, 96 * dp) }; val u = f.along; val up = u.left.let { if (it.y > 0) -it else it }
        Canvas(Modifier.fillMaxSize().testTag("walk").semantics { shows(f); contentDescription = "$n posts, $gap metres apart. You are at post $posts" }.finger(onDown = { !at.busy && !all }, onMove = { _, by -> if (!all) put(at.at + by.dot(u) / f.k) })) {
            thin(f.at(0.0, 0.0), f.at(end.toDouble(), 0.0), Salt.rope, 4 * dp)
            for (i in 0 until end) { val e = (max(at.at, reach.toFloat()) - i).coerceIn(0f, 1f); val a = f.at(i.toDouble(), 0.0) + up * (13 * dp); val b = f.at(i + 1.0, 0.0) + up * (13 * dp); if (e > 0) { val c = mix(a, b, e / 2) + up * (22 * dp * e); val t = mix(a, b, e); drawPath(shape { moveTo(a.x, a.y); quadraticTo(c.x, c.y, t.x, t.y) }, Salt.red, style = Stroke(3 * dp, cap = StrokeCap.Round)) }; if (e >= 1f) geo(set, "${i + 1}", mix(a, b, 0.5f) + up * (24 * dp), sans((16 / fontScale).sp, Salt.redDark, FontWeight.Bold)) }
            for (i in 0..end) { val o = f.at(i.toDouble(), 0.0); peg(set, o, "", 9 * dp, if (i <= reach) Salt.sun else Salt.post); if (i <= reach) geo(set, "${i + 1}", o - up * (24 * dp), sans((16 / fontScale).sp, Salt.sunDark, FontWeight.Bold)) }
            walker(f.at(at.at.toDouble(), 0.0) + (if (all) u * (20 * dp) else Offset.Zero), u, steps * 2, k = 10 * dp) } } }
