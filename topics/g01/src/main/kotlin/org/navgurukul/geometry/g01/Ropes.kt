package org.navgurukul.geometry.g01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.geo
import org.navgurukul.geometry.kit.geo.lineBar
import org.navgurukul.geometry.kit.geo.rememberGeo
import org.navgurukul.geometry.kit.rememberBuzz
import kotlin.math.min

/** The rope in the learner's hand: laid by one stroke, or by tapping two posts and then an end. */
@Stable
internal class Coil(private val runA: Glide, private val runB: Glide) {
    var laid by mutableStateOf<Laid?>(null); private set
    /** The post a stroke or a tap began at, and where the finger is: the rope hangs loose between them. */
    var from by mutableIntStateOf(-1); internal set
    var tip by mutableStateOf<Offset?>(null); internal set
    val a get() = runA.at; val b get() = runB.at; val busy get() = runA.busy || runB.busy
    fun lay(l: Laid?, quick: Boolean = false) { val was = laid; laid = l; if (l == null) { runA.set(0f); runB.set(0f); return }
        if (was == null || was.a != l.a || was.b != l.b) { runA.set(0f); runB.set(0f) }; val ms = if (quick) 240 else 420; runA.to(if (l.openA) 1f else 0f, ms); runB.to(if (l.openB) 1f else 0f, ms) }
    /** Runs out once more, from its posts to where it goes. */
    fun again(ms: Int, then: () -> Unit) { val l = laid ?: return; runA.set(0f); runB.set(0f); if (l.openA) runA.to(1f, ms, then); if (l.openB) runB.to(1f, ms) { if (!l.openA) then() }; if (!l.openA && !l.openB) then() }
    fun drop() { lay(null); from = -1; tip = null }
}
@Composable internal fun rememberCoil(vararg key: Any?): Coil { val a = rememberGlide(*key); val b = rememberGlide(*key); return remember(*key) { Coil(a, b) } }

/** A loose rope from a post to the finger: it sags, because nothing pulls it straight yet. */
private fun DrawScope.loose(a: Offset, b: Offset) { val d = density; val l = (b - a).getDistance(); if (l < 4) return; val m = (a + b) / 2f + Offset(0f, min(26 * d, l * 0.16f)); val p = shape { moveTo(a.x, a.y); quadraticTo(m.x, m.y, b.x, b.y) }
    drawPath(p, Salt.ropeDark, style = Stroke(6 * d, cap = StrokeCap.Round)); drawPath(p, Salt.rope, style = Stroke(3.8f * d, cap = StrokeCap.Round)); drawCircle(Salt.ropeDark, 5 * d, b) }

/**
 * Posts on the ground at [spots] (pixels), and one rope. A stroke that starts on a post and stops on a post is held at both ends;
 * past a post it shoots off, and comes back with the finger. [fixed]: a rope already lies there and only its ends can be pulled on.
 */
