package org.navgurukul.geometry.g15

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.convex
import org.navgurukul.geometry.core.geo.flip
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Problem
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** A question with its true answer and what each wrong rule would give here, all worked out. Rules that happen to give the true answer are left out. */
internal sealed class Quest : Problem { protected abstract val wrong: Map<String, String>; override val bugAnswers get() = wrong.filterValues { it != answer }; fun shows(bug: String) = bug in bugAnswers }

/** Where is the twin of [p]? With [tiles] the page has squares and addresses; without, the scene is turned by [posed]. */
internal class FindTwin(val g: Glass, val p: P, val tiles: Boolean, private val tilt: Double = 0.5) : Quest() { override val family = "find-twin"
    val truth = g.twin(p); val others: Map<String, P> = mapOf(Bug.PAGE to Wrong.pages(g, p).minBy { it far truth }, Bug.GLASS to Wrong.onGlass(g, p))
    /** At 45° going along the page can mean two places. */
    val pages = Wrong.pages(g, p)
    override val difficulty = 0.10 + (if (g.even) 0.20 else if (g.slant) 0.35 else 0.0) + if (tiles) 0.0 else 0.15 + 0.15 * tilt
    override val answer = place(truth); override val wrong = others.mapValues { place(it.value) }
    fun posed(look: Look, rng: Random): FindTwin { val m = lean(listOf(p, truth), g.run, look, rng); return FindTwin(g.moved(m), m(p), false, Look.of(listOf(m(p), m(truth)), closed = false).tilt) } }

/** Which mirror makes [p] and [q] twins? */
internal class HangMirror(val p: P, val q: P, val tiles: Boolean) : Quest() { override val family = "hang-mirror"
    val truth = Glass.between(p, q); private val d = q - p; val page = mid(p, q).let { m -> if (abs(d.x) >= abs(d.y)) Glass(m, P(0, 1)) else Glass(m, P(1, 0)) }
    override val difficulty = 0.25 + (if (truth.even) 0.15 else if (truth.slant) 0.30 else 0.0) + if (tiles) 0.0 else 0.15
    override val answer = truth.name(); override val wrong = mapOf(Bug.PAGE to page.name())
    fun posed(look: Look, rng: Random): HangMirror { val m = lean(listOf(p, q), truth.run, look, rng); return HangMirror(m(p), m(q), false) } }

/** Where does every corner of a stick or a shape go? */
internal class FlipStick(val g: Glass, val ps: List<P>) : Quest() { override val family = "flip-stick"
    val truth = g.twins(ps); val across = ps.map { g.off(it) }.let { it.min() < -1e-6 && it.max() > 1e-6 }; val slid = Wrong.slid(g, ps); val stay = Wrong.oneSide(g, ps); 
    /** On tiles a mark sits on a corner of the tiles and on the board: of the two ways along the page, the one that can be marked. */
    private fun fits(way: List<P>) = way.all { isWhole(it) && abs(it.x) <= 5 && abs(it.y) <= 5 }
    val page = listOf(ps.map { p -> Wrong.pages(g, p).first() }, ps.map { p -> Wrong.pages(g, p).last() }).let { ways -> ways.firstOrNull(::fits) ?: ways[0] }; val sound get() = !g.slant || fits(page)
    override val difficulty = 0.20 + 0.05 * ps.size + (if (g.slant) 0.25 else 0.0) + if (across) 0.15 else 0.0
    override val answer = places(truth); override val wrong = buildMap { put(Bug.SLID, places(slid)); stay?.let { put(Bug.ONE, places(it)) }; if (ps.size == 2 && !across || sound) put(Bug.PAGE, places(page)) } }

