package org.navgurukul.geometry.g32

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Scene3
import kotlin.math.min
import kotlin.random.Random

private enum class Now { BET, CUT, LAY, FLAT, PAIR, TELL, AGAIN, SEVEN }
internal val SPLASH = Color(0xFFFFC02E); internal val MATE = Color(0xFF35C5AE)
/** [PICKED], for a dark ground. */
private val PALE_PICK = Color(0xFFC3A6FF)

/** How a solid stands before us, for the app: what its drawn corners look like. */
internal fun lookOf(v: Scene3, ps: List<V3>) = Look.of(org.navgurukul.geometry.core.geo.hull(ps.map(v::flat), 1e-6))

/** A taped carton, a finger for a knife: how many edges must go before it lies flat? */
@Composable internal fun CutWay(stage: Stage) { val deep = stage.depth >= 3; val rng = stage.rng; val scene = remember { stage.scene() }; val goods = remember { Goods.of(scene.life) }; val pose = remember { stage.pose() }
    val turn = remember { (if (rng.nextBoolean()) 28.0 else -31.0) + (pose.tilt - 0.5) * 14 }; val cube = remember { Shell(Solid.cube(1)) }
    var c by remember { mutableStateOf(Carton(cube, turn, 25.0, stage.still)) }; var now by remember { mutableStateOf(if (deep) Now.CUT else Now.BET) }; var bet by remember { mutableIntStateOf(0) }; var second by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf<Int?>(null) }; var fell by remember { mutableStateOf<Set<Int>?>(null) }; var mishap by remember { mutableIntStateOf(0) }; var ring by remember { mutableStateOf(emptySet<Int>()) }; var note by remember { mutableStateOf("") }
    val fruit = remember(c) { scatter(c.solid.faces.size, Random(rng.nextInt())) }; val rolled = rememberRun(if (now == Now.FLAT || now == Now.SEVEN) c else null, stage.still, 900); val sounds = LocalSounds.current
    // pairs: one red side is touched, another is guessed, and closing the box shows whether they meet
    var one by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var other by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var shut by remember { mutableStateOf(false) }; var round by remember { mutableIntStateOf(1) }; var right by remember { mutableStateOf(false) }; var found by remember { mutableIntStateOf(0) }; val star = remember { Path() }
    Mishap(c, mishap.takeIf { it > 0 }, fell) { fell = null }
    fun slit(e: Int) { chosen = null; ring = emptySet(); val next = c.cut + e; if (e in c.cut) return; val ps = c.shell.pieces(next)
        if (ps.size > 1) { fell = ps.first { c.root !in it }; mishap++; note = if (fell!!.size == 1) "That cut a panel right off. We need 'one piece', so its tape goes back." else "That cut it in two. We need 'one piece', so the tape goes back." }
        else { val before = c.loose.size; c.put(next); note = when { c.done -> ""; c.cut.size == 1 -> "One edge became two c'red sides'. Go on."; c.loose.size > before -> "It swings loose, on one f'fold'. Go on cutting."; else -> "" }; if (c.done) { now = Now.LAY; stage.asked() } } }
    fun press() { chosen = null; ring = c.shell.ring(c.cut); fell = null; mishap++; note = if (ring.size < 6 && ring.size < c.solid.faces.size) "The glowing panels are still joined in a 'ring'. Cut into it." else if (c.cut.size == 6 && c.shell === cube) "Six cuts are not enough: glowing panels still make a 'ring'." else "It won't lie flat. Panels are still joined in 'rings'." }
    fun question() = Make.count(Body(true, if (c.shell === cube) 4 else 3, false), What.CUTS, true, c.eye.turn, c.eye.lift)
    fun meets(): Q? { val m = Mat(c.shell.cells(c.cut)); return one?.let { Make.meets(m.cells, c.code(m, it.first, it.second)) } }
    /** The guess is told when the box is closed, not before: until then it can change. */
    fun say() { val s = other ?: return; val q = meets() ?: return; val t = q.task as Task.Meets; right = one?.let { o -> c.sides[o.second].first { it.first != o.first }.first to o.second } == s; if (right) found++; stage.answered(q, t.name(c.code(t.mat, s.first, s.second)), correct = right, guess = 1.0 / 13, look = Look.of(c.sight(androidx.compose.ui.geometry.Size(300f, 300f)).let { v -> c.faces()[0].map(v::flat) }), stage = 2) }
    val sum = "c'${c.shell.needs} cuts' + f'${c.solid.faces.size - 1} folds' = ${c.solid.edges.size} edges"; val hour = Hour.DAWN
    val say = when (now) {
        Now.BET -> if (second) "This box has three-sided ends and 6 corners. How many edges must you c'cut' now?" else if (stage.depth <= 1) "To lay this carton flat, how many of its edges must you c'cut'?" else "A flat mat, in one piece: how many of the 12 edges must you c'cut'?"
        Now.CUT -> note.ifEmpty { if (c.cut.isEmpty()) (if (deep && !second) "${scene.who} laid it flat, in one piece, with c'7 cuts'. Can you, with 'six'?" else "Run a finger along an edge to c'cut' its tape.") else "Go on until it can lie flat, in 'one piece'." }
        Now.LAY -> if (deep && !second) "Now it is free, and it took c'seven'. Slide down to lay it flat." else "One piece, and every panel is free. 'Slide down' to lay it flat."
        Now.FLAT -> if (second) "${if (bet == 5) "As you said" else "You said $bet. It took"} c'5': always one less than the 'corners'." else if (deep) "Seven again. A mat of six panels needs f'5 folds', so 12 − 5 are cut." else if (bet == 7) "You said 7, and c'seven' it is. A mat for ${goods.name}!" else "You said $bet. It took c'seven'. A mat for ${goods.name}!"
        Now.PAIR -> if (one == null) "Every cut made 'two' red sides. Touch one of them." else if (other == null) "Which side was it c'cut' from? Tap it." else if (c.goal != null) "Watch the gold side and yours." else "Tap another side to change your mind. Or close the box and 'see'."
        Now.TELL -> if (right) "They 'meet'. One cut, two sides." else "Your side went elsewhere. The one that 'meets' it is green."
        Now.AGAIN -> "${scene.who} opened the same carton like this. How many c'cuts' was that?"
        Now.SEVEN -> if (bet == 7) "Seven again! Every mat of this box takes c'seven' cuts." else "Not $bet: c'seven' again. Every mat of this box takes seven cuts." }
    Place(say, hour, high = 128, pad = { when (now) {
        Now.BET -> { Tally(12, bet, if (bet == 1) "cut" else "cuts", hour) { bet = it }; Go("Start cutting", enabled = bet > 0) { if (second) question().let { stage.answered(it, "$bet", look = lookOf(c.sight(androidx.compose.ui.geometry.Size(300f, 300f)), c.solid.corners), stage = 3) }; note = ""; now = Now.CUT } }
        Now.CUT -> { Sum("c'cut ${c.cut.size}'   still joined ${c.shell.joints.size - c.cut.size}", hour); Reach { Pick("Press flat", enabled = c.cut.isNotEmpty() && fell == null) { press() }; Go("Cut", enabled = chosen != null && fell == null) { chosen?.let { sounds.pop(); slit(it) } } } }
        Now.LAY -> { Sum("c'cut ${c.cut.size}'   still joined ${c.shell.joints.size - c.cut.size}", hour); Go("Lay it flat", enabled = c.goal == null && c.flat < 1f) { c.go(1f) } }
        Now.FLAT -> { Sum(if (second) "c'cuts' = corners − 1" else sum, hour); if (second) Sum(sum, hour, size = 16); Go("Go on") { when { second -> stage.done(Keep.cut(3)); deep -> { second = true; bet = 0; c = Carton(Shell(Solid.prism(3, 1.25, 1.5)), turn + 14, 27.0, stage.still); now = Now.BET; stage.asked() }
            stage.depth <= 1 -> { bet = 0; val mine = Shapes.key(c.shell.cells(c.cut)); val cuts = generateSequence { cube.anyCuts(rng) }.first { Shapes.key(cube.cells(it)) != mine }; c = Carton(cube, turn + 40, 25.0, stage.still, cuts).also { it.flat = 1f }; now = Now.AGAIN; stage.asked() }; else -> now = Now.PAIR } } }
        Now.PAIR -> { Sum("14 sides from c'7 cuts'", hour); if (one != null) Reach { Pick("Start again", enabled = c.goal == null) { one = null; other = null }; Go("Close it", enabled = other != null && c.goal == null) { say(); c.go(0f) } } }
        Now.TELL -> { if (round > 1) Sum("14 red sides = 2 × c'7 cuts'", hour); Go(if (round > 1) "Go on" else "One more pair", enabled = c.goal == null) { if (round > 1) stage.done(Keep.cut(2, found)) else { round = 2; one = null; other = null; shut = false; c.go(1f); now = Now.PAIR; stage.asked() } } }
        Now.AGAIN -> { Tally(12, bet, if (bet == 1) "cut" else "cuts", hour) { bet = it }; Go("That many", enabled = bet > 0) { stage.answered(question(), "$bet", look = lookOf(c.sight(androidx.compose.ui.geometry.Size(300f, 300f)), listOf(0, 1, 2, 3).map { c.solid.corners[it] }), stage = 1); now = Now.SEVEN } }
        Now.SEVEN -> { Sum(sum, hour); Go("Go on") { stage.done(Keep.cut(1)) } } } }) {
        val act = when (now) { Now.CUT -> if (fell == null) Act.CUT else Act.LOOK; Now.LAY -> Act.LAY; Now.PAIR -> if (c.flat == 1f && c.goal == null) Act.SIDES else Act.LOOK; else -> Act.LOOK }
        val mate = one?.let { o -> c.sides[o.second].first { it.first != o.first }.first to o.second }
        val marks = HashMap<Pair<Int, Int>, Color>().apply { if (now == Now.TELL && !right && mate != null) put(mate, MATE); other?.let { put(it, if (now == Now.TELL && right) SPLASH else PALE_PICK) }; one?.let { put(it, SPLASH) } }
        CartonBench(c, act, hour, chosen = chosen, onChoose = { chosen = it }, onSlit = ::slit, glow = ring, marks = marks, turns = now != Now.BET || second, onLaid = { down -> if (down && now == Now.LAY) now = Now.FLAT else if (!down && now == Now.PAIR && other != null) { shut = true; now = Now.TELL } },
            onSide = { s -> if (one == null) { one = s; stage.asked() } else if (s == one) one = null else other = if (s == other) null else s }) { v ->
            if (now == Now.PAIR) other?.let { (p, e) -> val o = c.faces()[p].map(v::at); val k = c.shell.along[p].indexOf(e); val (a, b) = lip(o[k], o[(k + 1) % o.size], o.reduce(androidx.compose.ui.geometry.Offset::plus) / o.size.toFloat(), 5.dp.toPx()); tick((a + b) / 2f, PALE_PICK) }
            if (rolled.value > 0f && c.flat == 1f && now != Now.AGAIN) { val fs = c.faces(); val p = star; fruit.forEachIndexed { i, (f, x, y) -> val o = fs[f].map(v::at); if (o.size == 4) { val to = o.at(x, y); val t = ease((rolled.value * 1.6 - i * 0.03).coerceIn(0.0, 1.0)).toFloat(); if (t > 0f) { val r = v.plot.scale * 0.115f; fruit(to + androidx.compose.ui.geometry.Offset((1 - t) * size.width * 0.9f, (1 - t) * -40f), r, goods, p, i + t * 5.0) } } } } }
        LaunchedEffect(shut) { if (shut) one?.let { c.face(it.second, 600) } } }
}