@Composable
internal fun RopeBoard(coil: Coil, spots: List<Offset>, box: Rect, name: (Int) -> Char, live: Boolean, fixed: Boolean = false, short: Boolean = false, what: Any = coil, says: (Int) -> String = { "Post ${name(it)}" }, onStart: () -> Unit = {}, onTapAt: (Offset) -> Boolean = { false }, onLaid: (Laid) -> Unit, over: DrawScope.(GeoSetter) -> Unit = {}, under: DrawScope.(GeoSetter) -> Unit = {}, posts: DrawScope.(GeoSetter) -> Unit) {
    val dp = LocalDensity.current.density; val set = rememberGeo(); val buzz = rememberBuzz(); val sounds = LocalSounds.current; val ps = spots.map { P((it.x / dp).toDouble(), -(it.y / dp).toDouble()) }; fun p(o: Offset) = P((o.x / dp).toDouble(), -(o.y / dp).toDouble())
    var stroke by remember { mutableStateOf<Sweep?>(null) }; var before by remember { mutableStateOf<Laid?>(null) }; var pulled by remember { mutableStateOf(false) }; var began by remember { mutableIntStateOf(-1) }; var downAt by remember { mutableStateOf(Offset.Zero) }
    fun near(o: Offset) = spots.indices.minBy { (spots[it] - o).getDistance() }.takeIf { (spots[it] - o).getDistance() <= 26 * dp }
    fun show(l: Laid?) { if (l != coil.laid) { if (l != null) { buzz(); if (l.openA && coil.laid?.openA != true || l.openB && coil.laid?.openB != true) sounds.pop() }; coil.lay(l, true) } }
    /** A tap on a post: the first post, then the second, then an end to let it run or stop. */
    fun touch(i: Int) { if (!live) return; val l = coil.laid; onStart(); when { l != null && (i == l.a || i == l.b) -> { val n = l.flipped(i == l.a); coil.lay(n); sounds.pop(); onLaid(n) }; fixed -> Unit; l == null && coil.from >= 0 && coil.from != i -> { val n = Laid(coil.from, i); coil.from = -1; coil.lay(n); buzz(); onLaid(n) }; l == null && coil.from == i -> coil.from = -1; else -> { coil.drop(); coil.from = i; sounds.pop() } } }
    Canvas(Modifier.fillMaxSize().testTag("rope").semantics { shows(what); contentDescription = coil.laid?.let { "The rope lies as ${it.name(name).said}" } ?: "No rope lies here yet" }.finger(
        onDown = { o -> pulled = false; began = coil.from; downAt = o; if (live) { if (fixed) { stroke = null; before = coil.laid } else { stroke = Sweep(ps, p(o)); before = coil.laid } }; live },
        onMove = { o, _ -> if (!live || !pulled && (o - downAt).getDistance() < 7 * dp) return@finger
            if (fixed) { val l = before; if (l != null) { val a = spots[l.a]; val b = spots[l.b]; val u = (b - a).unit(); val t = (o - a).dot(u); val wide = (b - a).getDistance(); val m = if (t > wide + 20 * dp) Laid(l.a, l.b, false, true) else if (t < -20 * dp) Laid(l.a, l.b, true, false) else l; if (m != coil.laid) { onStart(); show(m) }; pulled = true } }
            else { val s = stroke ?: return@finger; if (!pulled) { pulled = true; coil.drop(); onStart() }; val l = s.to(p(o)); coil.from = s.first; coil.tip = if (l == null && s.first >= 0) o else null; show(l) } },
        onUp = { o, tapped -> if (live) { if (tapped) { coil.tip = null; val i = near(o); if (pulled) { coil.lay(before); coil.from = began }; if (i != null) touch(i) else onTapAt(o) } else { coil.tip = null; if (!fixed) coil.from = -1; coil.laid?.let { coil.lay(it); onLaid(it) } } }; stroke = null })) {
        under(set); val l = coil.laid; if (l != null) rope(spots[l.a], spots[l.b], if (short) 0f else coil.a, if (short) 0f else coil.b, box).also { if (short) { val u = (spots[l.b] - spots[l.a]).unit(); if (l.openA) stub(spots[l.a], -u); if (l.openB) stub(spots[l.b], u) } }
        val t = coil.tip; if (l == null && t != null && coil.from >= 0) loose(spots[coil.from], t); if (l == null && coil.from >= 0) drawCircle(Salt.sun, 22 * dp, spots[coil.from], style = Stroke(4 * dp)); posts(set); over(set) }
    Here { if (live) for (i in spots.indices) if (!fixed || coil.laid?.let { i == it.a || i == it.b } == true) Hush(says(i) + (if (coil.from == i) ", rope starts here" else "") + (coil.laid?.let { l -> if (i == l.a) (if (l.openA) ", rope runs past it" else ", rope stops here") else if (i == l.b) (if (l.openB) ", rope runs past it" else ", rope stops here") else null } ?: ""), spots[i]) { touch(i) } } }
/** The start of a rope that will run on. */
private fun DrawScope.stub(at: Offset, u: Offset) { val d = density; head(at + u * (31 * d), u, Salt.ropeDark, 13 * d) }

// ------------------------------------------------------------------------------------------------ way 2: stop, or run past?