/** The same with addresses only: x = k, y = k, y = x + k or y = −x + k. With [name], the pair is given and the mirror is asked for. */
internal class Address(val way: Way, val k: Int, val p: P, val name: Boolean) : Quest() { override val family = "mirror-address"
    enum class Way { UP, ACROSS, RISING, FALLING; fun glass(k: Int) = when (this) { UP -> Glass.up(k); ACROSS -> Glass.across(k); RISING -> Glass.rising(k); FALLING -> Glass.falling(k) } }
    val g = way.glass(k); val truth = g.twin(p)
    private val number = when (way) { Way.UP -> P(p.x, 2.0 * k - p.y); Way.ACROSS -> P(2.0 * k - p.x, p.y); else -> null }
    val others: Map<String, P> = buildMap { number?.let { put(Bug.NUMBER, it) }; if (k != 0) put(Bug.HOME, way.glass(0).twin(p)); if (way > Way.ACROSS) put(Bug.PAGE, Wrong.pages(g, p).first()) }
    override val difficulty = 0.15 + (if (k != 0) 0.15 else 0.0) + (if (way > Way.ACROSS) 0.25 else 0.0) + (if (p.x < 0 || p.y < 0) 0.10 else 0.0) + if (name) 0.15 else 0.0
    override val answer = if (name) g.name() else place(truth)
    // Someone who mixes up the numbers names the other road: the one the unchanged number belongs to.
    override val wrong = if (name) buildMap { if (way == Way.UP) put(Bug.NUMBER, Glass.across(k).name()); if (way == Way.ACROSS) put(Bug.NUMBER, Glass.up(k).name()); if (k != 0) put(Bug.HOME, way.glass(0).name()); if (way > Way.ACROSS) put(Bug.PAGE, HangMirror(p, truth, true).page.name()) } else others.mapValues { place(it.value) } }

/** Where must a light, a ball or a striker touch the wall? */
internal class Bounce(val room: DarkRoom, val tiles: Boolean, val turned: Boolean) : Quest() { override val family = "one-bounce"
    override val difficulty = 0.35 + (if (turned) 0.15 else 0.0) + if (tiles) 0.0 else 0.20
    override val answer = num(room.spot); override val wrong = mapOf(Bug.MIDDLE to num(room.middle), Bug.GLASS to num(room.l)) }

/** Someone before a flat mirror. Lengths in cm. */
internal class HowMuch(val ask: What, val a: Int, val b: Int = 0, val c: Int = 0) : Quest() { override val family = "how-much"
    enum class What { /** height [a] → glass */ GLASS, /** a glass of [a] shows? */ SEEN, /** a glass of [a], first from [b], then from [c]: how much now? */ BACK, /** eyes at [a]: how high is the lower edge? */ LOW }
    override val difficulty = 0.30 + when (ask) { What.GLASS -> 0.0; What.SEEN -> 0.05; What.BACK -> 0.15; What.LOW -> 0.20 }
    private val v = when (ask) { What.GLASS -> Stand(a.toDouble(), a - 10.0).need; What.SEEN, What.BACK -> 2.0 * a; What.LOW -> Stand(a + 10.0, a.toDouble()).low }
    /** 072 is 72. */
    fun right(typed: String) = typed.toDoubleOrNull()?.let { abs(it - v) < 1e-6 } == true
    override val answer = num(v); override val wrong = if (ask == What.BACK) mapOf(Bug.BACK to num(2.0 * a * c / b)) else emptyMap() }

