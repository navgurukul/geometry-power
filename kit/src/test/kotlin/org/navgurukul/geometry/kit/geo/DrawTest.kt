package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.navgurukul.geometry.core.geo.*
import org.navgurukul.geometry.kit.Ella
import kotlin.math.roundToInt
import kotlin.random.Random

class DrawTest : Pics() {
    /** A sheet of drawings, two to a row. */
    private fun sheet(name: String, high: Int = 168, wide: Int = 2, drawings: List<DrawScope.(Names) -> Unit>) {
        put { Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(8.dp)) { drawings.chunked(wide).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { r.forEach { d ->
            val n = rememberNames(); Canvas(Modifier.weight(1f).height(high.dp).clip(RoundedCornerShape(18.dp)).background(Ella.white)) { d(n) } } } } } }
        shoot(name) }
    private fun DrawScope.fit(vararg ps: P, pad: Int = 30) = Plot.fit(ps.asList(), size, pad.dp.toPx())
    private fun tri(r: Random): List<P> { while (true) { val t = List(3) { P(r.nextDouble() * 8, r.nextDouble() * 6) }; if (corners(t).min() > 16) return t } }

    @Test fun triangles() { val r = Random(5); val kinds = listOf(listOf(P(0, 0), P(6, 0), P(2, 4)), listOf(P(0, 0), P(4, 0), P(0, 3)), regular(3, r = 3.0), listOf(P(0, 0), P(9, 1), P(2, 2)), regular(3, r = 3.0, from = 270.0), tri(r), tri(r), tri(r))
        sheet("triangles", drawings = kinds.mapIndexed { i, t -> { n -> val (a, b, c) = t; val p = fit(a, b, c)
            area(p, t, listOf(Ella.purple, Ella.blue, Ella.sun, Ella.green)[i % 4].copy(alpha = 0.13f))
            corner(p, b, a, c); corner(p, c, b, a, Ella.blue); corner(p, a, c, b, Ella.orange)
            side(p, a, b); side(p, b, c); side(p, c, a); for (q in t) dot(p, q)
            val s = corners(t).map { it.roundToInt() }
            names(p, n, name("A", a), name("B", b), name("C", c), inCorner("${s[0]}°", b, a, c), inCorner("${s[1]}°", c, b, a, color = Ella.blue), inCorner("${s[2]}°", a, c, b, color = Ella.orange)) } }) }
    @Test fun marks() = sheet("marks", drawings = listOf(
        { n -> val (a, b, c) = listOf(P(0, 0), P(6, 0), P(3, 4.6)); val p = fit(a, b, c); area(p, listOf(a, b, c)); corner(p, b, a, c, arcs = 2); corner(p, a, b, c, arcs = 2); side(p, a, b); side(p, b, c); side(p, c, a); ticks(p, a, c, 2); ticks(p, b, c, 2)
            names(p, n, name("P", a), name("Q", b), name("R", c), onSide("6 cm", a, b), onSide("5.5 cm", b, c)) },
        { n -> val q = listOf(P(0, 0), P(6, 0), P(8, 4), P(2, 4)); val p = fit(*q.toTypedArray()); area(p, q, Ella.blue.copy(alpha = 0.13f)); for (i in 0..3) side(p, q[i], q[(i + 1) % 4]); arrows(p, q[0], q[1]); arrows(p, q[2], q[3]); arrows(p, q[1], q[2], 2); arrows(p, q[3], q[0], 2); names(p, n, name("A", q[0]), name("B", q[1]), name("C", q[2]), name("D", q[3]), inside("24 cm²", q)) },
        { n -> val a = P(0, 0); val b = P(7, 1); val c = P(1, 5); val d = P(6, -3); val p = fit(a, b, c, d); val x = meet(a, b, c, d)!!; corner(p, b, x, c); corner(p, a, x, d); corner(p, c, x, a, Ella.blue, arcs = 2); line(p, a, b, arrows = true); line(p, c, d, arrows = true); dot(p, x); names(p, n, name("O", x), inCorner("${angle(b, x, c).roundToInt()}°", b, x, c), inCorner("x", c, x, a, color = Ella.blue)) },
        { n -> val a = P(0, 0); val b = P(8, 0); val c = P(0, 3.4); val d = P(8, 3.4); val p = fit(a, b, c, d); val u = P(2, -1); val v = P(6, 5); line(p, a, b, Ella.ink); line(p, c, d); line(p, u, v, Ella.purple); arrows(p, a, b, at = 0.85); arrows(p, c, d, at = 0.15); val x = meet(a, b, u, v)!!; val y = meet(c, d, u, v)!!; corner(p, b, x, y); corner(p, d, y, v); dot(p, x); dot(p, y); names(p, n, name("X", x), name("Y", y), inCorner("56°", b, x, y), inCorner("?", d, y, v)) },
        { n -> val a = P(0, 0); val b = P(5, 0); val c = P(1.2, 3.6); val f = foot(c, a, b); val t = listOf(a, b, c); val p = fit(a, b, c, pad = 34); area(p, t, Ella.sun.copy(alpha = 0.2f)); corner(p, c, f, b, Ella.ink); side(p, c, f, Ella.purple, dash = true); shape(p, t, fill = null); dot(p, f, open = true); val m = measure(p, b, a); names(p, n, name("A", a), name("B", b), name("C", c), name("D", f), onSide("5 cm", m.first, m.second, c), onSide("h", c, f, a, Ella.purpleDark)) },
        { n -> val o = P(0, 0); val a = P(3, 0); val b = P.polar(3.0, 130.0); val p = fit(P(-3, -3), P(3, 3), pad = 20); corner(p, a, o, b, Ella.pink, reflex = true); corner(p, a, o, b); ray(p, o, a, arrow = true); ray(p, o, b, arrow = true); dot(p, o); names(p, n, name("O", o), inCorner("130°", a, o, b), inCorner("230°", a, o, b, true, Ella.missText)) },
        { n -> val c = Circle(P(0, 0), 3.0); val p = fit(P(-3, -3), P(3, 3), pad = 24); ring(p, c, fill = Ella.blue.copy(alpha = 0.1f)); val a = c.at(35.0); val b = c.at(160.0); val d = c.at(280.0); side(p, c.c, a, Ella.purple); side(p, b, d); side(p, d, a); arc(p, c, 35.0, 125.0, Ella.orange, 5.dp); corner(p, b, d, a); for (q in listOf(c.c, a, b, d)) dot(p, q); names(p, n, name("O", c.c), name("A", a), name("B", b), name("C", d), onSide("3", c.c, a), inCorner("63°", b, d, a)) },
        { n -> val s = listOf(P(0, 0), P(4, 0), P(4, 3), P(0, 3)); val u = listOf(P(2, 1), P(6, 1), P(6, 4), P(2, 4)); val p = fit(P(0, 0), P(6, 4)); grid(p); area(p, s, Ella.blue.copy(alpha = 0.18f)); area(p, u, Ella.sun.copy(alpha = 0.25f)); hatch(p, listOf(P(2, 1), P(4, 1), P(4, 3), P(2, 3))); shape(p, s, fill = null); shape(p, u, fill = null); names(p, n, inside("4", listOf(P(2, 1), P(4, 1), P(4, 3), P(2, 3))), onSide("4", s[0], s[1], P(2, 2)), onSide("3", s[0], s[3], P(2, 2))) }))

    /** Beside each other: the usual round joins and dots, and truly sharp corners. In the last two one corner really is rounded, and shows only when drawn sharp. */
    @Test fun sharpCorners() { val f = Figure.of("ABC", P(0, 0), P(6, 0), P(1.2, 4)); val thin = Figure.of("ABC", P(0, 0), P(8, 0.4), P(7, 2)); val c = f.ps("ABC"); val filed = listOf(c[0], c[1]) + (0..6).map { t -> val a = c[2] + (c[1] - c[2]).unit * 0.35; val b = c[2] + (c[0] - c[2]).unit * 0.35; val k = t / 6.0; along(along(a, c[2], k), along(c[2], b, k), k) }
        sheet("sharp", drawings = listOf({ figure(fit(*c.toTypedArray()), f) }, { insides(fit(*c.toTypedArray()), f); figure(fit(*c.toTypedArray()), f, sharp = true) }, { figure(fit(*thin.ps("ABC").toTypedArray()), thin) }, { figure(fit(*thin.ps("ABC").toTypedArray()), thin, sharp = true) }, { shape(fit(*c.toTypedArray()), filed, width = 5.dp) }, { shape(fit(*c.toTypedArray()), filed, width = 5.dp, sharp = true) })) }
    @Test fun crowded() = sheet("crowded", high = 340, wide = 1, drawings = listOf(
        { n -> val c = Circle(P(0, 0), 4.0); val a = c.at(80.0); val b = c.at(205.0); val d = c.at(-20.0); val p = fit(P(-4, -4), P(4, 4)); val t = listOf(a, b, d); ring(p, c, Ella.blue)
            area(p, t); corner(p, b, a, d, Ella.orange); corner(p, a, b, d); corner(p, a, d, b, Ella.blue); val m = mid(a, b); val m2 = mid(b, d); val m3 = mid(a, d); side(p, a, m2, Ella.muted, Nib.thin); side(p, b, m3, Ella.muted, Nib.thin); side(p, d, m, Ella.muted, Nib.thin); val g = centroid(t); side(p, c.c, a, Ella.purple, Nib.thin, true); side(p, c.c, b, Ella.purple, Nib.thin, true); side(p, c.c, d, Ella.purple, Nib.thin, true)
            shape(p, t, fill = null); ticks(p, a, m); ticks(p, m, b); ticks(p, b, m2, 2); ticks(p, m2, d, 2); for (q in t + listOf(m, m2, m3, g, c.c)) dot(p, q)
            names(p, n, name("A", a), name("B", b), name("C", d), name("F", m), name("D", m2), name("E", m3), name("G", g), name("O", c.c), inCorner("67°", b, a, d, color = Ella.orange), inCorner("50°", a, b, d), inCorner("63°", a, d, b, color = Ella.blue), onSide("7.1 cm", a, b, c.c), onSide("7.4 cm", b, d, c.c), onSide("6.1 cm", a, d, c.c)) },
        { n -> val q = regular(5, r = 4.0); val p = fit(*q.toTypedArray()); area(p, q, Ella.green.copy(alpha = 0.12f)); for (i in 0..4) corner(p, q[(i + 1) % 5], q[i], q[(i + 2) % 5], Ella.orange); for (i in 0..4) side(p, q[i], q[(i + 2) % 5], Ella.purple, Nib.thin); shape(p, q, fill = null); val xs = (0..4).map { meet(q[it], q[(it + 2) % 5], q[(it + 1) % 5], q[(it + 3) % 5])!! }; for (x in q + xs) dot(p, x); names(p, n, q.mapIndexed { i, x -> name("ABCDE"[i] + "", x) } + xs.mapIndexed { i, x -> name("PQRST"[i] + "", x, Ella.purpleDark) } + (0..4).map { inCorner("36°", q[(it + 1) % 5], q[it], q[(it + 2) % 5], color = Ella.orange) }) }))
    @Test fun paper() = sheet("paper", high = 340, wide = 1, drawings = listOf(
        { n -> val p = Plot.fit(listOf(P(-6, -5), P(6, 5)), size, 6f); grid(p); axes(p, n.set); val t = listOf(P(-4, -2), P(3, -3), P(1, 4)); shape(p, t, Ella.purpleDark); for (q in t) dot(p, q, Ella.purpleDark); names(p, n, name("A(−4, −2)", t[0], size = 15f), name("B(3, −3)", t[1], size = 15f), name("C(1, 4)", t[2], size = 15f), onSide("√53", t[1], t[2], t[0])) },
        { n -> val p = Plot.fit(listOf(P(0, 0), P(8, 6)), size, 40f); val a = P(1, 1); val b = P(7, 2); val c = P(3, 5.5); glow(p, a, b); side(p, a, b); side(p, b, c, upTo = 0.6f); side(p, a, c, dash = true); dot(p, a, Ella.purple, grip = true); dot(p, b, Ella.pink, grip = true); dot(p, c, open = true); arrow(p, P(5, 5), P(7, 4)); names(p, n, name("A", a), name("B", b), name("C", c), near("slide", P(6, 4.5), 45.0), onSide("${bar("AB")} = 6.1", a, b)) }))
}
