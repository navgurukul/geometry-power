package org.navgurukul.geometry.core.learn

import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.geo.signedArea
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.l
import org.navgurukul.geometry.core.n
import org.navgurukul.geometry.core.s
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** How a figure sits on the page, apart from what it is. Every number runs from 0 (the plain textbook look) to 1. */
data class Look(
    /** Turned so that no side is level. 1 is an eighth of a turn or more. */
    val tilt: Double = 0.0,
    /** Long and narrow. 1 is ten times as long as wide. */
    val thin: Double = 0.0,
    /** Broad at the top, narrow at the bottom. */
    val upsideDown: Double = 0.0,
    /** Stands on a corner, not on a level side. */
    val noBase: Double = 0.0,
    /** Small in the space it is drawn in. */
    val small: Double = 0.0,
    /** Equal sides, square corners and so on carry no marks. The topic decides whether that is fair here. */
    val unmarked: Double = 0.0,
    /** Other lines and figures lie across or around it. 1 is six of them. */
    val crowded: Double = 0.0,
) {
    val all get() = doubleArrayOf(tilt, thin, upsideDown, noBase, small, unmarked, crowded)
    operator fun get(name: String) = all[NAMES.indexOf(name)]
    fun with(name: String, v: Double) = of(all.also { it[NAMES.indexOf(name)] = v })
    /** How many extra lines to draw. */
    val extras get() = Math.round(crowded * 6).toInt()
    /** True when the figure should carry its marks. */
    val marks get() = unmarked < 0.5

    /** [ps] put into this look, as nearly as this figure can be. Its shape is kept, and never mirrored, unless [mayStretch]: then it may be pulled longer, as long as [keeps] still holds. */
    fun pose(ps: List<P>, rng: Random, mayStretch: Boolean = false, room: Double = 0.0, closed: Boolean = true, keeps: (List<P>) -> Boolean = { true }) = ps.map(posing(ps, rng, mayStretch, room, closed, keeps))

    /** The same, as one movement of the whole page, for figures with more in them than their corners. [room] is the width of the space it is drawn in: with it, `small` is obeyed too. */
    fun posing(ps: List<P>, rng: Random, mayStretch: Boolean = false, room: Double = 0.0, closed: Boolean = true, keeps: (List<P>) -> Boolean = { true }): (P) -> P {
        val c = centroid(ps); var pull: (P) -> P = { it }
        if (mayStretch && ps.size > 2 && thin > of(ps, closed = closed).thin) {
            // Pulled along its longest direction, just far enough.
            val u = ps.flatMap { a -> ps.map { it - a } }.maxBy { it.len }.unit
            fun by(k: Double): (P) -> P = { p -> p + u * (((p - c) dot u) * (k - 1)) }
            var lo = 0.0; var hi = ln(30.0); repeat(18) { val m = (lo + hi) / 2; if (of(ps.map(by(exp(m))), closed = closed).thin < thin) lo = m else hi = m }
            by(exp(hi)).let { if (keeps(ps.map(it))) pull = it }
        }
        val qs = ps.map(pull); val from = rng.nextDouble() * 2
        val stand = Stand(qs, closed); val sides = sides(qs, closed); val turns = DoubleArray(180 + 2 * sides.size) { if (it < 180) from + it * 2 else sides[(it - 180) / 2].dir.let { d -> if (it % 2 == 0) -d else 180 - d } }
        val rough = DoubleArray(turns.size) { stand.off(turns[it], this) }; val near = rough.min() + 0.15; val close = rough.indices.filter { rough[it] <= near }
        val finer = DoubleArray(close.size * 3) { turns[close[it / 3]] + NUDGES[it % 3] }; val fine = DoubleArray(finer.size) { stand.off(finer[it], this) }
        // Several turns can fit equally well. Any of them will do, so the same look need not be the same picture.
        val best = minOf(rough.min(), fine.minOrNull() ?: 9.0) + 0.004; val turn = (rough.indices.filter { rough[it] <= best }.map { turns[it] } + fine.indices.filter { fine[it] <= best }.map { finer[it] }).random(rng)
        val k = if (room > 0 && small > 0) room * (0.5 - 0.4 * small) / extent(qs.map { spin(it, c, turn) }) else 1.0
        return { p -> c + (spin(pull(p), c, turn) - c) * k }
    }

    companion object {
        val NAMES = listOf("tilt", "thin", "upsideDown", "noBase", "small", "unmarked", "crowded")
        val PLAIN = Look()
        fun of(v: DoubleArray) = v.map { if (it.isNaN()) 0.0 else it.coerceIn(0.0, 1.0) }.let { Look(it[0], it[1], it[2], it[3], it[4], it[5], it[6]) }
        fun only(name: String, v: Double = 1.0) = PLAIN.with(name, v)

        /** Measures a drawn figure. [closed] is false for an open figure such as the two arms of an angle, in order. [marked] is the share of its facts that carry a mark, [others] how many other lines or figures are drawn with it. */
        fun of(ps: List<P>, room: Double = 0.0, marked: Double = 1.0, others: Int = 0, closed: Boolean = true): Look {
            val small = if (room > 0 && ps.size > 1) (0.5 - extent(ps) / room) / 0.4 else 0.0
            val s = Stand(ps, closed).at(0.0); return of(doubleArrayOf(s.tilt, if (closed && ps.size > 2) (0.5 - narrow(ps)) / 0.4 else 0.0, s.upsideDown, s.noBase, small, 1 - marked, others / 6.0))
        }
        private val NUDGES = doubleArrayOf(-1.0, -0.5, 0.5)
        private fun extent(ps: List<P>) = maxOf(ps.maxOf { it.x } - ps.minOf { it.x }, ps.maxOf { it.y } - ps.minOf { it.y }).coerceAtLeast(1e-9)
        /** The sides long enough to be seen as sides. */
        private fun sides(ps: List<P>, closed: Boolean): List<P> { val ss = ps.zipWithNext { a, b -> b - a } + if (closed && ps.size > 2) listOf(ps[0] - ps.last()) else emptyList(); val most = ss.maxOfOrNull { it.len } ?: return emptyList(); return ss.filter { it.len > 0.2 * most } }
        /** Narrowest width over longest width. */
        private fun narrow(ps: List<P>): Double { val apart = ps.flatMap { a -> ps.map { it - a } }; val long = apart.maxOf { it.len }.coerceAtLeast(1e-9)
            // The narrowest way through always lies square to a side.
            return ps.indices.map { (ps[(it + 1) % ps.size] - ps[it]).left.unit }.filter { it.len > 0.5 }.minOfOrNull { u -> ps.maxOf { p -> p dot u } - ps.minOf { p -> p dot u } }?.div(long) ?: 0.0 }
        /** The middle of the figure: the balance point of its area, or of its points when it is open. */
        private fun middle(ps: List<P>, closed: Boolean): P { val a = signedArea(ps); if (!closed || abs(a) < 1e-9) return centroid(ps)
            return ps.indices.map { val p = ps[it]; val q = ps[(it + 1) % ps.size]; (p + q) * (p cross q) }.reduce(P::plus) / (6 * a) }
    }

    /**
     * Only how a figure stands (turned, upside down, on a corner) at any turn. Finding a pose tries some two hundred turns, so all that stays the same while it turns
     * is worked out once: a turn then costs one sine, one cosine and a little adding up.
     */
    private class Stand(ps: List<P>, closed: Boolean) {
        private val n = ps.size; private val c = if (n == 0) P.O else centroid(ps); private val x = DoubleArray(n) { ps[it].x - c.x }; private val y = DoubleArray(n) { ps[it].y - c.y }
        private val edges = if (closed) n else n - 1; private val len = DoubleArray(maxOf(edges, 0)) { ps[it] far ps[(it + 1) % n] }; private val dir = DoubleArray(len.size) { (ps[(it + 1) % n] - ps[it]).dir }
        /** Which edges are long enough to be seen as sides. Two points have one side, not two. */
        private val side = BooleanArray(len.size) { len[it] > 0.2 * len.max() && (it < n - 1 || n > 2) }
        /** No way up: a dot, or so many corners that it is as good as round. */
        private val none = n > 12 || side.none { it }; private val mid = if (none) P.O else middle(ps, closed) - c
        /** Points in one straight row have nothing to stand on, so asking them to lie flat would only undo the tilt. */
        private val row = !closed && (n < 3 || dir.indices.filter { side[it] }.let { ds -> ds.all { abs(sin((dir[it] - dir[ds[0]]) * PI / 180)) < 0.02 } })
        private var tilt = 0.0; private var up = 0.0; private var perch = 0.0
        private fun turn(t: Double) { if (none) return; val co = cos(t * PI / 180); val si = sin(t * PI / 180); var low = 1e300; var high = -1e300; var l = 1e300; var r = -1e300
            for (i in 0 until n) { val h = x[i] * si + y[i] * co; val w = x[i] * co - y[i] * si; if (h < low) low = h; if (h > high) high = h; if (w < l) l = w; if (w > r) r = w }
            val near = maxOf(r - l, high - low, 1e-9) * 0.02; var least = 90.0; var rests = 0.0
            for (i in len.indices) { val d = dir[i] + t; val a = d - 180 * floor(d / 180); val off = if (a > 90) 180 - a else a; if (side[i] && off < least) least = off
                val j = if (i + 1 == n) 0 else i + 1; if (off < 8 && minOf(x[i] * si + y[i] * co, x[j] * si + y[j] * co) <= low + near) rests = maxOf(rests, (1 - off / 8) * len[i] / maxOf(r - l, 1e-9)) }
            tilt = (least / 45).coerceIn(0.0, 1.0); perch = (1 - 2 * rests).coerceIn(0.0, 1.0)
            up = if (n < 3 || high - low < near) 0.0 else (((mid.x * si + mid.y * co - low) / (high - low) - 0.5) * 6).coerceIn(0.0, 1.0) }
        fun at(t: Double): Look { turn(t); return Look(tilt = tilt, upsideDown = up, noBase = perch) }
        /** How far from the look asked for. */
        fun off(t: Double, want: Look): Double { turn(t); return (tilt - want.tilt).let { it * it } + (up - want.upsideDown).let { it * it } + (if (row) 0.0 else (perch - want.noBase).let { it * it }) }
    }
}