/** One thing to lay. [half]: a rope lies there already, and only needs its ends seen to. [bare]: nothing but a note says what is wanted. [fallen]: this post cannot be used, though the note names it. */
private class Lay(val say: String, what: Pair<Name, OnIt>, val done: String, val or: String? = null, val half: Boolean = false, val bare: Boolean = false, val fallen: Char? = null) { val want = what.first; val q = what.second }

/** Way 2: one stroke of a finger lays a rope, and where the finger stops or runs on gives it its name. Help fades: told step by step, half done, then only a note. Whoever knows the three ropes already starts with a ray whose second post has fallen: it must be laid by other posts. */
@Composable
internal fun StopOrRun(stage: Stage) { val r = stage.rng; fun two(s: Sort, a: Char, b: Char) = Name(s, a, b) to OnIt(listOf(Post('A', 0.0), Post('B', 1.5)), Name(s, a, b), false)
    val plan = remember { if (stage.depth >= 3) return@remember List(2) { Make.fallen(r) }.map { q -> Lay("Lay 'ray' AB. Post B has 'fallen', so use another one.", q.name to q, "", bare = true, fallen = 'B') } + notes(r); val three = { a: Char, b: Char, c: Char -> listOf(Post(a, 0.0), Post(b, 1.0), Post(c, 2.0)) }
        listOf(Lay("With a finger, draw from A to B and 'stop' there.", two(Sort.SEGMENT, 'A', 'B'), "It stops at both. That is a 'segment'.", "Or tap A, then B."), Lay("From A again, but now 'run past' B.", two(Sort.RAY, 'A', 'B'), "It never ends that way. That is a 'ray'.", "Or tap A, tap B, then tap B again."), Lay("Now start on 'B' and run past A.", two(Sort.RAY, 'B', 'A'), "The 'first' letter is where a ray starts.", "Or tap B, tap A, then tap A again."), Lay("Start 'before' A and run past B.", two(Sort.LINE, 'A', 'B'), "No end on either side. That is a 'line'.", "Or tap A and B, then each of them again."),
            Name(Sort.RAY, 'C', 'A').let { Lay("This rope should be ray CA: 'pull' one end on.", it to OnIt(three('A', 'K', 'C'), it, r.nextBoolean()), "It starts at C, and runs on past A.", "Or tap an end.", half = true) }) + notes(r) }
    var i by remember { mutableIntStateOf(0) }
    if (i < plan.size) androidx.compose.runtime.key(i) { LayOne(stage, plan[i], 3 + i) { i++ } } else OtherPosts(stage) }
/** Three notes, one of each kind, the ray read against the way the posts are lettered. */
private fun notes(r: kotlin.random.Random): List<Lay> = listOf(Sort.RAY, Sort.SEGMENT, Sort.LINE).map { s -> val ls = "DEKMPRT".toList().shuffled(r).take(4); val ps = ls.mapIndexed { i, c -> Post(c, i.toDouble()) }; val n = if (s == Sort.RAY) Name(s, ls[2], ls[1]) else if (s == Sort.SEGMENT) Name(s, ls[3], ls[1]) else Name(s, ls[1], ls[2]); Lay("", n to OnIt(ps, n, r.nextBoolean()), "", bare = true) }.let { listOf(it[0]) + listOf(it[1], it[2]).shuffled(r) }

/** Where posts in a row go on the ground: at least 76dp apart if there is room, with room to run past the last. */
private fun ground(size: Size, dp: Float, q: OnIt, deg: Double): Fit { val far = q.posts.maxOf { it.t }; return Fit.of(q.posts.map { it.p }, Rect(Offset.Zero, size), 52 * dp, deg, min(150f, 280f / far.toFloat().coerceAtLeast(1f)).coerceAtLeast(80f) * dp) }