/** A stick from [a] to [b] near a mirror, and [x], a share of the way along the mirror. */
internal class Stick(val a: P, val b: P, val g: Glass, val x: Double = 0.0) { val c = flip(a, g.at, g.to); val d = flip(b, g.at, g.to); val on = g.on(x) }
/** Always, sometimes or never? About a stick AB and its twin. */
internal class TwinTruth(val claim: Kind) : Quest() { override val family = "twin-truths"
    enum class Kind(val say: String, val bug: Pair<String, String>? = null, val holds: (Stick) -> Boolean) {
        SAME_WAY("A stick and its twin point the 'same way'.", Bug.SLID to "always", { s -> (s.b - s.a).unit.near((s.d - s.c).unit, 1e-6) }),
        SAME_LONG("A stick and its twin are 'equally long'.", null, { s -> abs((s.a far s.b) - (s.c far s.d)) < 1e-6 }),
        SQUARE("The thread from A to its twin is 'square' to the mirror.", Bug.PAGE to "sometimes", { s -> abs((s.c - s.a) dot s.g.run) < 1e-6 }),
        LEVEL("The thread from A to its twin runs 'sideways' or 'straight up' the page.", Bug.PAGE to "always", { s -> (s.c - s.a).let { min(abs(it.x), abs(it.y)) < 1e-6 } }),
        NEARER("A place 'on' the mirror is nearer to A than to A's twin.", null, { s -> (s.on far s.a) < (s.on far s.c) - 1e-6 }),
        ONE_SIDE("A stick and its twin are on 'different sides' of the mirror.", Bug.ONE to "always", { s -> listOf(s.a, s.b).map { s.g.off(it) }.let { it.min() > 1e-9 || it.max() < -1e-9 } }),
        ON_IT("A's twin is 'on' the mirror.", Bug.GLASS to "always", { s -> abs(s.g.off(s.c)) < 1e-6 });
        /** Found by trying it on many sticks: most by chance, some chosen to be awkward. */
        val truth: String by lazy { val r = Random(7); val seen = samples(r).map(holds).toSet(); if (seen.size == 2) "sometimes" else if (true in seen) "always" else "never" } }
    override val answer = claim.truth; override val difficulty = 0.50 + if (answer == "sometimes") 0.20 else 0.0
    override val wrong = listOfNotNull(claim.bug).toMap()
    companion object {
        /** Sticks and mirrors to try a claim on. */
        fun samples(r: Random): List<Stick> { fun p() = P(r.nextDouble(-5.0, 5.0), r.nextDouble(-5.0, 5.0))
            return List(400) { i -> val g = Glass(p(), P.polar(1.0, if (i % 10 == 5) 0.0 else if (i % 10 == 6) 90.0 else r.nextDouble(180.0))); val a = if (i % 10 == 7) g.on(2.0) else p()
                Stick(a, when (i % 10) { 1 -> a + g.run * 3.0; 2 -> a + g.n * 3.0; 3 -> g.twin(a) + g.run; else -> p() }, g, r.nextDouble(-5.0, 5.0)) } } } }

/** Makes problems. */
internal object Make {
    val WAYS = listOf(P(0, 1), P(1, 0), P(1, 1), P(1, -1), P(1, 2), P(1, -2), P(2, 1), P(2, -1))
    private fun <T> find(what: Any = "", tries: Int = 4000, make: () -> T?): T { repeat(tries) { make()?.let { return it } }; error("no problem found: $what") }
    private fun r(rng: Random, most: Int) = P(rng.nextInt(-most, most + 1), rng.nextInt(-most, most + 1))
    private fun inside(p: P, most: Double = 6.0) = abs(p.x) <= most && abs(p.y) <= most

