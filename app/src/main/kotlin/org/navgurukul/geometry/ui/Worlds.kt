package org.navgurukul.geometry.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.geo.regular
import org.navgurukul.geometry.core.geo.spin
import org.navgurukul.geometry.core.learn.Life
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.area
import org.navgurukul.geometry.kit.geo.arrow
import org.navgurukul.geometry.kit.geo.arrows
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks

/** One true thing about the geometry in each part of life. The drawing in [world] shows just that, to scale. */
internal fun truth(l: Life) = when (l) {
    Life.COOKING -> "The rim of a pan is the 'same distance' from the middle, all the way round."
    Life.SPORT -> "Four 'square corners' make a pitch fair. Both ends come out the same width."
    Life.MONEY -> "Every bank card is the 'same rectangle'. So every machine can take it."
    Life.SHOP -> "Four 'square corners' meet and leave no gap. That is why cartons stack."
    Life.MUSIC -> "Press a string 'halfway' and it sings the same note, higher."
    Life.FARM -> "The rows never meet, however long the field. They are 'parallel'."
    Life.GAMES -> "Fold a kite down the middle and the two sides 'match'."
    Life.TRAVEL -> "Every spoke is the 'same length'. That keeps the ride smooth."
    Life.BUILD -> "One slanted bar and the gate can't sag. 'Triangles' hold their shape."
    Life.PHONE -> "Turn your phone and it is still the 'same shape'. Only the way it faces has changed."
    Life.NATURE -> "Three corners of '120°' fill the space round a point. So a honeycomb has no gaps."
    Life.SCIENCE -> "Light leaves a mirror at the 'same angle' it came in."
    Life.ART -> "One shape, 'slid along' again and again, makes the whole border."
}