/**
 * Which looks fool this learner: a Bayesian logistic regression over every answer about a figure. A weight says how many
 * logits (log-odds of being right) the full look costs them. What the learner knows about the topic is allowed for first,
 * so a look is blamed only for what the topic does not explain.
 */
class Sight(val mean: DoubleArray, val cov: Array<DoubleArray>, val seen: Int = 0, /** The last topic in which a look seems to have cost an answer. */ val where: String = "",
    /** The looks they mostly meet. */ private val usual: DoubleArray = DoubleArray(SIZE)) {
    /** Logits this look costs in [topic]. */
    fun load(look: Look, topic: String = "", p: Params = Params()) = Look.NAMES.indices.sumOf { look.all[it] * (mean[it] + (p.looks["$topic.${Look.NAMES[it]}"] ?: 0.0)) }
    /** How unsure the app is about [load]. */
    fun doubt(look: Look): Double { val x = look.all; return Taste.dot(x, times(cov, x)) }
    /** Of the answers they would get right on the plainest drawing, the share this look would spoil: 0 not fooled, 1 always fooled. */
    fun fooled(look: Look) = share(load(look), doubt(look))
    private fun share(load: Double, doubt: Double) = (1 - sigmoid((KNOWN - load) / sqrt(1 + Math.PI * doubt / 8)) / sigmoid(KNOWN)).coerceIn(0.0, 1.0)

    /** [ease] is how likely (in logits) they were to be right on a plain drawing, [unsure] the variance of that. */
    fun after(e: Evidence, ease: Double = KNOWN, unsure: Double = 1.0, p: Params = Params()): Sight {
        val look = e.look ?: return this; if (e.hints > 0) return this
        val cost = load(look, e.topic, p)
        // Only what sets this look apart from the usual one can tell looks from knowing: if every figure is turned, being wrong may just mean not knowing.
        val x = look.all; val mid = DoubleArray(SIZE) { usual[it] + (x[it] - usual[it]) / minOf(seen + 1, 40) }; val apart = DoubleArray(SIZE) { x[it] - mid[it] }; val sx = times(cov, apart)
        val s = Surprise(ease - cost, unsure + doubt(look), e.guess, e.correct)
        // Eyes learn, so old evidence slowly counts for less.
        return Sight(DoubleArray(SIZE) { (mean[it] - sx[it] * s.push).coerceIn(-0.5, 5.0) }, Array(SIZE) { i -> DoubleArray(SIZE) { j -> cov[i][j] - sx[i] * sx[j] * s.tight + if (i == j) 0.002 else 0.0 } },
            seen + 1, if (!e.correct && cost > 0.4) e.topic else where, mid)
    }

    /** A look just past comfortable. [stretch] is 0 for gentle, 1 for bold; [only] puts all of it into one look, to work on that. What fools someone comes in small doses, what does not comes in full. */
    fun next(rng: Random, stretch: Double = 0.5, only: String? = null): Look {
        val aim = (0.03 + 0.22 * stretch) * (0.6 + 0.8 * rng.nextDouble())
        // One draw from what the app believes: looks it knows little about get tried, and found out.
        val l = Taste.chol(cov); val z = DoubleArray(SIZE) { Taste.gauss(rng) }; val w = DoubleArray(SIZE) { i -> mean[i] + (0..i).sumOf { l[i][it] * z[it] } }
        val x = DoubleArray(SIZE)
        if (only != null) { x[Look.NAMES.indexOf(only)] = 1.0; x[0] = maxOf(x[0], 0.15) }
        else { x[0] = 0.3 + 0.7 * rng.nextDouble(); repeat(1 + rng.nextInt(3)) { x[rng.nextInt(SIZE)] = 0.4 + 0.6 * rng.nextDouble() } }
        fun at(k: Double) = Look.of(DoubleArray(SIZE) { x[it] * k })
        var lo = 0.0; var hi = 1 / x.max()
        if (share(Taste.dot(at(hi).all, w), 0.0) <= aim) return at(hi)
        repeat(14) { val m = (lo + hi) / 2; if (share(Taste.dot(at(m).all, w), 0.0) < aim) lo = m else hi = m }
        // Never quite the plain look: a figure that always sits neatly teaches that figures sit neatly.
        return at(maxOf(lo, 0.12 / x.max()))
    }

    /** The look that fools them most, once their own answers have really shown it. */
    fun worst(): String? { if (seen < 10) return null
        return Look.NAMES.indices.filter { mean[it] > ENOUGH && phi((mean[it] - ENOUGH / 2) / sqrt(cov[it][it])) > 0.95 }.maxByOrNull { mean[it] }?.let { Look.NAMES[it] } }
    /** After an experience built to break the hold of a look: hopeful, and much less sure. */
    fun taught(name: String): Sight { val i = Look.NAMES.indexOf(name); if (i < 0) return this; return Sight(mean.copyOf().also { it[i] *= 0.7 }, Array(SIZE) { r -> cov[r].copyOf().also { if (r == i) it[i] += 0.25 } }, seen, where, usual) }
    internal fun json() = mapOf("m" to mean, "c" to cov.map { it.asList() }, "n" to seen, "at" to where, "u" to usual)
    /** For the learner, in plain words. */
    fun note(): String? = worst()?.let { "${SAY.getValue(it)} can fool your eye." }

    companion object {
        val SIZE = Look.NAMES.size
        /** "They know it": right 85% of the time on a plain drawing. */
        const val KNOWN = 1.735
        /** A look that costs this many logits deserves work of its own. */
        const val ENOUGH = 1.0
        // Order from a study of 5 to 6 year olds, sizes scaled down for older learners by guess: docs/research/algorithms-geometry.md.
        private val START = doubleArrayOf(0.8, 0.6, 0.4, 0.5, 0.4, 0.5, 0.5)
        val SAY = mapOf("tilt" to "Turned figures", "thin" to "Long thin figures", "upsideDown" to "Upside-down figures", "noBase" to "Figures that stand on a corner", "small" to "Small figures", "unmarked" to "Figures with no marks", "crowded" to "Figures with many lines")
        fun fresh(p: Params = Params()) = Sight(DoubleArray(SIZE) { p.looks[Look.NAMES[it]] ?: START[it] }, Array(SIZE) { i -> DoubleArray(SIZE) { j -> if (i == j) 0.6 else 0.0 } })
        internal fun read(v: Map<String, Any?>): Sight? { fun nums(x: Any?) = (x as? List<*>)?.map { (it as Number).toDouble() }?.toDoubleArray()?.takeIf { it.size == SIZE }
            val c = v.l("c").map { nums(it) ?: return null }; return if (c.size != SIZE) null else Sight(nums(v["m"]) ?: return null, c.toTypedArray(), v.n("n"), v.s("at"), nums(v["u"]) ?: return null) }
        private fun times(m: Array<DoubleArray>, x: DoubleArray) = DoubleArray(x.size) { Taste.dot(m[it], x) }
    }
}