@Composable
private fun LayOne(stage: Stage, l: Lay, look: Int, onNext: () -> Unit) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val coil = rememberCoil(); val deg = remember { slant(stage.pose(), stage.rng, if (l.want.sort == Sort.RAY) l.q.left != (l.q.t(l.want.b) < l.q.t(l.want.a)) else null) }; val q = l.q; val names = q.posts.map { it.name }.filter { it != l.fallen }; var said by remember { mutableStateOf<Name?>(null) }; var fix by remember { mutableStateOf(false) }
    var miss by remember { mutableIntStateOf(0) }; LaunchedEffect(Unit) { stage.asked(); if (l.half) coil.lay(Laid(names.indexOf(l.want.b), names.indexOf(l.want.a))) }
    val right = said?.let { q.same(it) } == true; val now = coil.laid?.name { names[it] }
    fun laid(n: Laid) { if (l.bare || right) return; val m = n.name { names[it] }; if (l.half && m.sort == Sort.SEGMENT) { said = null; return }; said = m; // A rope between the right posts that does not run on yet is on its way, not a miss.
        if (q.same(m)) sounds.good() else if (m.letters.toSet() != l.want.letters.toSet() || m.sort > l.want.sort || m.sort == Sort.RAY && l.want.sort == Sort.RAY) miss++ }
    fun give() { val m = now ?: return; val ok = q.same(m); said = m; if (!fix) { val g = if (ok) q.answer else text(q.under(m)).let { if (it == q.answer) m.said else it }
        stage.answered(q, g, correct = ok, look = rowLook(deg), stage = if (l.fallen != null) 3 else 2) }; if (ok) sounds.good() else { fix = true; miss++; sounds.pop() } }
    val m = said; val w = l.want; val say = when { right && l.fallen != null -> "Yes. ${m?.said?.replaceFirstChar { it.uppercase() }} is the 'same' ray: it starts at A and runs past B."; right && l.bare -> "Yes. " + when (w.sort) { Sort.RAY -> "Ray ${w.letters} 'starts' at ${w.a} and runs past ${w.b}."; Sort.SEGMENT -> "Segment ${w.letters} stops at 'both'."; Sort.LINE -> "Line ${w.letters} runs on 'both ways'." }; right -> l.done; m == null -> if (l.bare && l.fallen == null) "Lay '${w.sort.word}' ${w.letters}." else l.say; else -> q.unlike(m) }
    val more = if (right || m != null) null else l.or
    Place(say, more, pad = { Sign(if (l.bare || l.half) w else now ?: m); if (right) Go("Next", !coil.busy) { onNext() } else Bar { if (l.bare) Go("There it lies", now != null && now != m) { give() } else Go("Next", false) {}
        // A tap on a post of a rope that lies there only ties or frees that end, so whoever taps needs a way to begin anew.
        if (miss > 0 && !l.half) Tag("Take it off", enabled = now != null) { coil.drop(); said = null; sounds.pop() } } }) { size -> val fit = remember(size) { ground(size, dp, q, deg) }; val all = remember(fit) { q.posts.map { fit.at(it.p) } }; val spots = remember(fit) { q.posts.filter { it.name != l.fallen }.map { fit.at(it.p) } }; val box = Rect(Offset.Zero, size).deflate(10 * dp); val fair = remember(fit) { Fair(size, all[0], (all[1] - all[0]).unit(), dp, look) }
        // Someone who has missed twice sees where the rope would lie, pale, under the posts.
        fun ghost(d: DrawScope) { val a = fit.at(q.t(w.a), 0.0); val b = fit.at(q.t(w.b), 0.0); with(d) { rope(a, b, if (w.sort == Sort.LINE) 1f else 0f, if (w.sort != Sort.SEGMENT) 1f else 0f, box, 15 * dp, 9 * dp, Salt.sweet, Salt.sweet, Salt.sweetWash, 0.32f) } }
        RopeBoard(coil, spots, box, { names[it] }, !right, fixed = l.half, what = q, onStart = { said = null }, onLaid = ::laid, under = { fair(fair); if (miss >= 2 && !right) ghost(this) }) { set -> val laid = coil.laid; if (right && laid != null) { val a = spots[laid.a]; val b = spots[laid.b]; val u = (b - a).unit(); flags(if (laid.openA) a - u * (toEdge(a, -u, box) - 12 * dp) else a, if (laid.openB) b + u * (toEdge(b, u, box) - 12 * dp) else b, if (coil.busy) 0.5f + 0.5f * maxOf(coil.a, coil.b) else 1f, all) }
            q.posts.forEachIndexed { i, o -> if (o.name == l.fallen) { fallen(set, all[i], o.name); return@forEachIndexed }; val on = right && (o.name in w.letters || o.name in q.on()); peg(set, all[i], "${o.name}", 15 * dp, if (o.name == w.a && !l.bare) Salt.red else if (o.name == w.b && !l.bare) Salt.blue else Salt.post, ring = if (on) Salt.sweet else null) } } } }