    /** [run]: the mirror's direction. Every wrong place is at least [apart] from the true one. */
    fun findTwin(rng: Random, run: P, tiles: Boolean, apart: Double = 1.4): FindTwin = find { val g = Glass(r(rng, 2), run); val p = r(rng, 5); val t = g.twin(p); if (!inside(t, 5.0) || !isWhole(t) || abs(g.off(p)) < 1.3) null else FindTwin(g, p, tiles).takeIf { q -> (q.pages + q.others.getValue(Bug.GLASS)).all { it far t < 1e-6 || it far t > apart } } }
    fun hangMirror(rng: Random, run: P, tiles: Boolean): HangMirror = find { val g = Glass(r(rng, 2), run); val p = r(rng, 5); val t = g.twin(p); if (!inside(t, 5.0) || !isWhole(t) || p far t < 3 || Hall.hooks(g) == null) null else HangMirror(p, t, tiles) }
    fun flipStick(rng: Random, run: P, n: Int, across: Boolean): FlipStick = find("$run $n $across") { val g = Glass(if (abs(run.x) == abs(run.y) || run.x == 0.0 || run.y == 0.0) r(rng, 1) else r(rng, 2) / 2.0, run); val open = (-5..5).flatMap { x -> (-5..5).map { P(x, it) } }.filter { abs(g.off(it)) >= 0.7 && isWhole(g.twin(it)) && inside(g.twin(it), 5.0) && (n != 3 || !g.slant || Wrong.pages(g, it).any { w -> isWhole(w) && inside(w, 5.0) }) }; val some = (if (across) open else rng.nextBoolean().let { up -> open.filter { g.off(it) > 0 == up } }).shuffled(rng).take(n); if (some.size < n) return@find null; val c = centroid(some); val ps = if (n > 2) some.sortedBy { (it - c).dir } else some; val q = FlipStick(g, ps); val off = ps.map { g.off(it) }
        if (q.across != across || off.any { abs(it) < 0.7 } || q.truth.any { !inside(it, 5.0) || !isWhole(it) } || ps.indices.any { i -> (0 until i).any { ps[i] far ps[it] < 2 } } || n > 2 && !(convex(ps) && (n > 3 || q.sound)) || n == 2 && ps[0] far ps[1] > 6 || across && q.stay == null) null
        // The slid figure must differ, and all its places must be in sight.
        else if (q.slid.any { !inside(it, 6.0) } || q.slid.zip(q.truth).all { (a, b) -> a far b < 1.5 }) null else q }
    fun address(rng: Random, way: Address.Way, home: Boolean, minus: Boolean, name: Boolean): Address = find { val k = if (home) 0 else (1..4).random(rng) * if (rng.nextBoolean()) 1 else -1; val p = r(rng, 5); val g = way.glass(k)
        if (abs(p.x) == abs(p.y) || p.x == 0.0 || p.y == 0.0 || (p.x < 0 || p.y < 0) != minus || abs(g.off(p)) < 0.7 || abs(g.twin(p).x) > 13 || abs(g.twin(p).y) > 13) null else Address(way, k, p, name).takeIf { q -> !name || q.g.name() !in q.bugAnswers.values } }
    fun bounce(rng: Random, tiles: Boolean, turned: Boolean) = Bounce(DarkRoom.ALL.filter { it.l <= 11 }.random(rng), tiles, turned)
    fun howMuch(rng: Random, w: HowMuch.What): HowMuch = when (w) { HowMuch.What.GLASS -> HowMuch(w, rng.nextInt(60, 96) * 2); HowMuch.What.SEEN -> HowMuch(w, rng.nextInt(4, 16) * 5); HowMuch.What.LOW -> HowMuch(w, rng.nextInt(50, 86) * 2)
        // Near enough for the picture to be true to the numbers, and never so much glass that the wrong idea would show more than there is of her.
        HowMuch.What.BACK -> { val (near, far) = listOf(40 to 80, 50 to 100, 60 to 120, 40 to 120).random(rng); HowMuch(w, rng.nextInt(2, 80 * near / far / 5 + 1) * 5, near, far) } }

