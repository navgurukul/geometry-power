package org.navgurukul.geometry.core.geo

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Something to prove: a figure, what is given and the goal. [route] is the shortest proof found, and no given is wasted. The picture may be more regular than what is given (a point may stand in the middle of a side without anyone saying so): judge claims with `Reasoner(given, figure).check`. [kind] names the figure it grew from. */
class Riddle(val figure: Figure, val given: List<Fact>, val goal: Fact, val route: Route, val kind: String) { val steps get() = route.size
    override fun toString() = "$kind: given ${given.joinToString("; ").ifEmpty { "nothing but the figure" }}. Show that $goal.\n$route" }

/** Makes things to prove from schoolbook figures: some facts are given, the reasoner works out all that follows, and a goal of the wanted depth is picked. */
object Riddles {
    private class Seed(val figure: Figure, vararg given: String) { val given = given.map { Fact.read(it)!! } }

    /** A riddle whose shortest proof has [steps] steps (small ones not counted) using only [rules], from one of the figures in [from]. Null when a few throws gave none, which is likely when [rules] are few or [steps] many. */
    fun make(rng: Random, steps: Int, rules: Set<Reason> = Reason.all, from: Collection<String> = kinds, tries: Int = 24): Riddle? { val pool = from.filter { it in seeds }; if (steps < 1 || pool.isEmpty()) return null
        repeat(tries) { val kind = pool.random(rng); val (fig, all) = figure(rng, kind); if (fig.room() < 0.5) return@repeat
            val r = Reasoner(all, fig, rules); var looked = 0
            for (goal in r.near(steps).filter { asks(it, all) && it.holds(fig, 1e-6) && !(it is Similar && Congruent(it.x, it.y).holds(fig)) }.shuffled(rng)) { if (looked++ > 3) break; val first = r.routes(goal, 1).firstOrNull() ?: continue; if (first.size != steps) continue
                var need = all; var best = first; for (g in all.shuffled(rng)) Reasoner(need - g, fig, rules).routes(goal, 1).firstOrNull()?.let { need = need - g; best = it }
                if (best.size == steps) return Riddle(fig, need, goal, best, kind) } }
        return null }
    /** A schoolbook figure of this kind, in a new shape and with new letters, and everything given with it. */
    fun figure(rng: Random, kind: String): Pair<Figure, List<Fact>> = seeds.getValue(kind)(rng, names(rng)).let { it.figure.turned(rng.nextInt(24) * 15.0 + 5) to it.given }
    /** Worth asking: not a given in other words, and of a sort that can be seen in the figure. */
    private fun asks(f: Fact, given: List<Fact>) = f !in given && (f is SameLength || f is SameAngle || f is AngleIs || f is LengthIs || f is Parallel || f is SquareOn || f is Midpoint || f is Congruent || f is Similar || f is Parallelogram)
    private fun names(rng: Random): List<String> { val s = listOf("ABCDEFGH", "PQRSTUVW", "GHJKLNPQ", "DEFGHJKL", "KLNPQRST").random(rng).map { "$it" }; return if (rng.nextInt(3) == 0) s.take(4).shuffled(rng) + s.drop(4) else s }
    private operator fun List<String>.component6() = this[5]

    private fun fives(rng: Random, lo: Int, hi: Int) = rng.nextInt(lo / 5, hi / 5 + 1) * 5
    private fun three(rng: Random, a: String, b: String, c: String): Figure { while (true) { val w = 5 + rng.nextInt(4); val f = Figure.of(b + c + a, P(0, 0), P(w, rng.nextInt(-1, 2)), P(rng.nextInt(1, w), 3 + rng.nextInt(4))); if (f.room() > 1) return f } }
    /** Two equal sides from the top, [a]. */
    private fun tent(rng: Random, a: String, b: String, c: String) = Figure().free(a, 0, 0).free(b, -2 - rng.nextInt(2), -5).ray("half", a, b, 15.0 + rng.nextInt(20)).flip(c, b, "half").face(a + b + c)
    /** A circle round O with points on it, at these many degrees. */
    private fun ring(vararg on: Pair<String, Double>) = on.drop(1).fold(Figure().free("O", 0, 0).free(on[0].first, P.polar(5.0, on[0].second)).circle("k", "O", on[0].first)) { f, (p, d) -> f.on(p, "k", d) }

