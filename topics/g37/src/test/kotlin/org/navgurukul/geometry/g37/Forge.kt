package org.navgurukul.geometry.g37

import org.junit.Test
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.InRow
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.letters
import java.io.File
import kotlin.math.min
import kotlin.random.Random

/** Makes Bends.kt again after a model has changed: name a file in FORGE and run this one test. It does nothing otherwise. */
class Forge {
    @Test fun forge() { val to = System.getenv("G37_FORGE") ?: return; val out = StringBuilder(); val log = StringBuilder()
        for (m in Model.ALL) { val fig = m.figure(m.base).loose(); val rows = m.rows.map { InRow(letters(it)) }; val got = ArrayList<Bend>(); val rng = Random(37)
            log.append("${m.id}: ${m.facts.size} facts, ${m.rules.size} rules\n")
            val n = m.stones.size; val sets = (0 until (1 shl n)).sortedByDescending { Integer.bitCount(it) }
            for (s in sets) { val mask = s.toLong(); val c = m.closure(mask)
                for (g in m.stones) { if (g in c || got.any { (mask or m.seenMask) within it.holds && it.off[g] > 0.2 }) continue
                    val keep: List<Fact> = m.stones.filter { it in mask }.map { m.facts[it] } + rows; var best: Bend? = null; var most = 0.0; val names = letters(m.points)
                    repeat(if (got.any { (mask or m.seenMask) within it.holds && it.off[g] > Model.CLEAR }) 20 else 260) { k -> val by = fig.size * (0.06 + 0.24 * (k % 8) / 7.0); var f = fig; for (n1 in names) f = f.drag(n1, f[n1] + P.polar(by * rng.nextDouble(), rng.nextDouble() * 360)); val q = f.fit(keep, 60) ?: return@repeat
                        if (keep.any { !it.holds(q, 1e-7) } || !fig.sameLayout(q) || q.room() < 0.35) return@repeat; val ps = align(names.map { q[it] }, m.base); val b = m.measure(ps); val near = ps.indices.sumOf { ps[it] far m.base[it] } / ps.size / fig.size
                        if (facts(m, b)) return@repeat; val v = min(b.off[g], 0.45) / 0.45 + 0.7 * min(q.room(), 1.0) - 2.2 * near; if (b.off[g] > Model.CLEAR && v > most) { most = v; best = b } }
                    val b = best; if (b == null) { if (got.none { (mask or m.seenMask) within it.holds && it.off[g] > Model.CLEAR }) log.append("  unknown: ${m.stones.filter { it in mask }.joinToString("; ") { m.facts[it].say() }}  =>  ${m.facts[g].say()}\n") } else got += b } }
            // Fewer pictures do as well: drop each that another replaces.
            val need = ArrayList(got); for (b in got.sortedBy { java.lang.Long.bitCount(it.holds) }) { val rest = need - b; val same = sets.all { s -> m.stones.all { g -> val from = s.toLong() or m.seenMask; !(from within b.holds && b.off[g] > 0.2) || rest.any { from within it.holds && it.off[g] > 0.2 } } }; if (same) need -= b }
            log.append("  ${got.size} pictures, ${need.size} kept\n")
            out.append("    \"${m.id}\" to listOf(\n"); for (b in need) { out.append("        listOf(${b.ps.joinToString(", ") { p -> "P(${"%.5f".format(p.x)}, ${"%.5f".format(p.y)})" }}),\n") }; out.append("    ),\n") }
        File(to).writeText("package org.navgurukul.geometry.g37\n\nimport org.navgurukul.geometry.core.geo.P\n\n/** Pictures that break things, found by shaking each figure while some facts are held (Forge in the tests). LogicTest measures every one again. */\ninternal val BENDS: Map<String, List<List<P>>> = mapOf(\n$out)\n"); File("$to.log").writeText(log.toString()) }

    /** A fact that nearly holds makes a picture hard to read. */
    private fun facts(m: Model, b: Bend) = m.stones.any { it !in b.holds && b.off[it] < 0.07 }
    /** Turned and scaled to lie as nearly as it can on the even figure. */
    private fun align(ps: List<P>, on: List<P>): List<P> { val c = org.navgurukul.geometry.core.geo.centroid(ps); val e = org.navgurukul.geometry.core.geo.centroid(on); var re = 0.0; var im = 0.0; var n = 0.0
        for (i in ps.indices) { val p = ps[i] - c; val q = on[i] - e; re += p dot q; im += p cross q; n += p dot p }; val a = re / n; val b = im / n; return ps.map { val p = it - c; e + P(a * p.x - b * p.y, b * p.x + a * p.y) } }
}