/** A post that has fallen: the hole it stood in, and the post beside it. Its letter stays, for the place is still there. */
private fun DrawScope.fallen(set: GeoSetter, at: Offset, name: Char) { val d = density; val u = ray(38.0); drawLine(Salt.shade, at + u.left * (-27 * d) - u * (15 * d) + Offset(2 * d, 4 * d), at + u.left * (-27 * d) + u * (21 * d) + Offset(2 * d, 4 * d), 11 * d, StrokeCap.Round); drawLine(Salt.postDark, at + u.left * (-27 * d) - u * (15 * d), at + u.left * (-27 * d) + u * (21 * d), 11 * d, StrokeCap.Round); drawLine(Salt.post, at + u.left * (-27 * d) - u * (13 * d), at + u.left * (-27 * d) + u * (19 * d), 6 * d, StrokeCap.Round)
    drawCircle(Color(0xFFE9E2D4), 15 * d, at); drawCircle(Salt.post, 15 * d, at, style = Stroke(2.2f * d, pathEffect = dash(5 * d, 4 * d))); geo(set, "$name", at, display((17 / fontScale).sp, Salt.soft)) }

/** The last beat: the same line laid by other posts. Its names pile up; the line stays one. */
@Composable
private fun OtherPosts(stage: Stage) { val dp = LocalDensity.current.density; val sounds = LocalSounds.current; val coil = rememberCoil(); val deg = remember { slant(stage.pose(), stage.rng) }; val names = listOf('Q', 'A', 'R', 'B'); val found = remember { mutableStateListOf(Name(Sort.LINE, 'A', 'B')) }; var note by remember { mutableStateOf<String?>(null) }; val q = remember { OnIt(names.mapIndexed { i, c -> Post(c, i.toDouble()) }, found[0], false) }
    fun laid(l: Laid) { val n = l.name { names[it] }; note = when { n.sort != Sort.LINE -> "That is ${n.said}. A line runs on 'both ways'."; found.any { it.letters.toSet() == n.letters.toSet() } -> "You have taken ${n.a} and ${n.b}. Take another 'two' posts."; else -> { found += n; sounds.good(); "Line ${n.letters} lies right on it. The 'same' line." } } }
    val done = found.size >= 3
    Place(if (done) "One 'line', many names: any two of its posts will do." else note ?: "This is line AB: lay the 'same' line by other posts.", if (done || note != null) null else "Run past both.", pad = { Bar(gap = 16.dp) { for (n in found) Sign(n, word = false) }; Go("Keep this", done && !coil.busy) { stage.done(Keepsake("A 'segment' stops at both posts, a 'ray' at its first letter, a 'line' nowhere.", lineBar("AB"), "Line AB is also line ${found[1].letters}.")) } }) { size -> val fit = remember(size) { ground(size, dp, q, deg) }; val spots = q.posts.map { fit.at(it.p) }; val box = Rect(Offset.Zero, size).deflate(10 * dp); val fair = remember(fit) { Fair(size, spots[0], (spots[1] - spots[0]).unit(), dp, 21) }
        RopeBoard(coil, spots, box, { names[it] }, true, onLaid = ::laid, under = { fair(fair); val u = (spots[3] - spots[0]).unit(); val a = spots[1] - u * toEdge(spots[1], -u, box); val b = spots[1] + u * toEdge(spots[1], u, box); drawLine(Salt.sweet.copy(alpha = 0.35f), a, b, 15 * dp, StrokeCap.Round) }) { set -> val l = coil.laid; if (done && l != null) { val u = (spots[l.b] - spots[l.a]).unit(); val a = spots[l.a]; val b = spots[l.b]; flags(a - u * (toEdge(a, -u, box) - 12 * dp), b + u * (toEdge(b, u, box) - 12 * dp), 1f, spots) }; names.forEachIndexed { i, c -> peg(set, spots[i], "$c", 15 * dp, Salt.post) } } } }