private val NIGHT = Color(0xFF33323F)
/** Something from that part of life in a square, 100 steps each way. [t] from 0 to 1 draws the geometry over it. */
internal fun DrawScope.world(l: Life, t: Float) {
    val plot = Plot(Rect(Offset.Zero, size), Span(P(0, 0), P(100, 100))); val u = size.minDimension / 100; val w: Dp = (if (size.minDimension > 200.dp.toPx()) 3.5f else 1.5f).dp; val on = t > 0.01f; val done = t > 0.95f; val hi = Ella.sun
    fun at(x: Double, y: Double) = plot.at(P(x, y))
    fun box(x: Double, y: Double, ww: Double, h: Double, c: Color, r: Float = 0f) = drawRoundRect(c, at(x, y + h), Size(ww.toFloat() * u, h.toFloat() * u), CornerRadius(r * u))
    fun disc(x: Double, y: Double, r: Double, c: Color) = drawCircle(c, r.toFloat() * u, at(x, y))
    fun bar(a: P, b: P, thick: Float, c: Color, cap: StrokeCap = StrokeCap.Round) = drawLine(c, plot.at(a), plot.at(b), thick * u, cap)
    fun grow(a: P, b: P, c: Color = hi) { if (on) side(plot, a, b, c, w, upTo = t) }
    when (l) {
        Life.COOKING -> { drawRect(Color(0xFFFFE3C7)); val c = P(44, 50); bar(P(66, 63), P(95, 81), 9f, Color(0xFF7A4A2B)); disc(44.0, 47.0, 35.0, Color(0x22000000)); disc(44.0, 50.0, 35.0, Color(0xFF4A4957)); disc(44.0, 50.0, 30.0, NIGHT); disc(44.0, 50.0, 22.0, Color(0xFFF1CD91))
            for ((x, y) in listOf(36 to 58, 50 to 62, 55 to 45, 40 to 40, 47 to 52, 31 to 48)) disc(x.toDouble(), y.toDouble(), 2.1, Color(0xFFD29A50))
            for (a in listOf(118.0, 235.0, 352.0)) { val e = c + P.polar(35.0, a); grow(c, e, Ella.purple); if (done) ticks(plot, c, e, 1, Ella.pink, 0.62) }; if (on) dot(plot, c, Ella.purpleDark) }
        Life.SPORT -> { drawRect(Color(0xFF6FB944)); for (i in 0..3) box(6 + i * 22.0, 22.8, 11.0, 54.4, Color(0x18FFFFFF)); val a = P(6, 22.8); val b = P(94, 22.8); val c = P(94, 77.2); val d = P(6, 77.2); val chalk = Color(0xE6FFFFFF); shape(plot, listOf(a, b, c, d), chalk, null, w * 0.7f)
            side(plot, P(50, 22.8), P(50, 77.2), chalk, w * 0.7f); ring(plot, Circle(P(50, 50), 7.7), chalk, w * 0.7f); for (s in listOf(6.0 to 1, 94.0 to -1)) shape(plot, listOf(P(s.first, 33.1), P(s.first + s.second * 13.8, 33.1), P(s.first + s.second * 13.8, 66.9), P(s.first, 66.9)), chalk, null, w * 0.7f)
            if (on) { val q = listOf(a, b, c, d); for (i in 0..3) if (t > i * 0.22f) corner(plot, q[(i + 3) % 4], q[i], q[(i + 1) % 4], Ella.purpleDark, size = (24 * size.minDimension / 320.dp.toPx()).dp); if (done) { ticks(plot, a, d, 1, Ella.pink); ticks(plot, b, c, 1, Ella.pink) } } }
        Life.MONEY -> { drawRect(Ella.lilac); val r = listOf(P(0, 0), P(66, 0), P(66, 41.6), P(0, 41.6)); val back = r.map { spin(it + P(24, 42), P(57, 62.8), 16.0) }; val front = r.map { spin(it + P(10, 14), P(43, 34.8), -7.0) }
            area(plot, back, Ella.blue); for (k in 0..2) side(plot, along(back[0], back[3], 0.24 + k * 0.1), along(back[1], back[2], 0.24 + k * 0.1), Color(0x33FFFFFF), w); area(plot, front, Ella.purpleDark); fun f(x: Double, y: Double) = front[0] + (front[1] - front[0]) * x + (front[3] - front[0]) * y
            area(plot, listOf(f(0.1, 0.56), f(0.25, 0.56), f(0.25, 0.76), f(0.1, 0.76)), Color(0xFFFFD36B)); for (k in 0..3) bar(f(0.1 + k * 0.21, 0.34), f(0.24 + k * 0.21, 0.34), 1.7f, Color(0xCCFFFFFF)); bar(f(0.1, 0.17), f(0.48, 0.17), 1.4f, Color(0x99FFFFFF))
            for (q in listOf(back, front)) for (i in 0..3) { grow(q[i], q[(i + 1) % 4]); if (done) ticks(plot, q[i], q[(i + 1) % 4], 1 + i % 2, Ella.pink, if (q === back && i == 3) 0.75 else if (q === back && i == 0) 0.9 else 0.5) } }
        Life.SHOP -> { drawRect(Color(0xFFE4ECFB)); box(0.0, 0.0, 100.0, 12.0, Color(0xFFBFCBE6)); for (r in 0..2) for (k in 0..2) if (r < 2 || k < 2) { val x = 11 + k * 26.0; val y = 12 + r * 26.0; box(x, y, 26.0, 26.0, if ((r + k) % 2 == 0) Color(0xFFD9A566) else Color(0xFFCB9350)); shape(plot, listOf(P(x, y), P(x + 26, y), P(x + 26, y + 26), P(x, y + 26)), Color(0xFF9A6A30), null, w * 0.5f); box(x + 11, y + 12, 4.0, 14.0, Color(0x55FFFFFF)) }
            val m = P(37, 38); val arms = listOf(P(63, 38), P(37, 64), P(11, 38), P(37, 12)); if (on) for (i in 0..3) if (t > i * 0.22f) corner(plot, arms[i], m, arms[(i + 1) % 4], Ella.purple, size = (26 * size.minDimension / 320.dp.toPx()).dp); if (on) { for (a in arms) side(plot, m, a, Ella.purpleDark, w, upTo = t); dot(plot, m, Ella.pink) } }
        Life.MUSIC -> { drawRect(Color(0xFFFFE9D4)); disc(74.0, 50.0, 23.0, Color(0xFFC77B33)); disc(60.0, 50.0, 17.0, Color(0xFFC77B33)); disc(74.0, 50.0, 20.0, Color(0xFFDD9145)); disc(61.0, 50.0, 14.0, Color(0xFFDD9145)); disc(65.0, 50.0, 7.5, NIGHT); box(2.0, 44.0, 7.0, 12.0, Color(0xFF6B3F1F), 2f); box(8.0, 45.5, 50.0, 9.0, Color(0xFF7A4A2B)); box(84.0, 43.0, 3.0, 14.0, Color(0xFF6B3F1F))
            // Frets where they truly are: each leaves 2^(−1/12) of the string before it.
            for (n in 1..14) { val x = 8 + 77 * (1 - Math.pow(2.0, -n / 12.0)); side(plot, P(x, 45.5), P(x, 54.5), Color(0xFFE8D7B8), w * 0.45f) }; val a = P(8, 50); val b = P(85, 50); val m = mid(a, b); side(plot, a, b, Color(0xFFF7F2E6), w * 0.6f)
            if (on) { grow(m, a, Ella.purple); grow(m, b, Ella.purple); if (done) { ticks(plot, a, m); ticks(plot, m, b) }; for (e in listOf(a, b)) dot(plot, e, Ella.purpleDark); dot(plot, m, Ella.pink, grip = size.minDimension > 200.dp.toPx()) } }
        Life.FARM -> { drawRect(Color(0xFFB98153)); val d = P.polar(1.0, 24.0); val n = d.left
            for (i in -5..5) { val c = P(50, 50) + n * (i * 13.0); bar(c - d * 90.0, c + d * 90.0, 6.5f, Color(0xFFA06B3F)); for (k in -8..8) { val p = c + d * (k * 8.0 + i % 2 * 3); disc(p.x, p.y, 2.7, Color(0xFF5FA22E)); disc(p.x + 0.7, p.y + 0.8, 1.3, Color(0xFF9AD45F)) } }
            for (i in listOf(-1, 1)) { val c = P(50, 50) + n * (i * 13.0); grow(c - d * 70.0, c + d * 70.0); if (done) arrows(plot, c - d * 12.0, c + d * 12.0, 1, Ella.white) } }
        Life.GAMES -> { drawRect(Color(0xFFCFE6FF)); for ((x, y) in listOf(16 to 78, 80 to 22)) { disc(x.toDouble(), y.toDouble(), 6.0, Ella.white); disc(x + 7.0, y - 1.0, 5.0, Ella.white); disc(x - 7.0, y - 1.5, 4.2, Ella.white) }
            val k = listOf(P(50, 90), P(76, 64), P(50, 24), P(24, 64)).map { spin(it, P(50, 58), -16.0) }; val m = org.navgurukul.geometry.core.geo.foot(k[1], k[0], k[2]); area(plot, listOf(k[0], k[1], m), Ella.pink); area(plot, listOf(k[1], k[2], m), Ella.orange); area(plot, listOf(k[2], k[3], m), Ella.pink); area(plot, listOf(k[3], k[0], m), Ella.orange)
            for (i in 0..3) { val p = k[2] + P(-3.0 + (i % 2) * 6, -4.0 - i * 5); val q = k[2] + P(-3.0 + ((i + 1) % 2) * 6, -4.0 - (i + 1) * 5); side(plot, if (i == 0) k[2] else p, q, Ella.purpleDark, w * 0.6f) }
            if (on) { side(plot, k[0], k[2], Ella.purpleDark, w, dash = true, upTo = t); for (i in 0..3) grow(k[i], k[(i + 1) % 4], Ella.purpleDark); if (done) { ticks(plot, k[0], k[1], 1, Ella.ink); ticks(plot, k[3], k[0], 1, Ella.ink); ticks(plot, k[1], k[2], 2, Ella.ink); ticks(plot, k[2], k[3], 2, Ella.ink) } } }
        Life.TRAVEL -> { drawRect(Color(0xFFE3F0D5)); box(0.0, 0.0, 100.0, 11.0, Color(0xFF8C8A99)); for (i in 0..4) box(4 + i * 21.0, 5.0, 11.0, 1.6, Color(0xCCFFFFFF)); val c = P(50, 50); disc(50.0, 50.0, 39.0, NIGHT); disc(50.0, 50.0, 34.0, Color(0xFFD8D6E2)); disc(50.0, 50.0, 31.5, Color(0xFFE3F0D5)); for (i in 0 until 12) side(plot, c, c + P.polar(32.0, 7.0 + i * 30), Color(0xFF9C9AAB), w * 0.45f)
            for (a in listOf(37.0, 157.0, 277.0)) { val e = c + P.polar(32.0, a); grow(c, e, Ella.purple); if (done) ticks(plot, c, e, 1, Ella.pink) }; disc(50.0, 50.0, 4.5, Color(0xFF6E6C7C)); if (on) dot(plot, c, Ella.purpleDark) }
        Life.BUILD -> { drawRect(Color(0xFFDDEFFF)); box(0.0, 0.0, 100.0, 16.0, Color(0xFF8CC152)); for (x in listOf(5.0, 88.0)) box(x, 8.0, 7.0, 74.0, Color(0xFF7A4A2B), 1.5f); val a = P(15, 22); val b = P(85, 22); val c = P(85, 72); val d = P(15, 72); for (i in 0..5) box(17.5 + i * 11.4, 22.0, 8.0, 50.0, Color(0xFFD9A566)); val wood = Color(0xFFA8692F); bar(a, b, 6f, wood); bar(d, c, 6f, wood); bar(a, d, 6f, wood); bar(b, c, 6f, wood); bar(a, c, 6f, wood)
            if (on) { area(plot, listOf(a, c, d), hi.copy(alpha = 0.35f * t)); area(plot, listOf(a, b, c), Ella.purple.copy(alpha = 0.28f * t)); for ((p, q) in listOf(a to c, c to d, d to a, a to b, b to c)) grow(p, q, Ella.purpleDark); if (done) for (p in listOf(a, b, c, d)) dot(plot, p, Ella.purpleDark) } }
        Life.PHONE -> { drawRect(Color(0xFFE4ECFB)); val up = listOf(P(8, 23), P(34, 23), P(34, 77), P(8, 77)); val flat = up.map { spin(it, P(21, 50), 90.0) + P(47, 0) }; for (q in listOf(up, flat)) { val s = Span.of(q); box(s.lo.x, s.lo.y, s.w, s.h, NIGHT, 4f); box(s.lo.x + 2, s.lo.y + 2, s.w - 4, s.h - 4, Ella.lilac, 2.5f) }
            // The same picture on both screens, turned with the phone.
            fun hill(m: (P) -> P) { val o = m(P(21, 60)); disc(o.x, o.y, 5.0, Ella.orange); area(plot, listOf(P(10.5, 28), P(31.5, 28), P(23, 48)).map(m), Ella.green); area(plot, listOf(P(10.5, 28), P(23, 28), P(15, 40)).map(m), Ella.doneText) }; hill { it }; hill { spin(it, P(21, 50), 90.0) + P(47, 0) }
            for (q in listOf(up, flat)) for (i in 0..3) { grow(q[i], q[(i + 1) % 4], Ella.purple); if (done) ticks(plot, q[i], q[(i + 1) % 4], 1 + i % 2) } }
        Life.NATURE -> { drawRect(Color(0xFFFFD978)); val r = 17.0; val h = r * Math.sqrt(3.0); for (i in -1..4) for (j in -1..4) { val c = P(i * 1.5 * r + 8, j * h + (if (i % 2 == 0) 0.0 else h / 2) - 2); val x = regular(6, c, r, 0.0); area(plot, x, if ((i * 2 + j).mod(3) == 0) Color(0xFFF6A91B) else Color(0xFFFFBF3A)); shape(plot, x, Color(0xFFFFF0C2), null, w * 1.1f) }
            val c = P(33.5, h * 1.5 - 2); val v = c + P.polar(r, 0.0); val arms = listOf(180.0 - 60, 0.0, 240.0).map { v + P.polar(r, it) }; if (on) { for (i in 0..2) if (t > i * 0.3f) corner(plot, arms[i], v, arms[(i + 1) % 3], listOf(Ella.purple, Ella.pink, Ella.blue)[i], size = (24 * size.minDimension / 320.dp.toPx()).dp); for (a in arms) side(plot, v, a, Ella.purpleDark, w, upTo = t); dot(plot, v, Ella.purpleDark) } }
        Life.SCIENCE -> { drawRect(NIGHT); for ((x, y) in listOf(12 to 40, 30 to 92, 62 to 84, 90 to 50, 78 to 94, 48 to 70)) disc(x.toDouble(), y.toDouble(), 0.7, Color(0xAAFFFFFF)); val m = P(50, 24); box(12.0, 15.0, 76.0, 9.0, Color(0xFF8E9BC4)); box(12.0, 21.6, 76.0, 2.4, Color(0xFFDDE6FF)); val a = m + P.polar(62.0, 128.0); val b = m + P.polar(62.0, 52.0); val g = Color(0xFFFFF1A8)
            side(plot, a, m, g.copy(alpha = 0.35f), w * 2.6f); side(plot, m, b, g.copy(alpha = 0.35f), w * 2.6f); if (on) { corner(plot, a, m, P(12, 24), Ella.pink, size = (40 * size.minDimension / 320.dp.toPx()).dp); corner(plot, P(88, 24), m, b, Ella.pink, size = (40 * size.minDimension / 320.dp.toPx()).dp) }; side(plot, a, m, g, w); side(plot, m, b, g, w)
            val t0 = a + (a - m).unit * 9.0; bar(t0, a + (a - m).unit * 1.0, 8f, Color(0xFF9C9AAB), StrokeCap.Butt); bar(a + (a - m).unit * 1.5, a, 10f, Color(0xFFD8D6E2), StrokeCap.Butt); if (done) { arrow(plot, along(a, m, 0.3), along(a, m, 0.55), g, w); arrow(plot, along(m, b, 0.45), along(m, b, 0.7), g, w) } }
        Life.ART -> { drawRect(Color(0xFFB3154F)); box(0.0, 30.0, 100.0, 40.0, Color(0xFF7D0B36)); for (y in listOf(26.0, 71.0)) { box(0.0, y, 100.0, 3.0, Ella.sun); for (i in 0..24) disc(2 + i * 4.0, y + (if (y < 50) -2.5 else 5.5), 0.9, Ella.sun) }
            fun flower(x: Double, c: Color, d: Color) { for (k in 0..5) { val p = P(x, 50) + P.polar(6.4, 30.0 + 60 * k); disc(p.x, p.y, 3.4, c) }; disc(x, 50.0, 4.0, d); for (s in listOf(-1, 1)) area(plot, listOf(P(x - 4, 50 + s * 13.0), P(x + 4, 50 + s * 13.0), P(x, 50 + s * 18.5)), c) }
            val step = 24.0; for (i in -1..4) flower(2 + i * step, Color(0xFFFFC94D), Color(0xFFFF7A9E)); for (i in 0..4) area(plot, listOf(P(14 + i * step, 44.0), P(17 + i * step, 50.0), P(14 + i * step, 56.0), P(11 + i * step, 50.0)), Color(0xFF7FD1B9))
            if (on) for (i in 0..2) { val a = P(26 + i * step, 50); if (t > i * 0.3f) { ring(plot, Circle(a, 11.6), Ella.white, w * 0.8f, dash = true) }; if (i < 2 && t > i * 0.3f + 0.2f) arrow(plot, P(a.x, 65.5), P(a.x + step, 65.5).let { along(P(a.x, 65.5), it, 0.94) }, Ella.white, w) } }
    }
}