    private fun one(rng: Random, family: Int): Quest { val flat = rng.nextInt(10) < 3; val run = if (flat) WAYS.take(2).random(rng) else WAYS.drop(2).random(rng); val coin = rng.nextBoolean()
        return when (family) { 0 -> findTwin(rng, run, coin); 1 -> hangMirror(rng, run, coin); 2 -> flipStick(rng, run, rng.nextInt(2, 5), rng.nextInt(3) == 0)
            3 -> address(rng, Address.Way.entries.random(rng), rng.nextInt(3) == 0, coin, rng.nextInt(3) == 0); 4 -> bounce(rng, coin, rng.nextInt(3) > 0); 5 -> howMuch(rng, HowMuch.What.entries.random(rng)); else -> TwinTruth(TwinTruth.Kind.entries.random(rng)) } }
    /** One near this difficulty, of any family that has one there. */
    fun near(rng: Random, want: Double): Quest { val all = List(5) { k -> (0..6).map { one(rng, it) } }.flatten(); val close = all.filter { abs(it.difficulty - want) < 0.06 }; if (close.isNotEmpty()) { val f = close.map { it.family }.distinct().random(rng); return close.filter { it.family == f }.random(rng) }; val best = all.minOf { abs(it.difficulty - want) }; return all.filter { abs(it.difficulty - want) < best + 0.03 }.random(rng) }
    /** One whose answer this wrong idea would get wrong. */
    fun showing(rng: Random, bug: String, depth: Int): Quest = when (bug) { Bug.PAGE -> findTwin(rng, WAYS.drop(4).random(rng), false, 1.8); Bug.GLASS -> findTwin(rng, WAYS.drop(2).random(rng), depth > 1, 1.6)
        Bug.SLID -> flipStick(rng, WAYS.drop(2).random(rng), if (depth > 2) 3 else 2, false); Bug.ONE -> flipStick(rng, if (depth > 1) WAYS.drop(2).random(rng) else WAYS.take(2).random(rng), 2, true)
        Bug.NUMBER -> address(rng, Address.Way.entries.take(2).random(rng), depth < 3, depth > 1, false); Bug.HOME -> address(rng, Address.Way.entries.take(if (depth > 2) 4 else 2).random(rng), false, depth > 1, false)
        Bug.MIDDLE -> bounce(rng, depth < 3, true); else -> howMuch(rng, HowMuch.What.BACK) }
}

/** Small things from the learner's own world, to be flipped. */
internal enum class Toy(val word: String, val life: Life?) { KEY("key", null), SPOON("spoon", Life.COOKING), BAT("bat", Life.SPORT), TAG("price tag", Life.SHOP), GUITAR("guitar", Life.MUSIC), LEAF("leaf", Life.FARM), PHONE("phone", Life.PHONE), HAMMER("hammer", Life.BUILD), BRUSH("brush", Life.ART), BIRD("bird", Life.NATURE), BUS("bus", Life.TRAVEL);
    companion object { fun of(world: World, rng: Random): Toy { val l = world.pick(rng, entries.mapNotNull { it.life }); return entries.first { it.life == l } } } }

/** What an address put by hand says. At 45° going along the page can end in two places: both are the same wrong idea, told to the app as the first of them. */
internal fun Address.read(put: P, slack: Double): Said { val s = read(put, truth, if (Bug.PAGE in others) others + (Bug.PAGE to Wrong.pages(g, p).minBy { it far put }) else others, slack); return if (s.bug == Bug.PAGE) Said(bugAnswers[Bug.PAGE] ?: s.text, false, s.bug) else s }
/** What several places put by hand say, in the order of the corners. */
internal fun FlipStick.read(put: List<P>, slack: Double): Said { 
    fun like(ps: List<P>) = ps.indices.all { put[it].near(ps[it], slack) }
    fun off(ps: List<P>) = ps.indices.sumOf { ps[it] far put[it] }
    if (like(truth)) return Said(answer, true); val near = listOf(Bug.SLID to slid, Bug.ONE to stay, Bug.PAGE to page).filter { (_, w) -> w != null && places(w) != answer && like(w) && off(w) < off(truth) }.minByOrNull { off(it.second!!) }
    return if (near != null) Said(places(near.second!!), false, near.first) else Said(places(put).let { if (it == answer) "beside $it" else it }, false) }
/** The same question with the whole page turned, never so that going along the page would look right. */
internal fun FlipStick.posed(look: Look, rng: Random): FlipStick { val m = lean(ps + truth, g.run, look, rng); return FlipStick(g.moved(m), ps.map(m)) }