    private val seeds: Map<String, (Random, List<String>) -> Seed> = linkedMapOf(
        "crossing" to { rng, (a, b, c, d, e) -> val x = fives(rng, 30, 80); val y = fives(rng, 25, 60)
            Seed(Figure().free(a, -5, 0).free(b, 5, 0).on("O", a + b, 0.4 + rng.nextDouble() * 0.2).ray("l", "O", b, x.toDouble()).on(c, "l", 0.8).on(d, "l", -0.7).ray("m", "O", c, y.toDouble()).on(e, "m", 0.8).join(a + b, c + d, "O$e"), "∠${b}O$c = $x", "∠${c}O$e = $y") },
        "rails" to { rng, (a, b, c, d, e, g) -> val x = fives(rng, 50, 130)
            Seed(Figure().free(a, 0, 0).free(b, 7, 0).on(e, a + b, 0.3 + rng.nextDouble() * 0.2).ray("l", e, b, x.toDouble()).on(g, "l", if (rng.nextBoolean()) 0.9 else -0.9).parallel("m", g, a + b).on(c, "m", -0.35).on(d, "m", 0.5).on("X", "l", 1.6).on("Y", "l", -1.6).join(a + b, c + d, "XY"), "$a$b ∥ $c$d", "∠$b${e}X = $x") },
        "roof" to { rng, (a, b, c, d, e) -> Seed(three(rng, a, b, c).parallel("l", a, b + c).on(d, "l", -0.6).on(e, "l", 0.6).join(d + e), "$d$e ∥ $b$c") },
        "tent" to { rng, (a, b, c, d) -> val t = tent(rng, a, b, c); when (rng.nextInt(3)) { 0 -> Seed(t.mid(d, b + c).join(a + d), "$a$b = $a$c", "$d mid $b$c"); 1 -> Seed(t.halve("h", b + a + c).meet(d, "h", b + c).join(a + d), "$a$b = $a$c", "∠$b$a$d = ∠$d$a$c"); else -> Seed(t.foot(d, a, b + c).join(a + d), "$a$b = $a$c", "$a$d ⟂ $b$c") } },
        "tent-numbers" to { rng, (a, b, c, d) -> val x = fives(rng, 20, 80); Seed(Figure().free(a, 0, 0).free(b, -2, -5).copy(c, a, b, a + b, x.toDouble()).on(d, b + c, 1.5).face(a + b + c).join(b + d, a + d), "$a$b = $a$c", "∠$b$a$c = $x") },
        "wings" to { rng, (a, b, c, d, e) -> val t = 0.3 + rng.nextDouble() * 0.3; Seed(tent(rng, a, b, c).on(d, a + b, t).on(e, a + c, t).join(b + e, c + d), "$a$b = $a$c", "$a$d = $a$e") },
        "heights" to { rng, (a, b, c, d, e) -> Seed(tent(rng, a, b, c).foot(d, b, a + c).foot(e, c, a + b).join(b + d, c + e), "$a$b = $a$c", "$b$d ⟂ $a$c", "$c$e ⟂ $a$b") },
        "kite" to { rng, (a, b, c, d) -> Seed(Figure().free(a, 0, 0).free(c, 8, 1).free(b, 2 + rng.nextInt(4), 3).flip(d, b, a + c).meet("M", a + c, b + d).face(a + b + c + d).join(a + c, b + d), "$a$b = $a$d", "$c$b = $c$d") },
        "leaning" to { rng, (a, b, c, d) -> val g = Figure().free(a, 0, 0).free(b, 6 + rng.nextInt(2), rng.nextInt(2)).free(d, 1 + rng.nextInt(3), 3 + rng.nextInt(2)).slide(c, d, a, b).meet("M", a + c, b + d).face(a + b + c + d).join(a + c, b + d)
            when (rng.nextInt(5)) { 0 -> Seed(g, "$a$b ∥ $d$c", "$a$d ∥ $b$c"); 1 -> Seed(g, "$a$b = $d$c", "$a$d = $b$c"); 2 -> Seed(g, "$a$b ∥ $d$c", "$a$b = $d$c"); 3 -> Seed(g, "M mid $a$c", "M mid $b$d"); else -> Seed(g, "$a$b$c$d parallelogram") } },
        "leaning-pieces" to { rng, (a, b, c, d, e, g) -> val t = 0.25 + rng.nextDouble() * 0.15; Seed(Figure().free(a, 0, 0).free(b, 7, 0).free(d, 2, 4).slide(c, d, a, b).on(e, a + c, t).on(g, a + c, 1 - t).face(a + b + c + d).join(a + c, b + e, d + g), "$a$b$c$d parallelogram", "$a$e = $c$g") },
        "halfway" to { rng, (a, b, c, d, e) -> Seed(three(rng, a, b, c).mid(d, a + b).mid(e, a + c).join(d + e), "$d mid $a$b", "$e mid $a$c") },
        "halfway-turned" to { rng, (a, b, c, d, e, g) -> Seed(three(rng, a, b, c).mid(d, a + b).mid(e, a + c).spin(g, d, e, 180.0).join(d + g, c + g), "$d mid $a$b", "$e mid $a$c", "$e mid $d$g") },
        "bow" to { rng, (a, b, c, d) -> Seed(Figure().free(a, 0, 0).free(b, 5 + rng.nextInt(3), 0).free(d, 6 + rng.nextInt(3), 4 + rng.nextInt(2)).mid("M", a + d).spin(c, b, "M", 180.0).join(a + b, c + d, a + d, b + c), "M mid $a$d", listOf("$a$b ∥ $c$d", "M mid $b$c").random(rng)) },
        "halver" to { rng, (a, b, c, d, e) -> Seed(three(rng, a, b, c).halve("h", a + b + c).meet(d, "h", a + c).parallel("l", d, b + c).meet(e, "l", a + b).join(b + d, d + e), "∠$a$b$d = ∠$d$b$c", "$d$e ∥ $b$c") },
        "nested" to { rng, (a, b, c, d, e) -> Seed(three(rng, a, b, c).on(d, a + b, listOf(0.4, 0.5, 0.6).random(rng)).parallel("l", d, b + c).meet(e, "l", a + c).join(d + e), "$d$e ∥ $b$c") },
        "nested-lengths" to { rng, (a, b, c, d, e) -> val k = rng.nextInt(2, 4); val p = rng.nextInt(2, 5); val q = rng.nextInt(3, 6)
            Seed(Figure().free(a, 0, 0).at(b, a, 1.0 * p * k, 230.0).at(c, a, 1.0 * q * k, 290.0).on(d, a + b, 1.0 / k).on(e, a + c, 1.0 / k).face(a + b + c).join(d + e), "$d$e ∥ $b$c", "$a$d = $p", "$a$b = ${p * k}", "$a$e = $q") },
        "square-height" to { rng, (a, b, c, d) -> Seed(Figure().free(a, 0, 0).free(b, 0, 5).square("s", a, a + b).on(c, "s", 1.2 + rng.nextDouble() * 0.4).foot(d, a, b + c).face(a + b + c).join(a + d), "∠$b$a$c = 90", "$a$d ⟂ $b$c") },
        "two-square-corners" to { rng, (a, b, c, d) -> val (x, y, z) = listOf(listOf(3, 4, 12), listOf(9, 12, 8), listOf(12, 9, 20), listOf(12, 16, 15), listOf(4, 3, 12), listOf(8, 6, 24)).random(rng)
            Seed(Figure().free(b, 0, 0).at(a, b, x.toDouble(), 90.0).at(c, b, y.toDouble(), 0.0).at(d, a, c, z.toDouble(), 90.0).join(a + b, b + c, a + c, a + d, c + d), "∠$a$b$c = 90", "∠$c$a$d = 90", "$a$b = $x", "$b$c = $y", "$a$d = $z") },
        "half-circle" to { rng, (a, b, c) -> val x = fives(rng, 25, 65); Seed(ring(a to 0.0, c to 2.0 * x).again(b, "k", a, "O").face(a + b + c).join("O$c"), "∠$a$b$c = $x") },
        "centre" to { rng, (a, b, c, d) -> val x = fives(rng, 60, 140) / 10 * 10; Seed(ring(a to 0.0, b to 1.0 * x, c to x + 50.0 + rng.nextInt(40), d to 340.0 - rng.nextInt(40)).join("O$a", "O$b", c + a, c + b, d + a, d + b, a + b), "∠${a}O$b = $x") },
        "in-a-circle" to { rng, (a, b, c, d, e) -> val x = fives(rng, 60, 110); Seed(ring(a to 0.0, b to 60.0, c to 60.0 + x + rng.nextInt(-15, 16), d to 60.0 + 2 * x).face(a + b + c + d).on(e, a + b, 1.4).join(b + e), "∠$b$a$d = $x") },
        "chord" to { rng, (a, b, m) -> val g = ring(a to 0.0, b to 70.0 + rng.nextInt(60)); if (rng.nextBoolean()) Seed(g.mid(m, a + b).join(a + b, "O$m", "O$a", "O$b"), "$m mid $a$b") else Seed(g.foot(m, "O", a + b).join(a + b, "O$m", "O$a", "O$b"), "O$m ⟂ $a$b") },
        "equal-chords" to { rng, (a, b, c, d) -> val x = 50.0 + rng.nextInt(40); Seed(ring(a to 0.0, b to x, c to x + 60, d to 2 * x + 60).join(a + b, c + d, "O$a", "O$b", "O$c", "O$d"), if (rng.nextBoolean()) "$a$b = $c$d" else "∠${a}O$b = ∠${c}O$d") },
        "touching" to { rng, (p, s, t) -> val x = fives(rng, 40, 80); Seed(Figure().free("O", 0, 0).free(p, 3 / sin(x * PI / 360), 0.0).circle("k", "O", 3.0).touch(s, p, "k").touch(t, p, "k", 1).join(p + s, p + t, "O$s", "O$t", "O$p", s + t), "$p$s touches O", "$p$t touches O", "∠$s$p$t = $x") },
        "compass" to { rng, (a, b, p, q) -> Seed(Figure().free(a, -3, -0.5).free(b, 3, 0.5).mid("M", a + b).square("s", "M", a + b).on(p, "s", 0.5 + rng.nextDouble() * 0.3).on(q, "s", -0.4 - rng.nextDouble() * 0.3).join(a + b, p + q, a + p, b + p, a + q, b + q), "$a$p = $b$p", "$a$q = $b$q") })
    /** The figures riddles grow from. */
    val kinds: Set<String> = seeds.keys
}
