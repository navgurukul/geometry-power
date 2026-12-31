package org.navgurukul.geometry.g37

import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.SameAngle
import org.navgurukul.geometry.core.geo.SameLength
import org.navgurukul.geometry.core.geo.Side
import org.navgurukul.geometry.core.geo.centroid
import org.navgurukul.geometry.core.learn.Look
import kotlin.random.Random

/** A model as it stands on a wall: with its own letters, turned by [put]. Pictures of the same cast all turn together. */
internal class Cast(val model: Model, val names: String, val put: (P) -> P) {
    private val called = model.points.zip(names).toMap(); private val tips = names.map { "$it" }
    /** Words about the model, in this cast's letters. */
    fun call(text: String) = text.map { called[it] ?: it }.joinToString("")
    private val sticks = model.sides.map(::call).toTypedArray()
    val facts: List<Fact> = model.facts.map { Fact.read(call(it.say()))!! }
    val said: List<String> = facts.map { it.say() }
    val even: List<P> = model.base.map(put)
    fun at(ps: List<P>) = ps.map(put)
    fun fig(ps: List<P> = even): Figure = tips.foldIndexed(Figure()) { i, f, n -> f.free(n, ps[i]) }.join(*sticks)
    fun list(xs: Collection<Int>) = xs.joinToString(", ") { said[it] }
    /** "AB = AD and CB = CD". */ fun both(xs: Collection<Int>) = xs.map { said[it] }.let { if (it.size < 2) it.joinToString("") else it.dropLast(1).joinToString(", ") + " and " + it.last() }
    /** "'AB = AD' is given", or are. */ fun told(xs: Collection<Int>) = "'${both(xs)}' ${if (xs.size == 1) "is" else "are"} given"
    fun look(ps: List<P> = even) = Look.of(outline(model).map { ps[model.points.indexOf(it)] }, others = model.sides.size - outline(model).length)
    val rows get() = model.rows.map(::call)
    /** What is coloured in: the outline, or two triangles that touch at the crossing. */
    fun areas(ps: List<P>): List<List<P>> = (if (model.id == "bow" || model.id == "even") listOf("ABM", "CDM") else if (model.id == "posts") listOf("ABC", "DCB") else if (model.id == "wings") listOf("ABE", "ACD") else listOf(outline(model))).map { t -> t.map { ps[model.points.indexOf(it)] } }
    /** Facts a picture can carry marks for: not a whole stick with a point on it, whose marks would sit in the wrong place. */
    fun marks(xs: Collection<Int>): List<Fact> = xs.map { facts[it] }.filter { f -> f !is SameLength || rows.none { r -> f.parts().any { p -> p == Side("${r[0]}", "${r[2]}") } } }

    companion object {
        private val FOUR = listOf("ABCD", "PQRS", "KLMN", "EFGH", "WXYZ"); private val FIVE = listOf("ABCDM", "PQRST", "EFGHK", "KLMNR")
        /** Two points on two sides: neither is a crossing, so neither is called M. */ private val SPREAD = listOf("ABCDE", "PQRST", "EFGHK", "KLMNP", "VWXYZ")
        private fun letters(m: Model) = if (m.id == "wings") SPREAD else if (m.points.length == 5) FIVE else FOUR
        /** The corners seen from outside, in order. */
        fun outline(m: Model) = when (m.id) { "bow", "even" -> "ABDC"; "tent", "wings" -> "ABC"; else -> "ABCD" }
        /** [plain]: the letters of the lesson, A first. */
        fun of(m: Model, look: Look, rng: Random, plain: Boolean = false): Cast { val names = if (plain) letters(m)[0] else letters(m).random(rng)
            val c = centroid(m.base); val over = rng.nextBoolean(); val flip: (P) -> P = { p -> if (over) P(2 * c.x - p.x, p.y) else p }; val base = outline(m).map { flip(m.base[m.points.indexOf(it)]) }; val turn = look.posing(base, rng); return Cast(m, names) { turn(flip(it)) } }
        /** The same letters on another picture [ps] of the same model, turned its own way. */
        fun like(c: Cast, ps: List<P>, look: Look, rng: Random): Cast { val m = c.model; val o = centroid(ps); val over = rng.nextBoolean(); val flip: (P) -> P = { p -> if (over) P(2 * o.x - p.x, p.y) else p }; val turn = look.posing(outline(m).map { flip(ps[m.points.indexOf(it)]) }, rng); return Cast(m, c.names) { turn(flip(it)) } }
    }
}

/** Words for people who would rather hear it: "AB is as long as AD". */
internal fun Fact.plain(): String = when (this) { is SameLength -> if (x == y) "$x is in both" else "$x is as long as $y"; is SameAngle -> "corner ${x.say().drop(1)} is as wide as corner ${y.say().drop(1)}"; is org.navgurukul.geometry.core.geo.Parallel -> "$x runs side by side with $y"; is org.navgurukul.geometry.core.geo.SquareOn -> "$x stands square on $y"
    is org.navgurukul.geometry.core.geo.Congruent -> "triangles ${x.joinToString("")} and ${y.joinToString("")} match"; else -> say() }

/** A kite pulled about while its stones stay true. The middle line AC stays where it is. */
internal object Pull {
    /** Where D goes when B is put at [b] and the two stones "AB = AD" and "∠BAC = ∠DAC" hold: B seen in the line AC. */
    fun twin(a: P, c: P, b: P): P { val u = (c - a).unit; val d = b - a; return a + u * (2 * (d dot u)) - d }
    /** The nearest place to [to] on the ray from A that keeps the corner of B: only "∠BAC = ∠DAC" holds. */
    fun slide(a: P, c: P, b: P, to: P): P { val u = (twin(a, c, b) - a).unit; val l = (c - a).len; return a + u * ((to - a) dot u).coerceIn(0.22 * l, 1.25 * l) }
    /** B stays on its own side, clear of the line and of both ends. */
    fun keep(a: P, c: P, b: P, side: Double): P { val u = (c - a).unit; val l = (c - a).len; val d = b - a; val h = (u cross d) * side; val x = (d dot u).coerceIn(0.14 * l, 0.86 * l); return a + u * x + u.left * (side * h.coerceIn(0.16 * l, 0.44 * l)) }
    /** As far as the figure can ever reach. */
    fun reach(a: P, c: P, side: Double): List<List<P>> { val u = (c - a).unit; val l = (c - a).len; return listOf(listOf(0.2, 0.8).flatMap { x -> listOf(side, -side).map { a + u * (x * l) + u.left * (it * 0.44 * l) } }) }
}
