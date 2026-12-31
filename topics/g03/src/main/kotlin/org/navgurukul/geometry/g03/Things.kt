package org.navgurukul.geometry.g03

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.navgurukul.geometry.core.learn.Form
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Stage
import kotlin.random.Random

/**
 * Real things that open, from the learner's own world. [thing] is the name core's World uses, [lie] the usual direction of the first arm for an opening of t degrees.
 * The two lines of the corner always run along the thing's own edges or middles, so the drawing is as wide as it says.
 */
internal enum class Real(val thing: String, val ask: String, val range: IntRange, val lie: (Int) -> Double) {
    TONGS("a pair of tongs", "How far are the tongs open?", 10..40, { 20.0 - it / 2.0 }),
    KNEE("a knee bend", "How wide is the bend at the knee?", 60..170, { -105.0 }),
    LAPTOP("a laptop lid", "How far is the laptop open?", 70..135, { 0.0 }),
    STEP("a dancer's step", "How wide is the dancer's step?", 30..120, { -90.0 - it / 2.0 }),
    GATE("a gate", "How far has the gate swung open?", 10..120, { 0.0 }),
    FLIPPER("a pinball flipper", "How far did the flipper swing?", 20..60, { -28.0 }),
    DOOR("a car door", "How far is the car door open?", 20..70, { -90.0 }),
    LADDER("a step ladder", "How wide does the ladder stand?", 25..45, { -90.0 - it / 2.0 }),
    STAND("a phone stand", "How far is the phone stand open?", 45..80, { 0.0 }),
    BEAK("a bird's beak", "How wide is the beak open?", 10..50, { -it / 2.0 }),
    COMPASSES("a pair of compasses", "How far are the compasses open?", 10..90, { -90.0 - it / 2.0 }),
    EASEL("an easel", "How wide do the easel's legs stand?", 15..35, { -90.0 - it / 2.0 });

    /** The corner this thing makes when it is [t] degrees open, leaning a little by [lean]. */
    fun corner(t: Int, lean: Double = 0.0) = Corner(t, lie(t) + lean, 138, 138)
    /** All of the thing that has to be seen when it opens as wide as [c]. */
    fun fit(c: Corner): Fit { val f = reach(c.from, c.t.toDouble(), 146.0); val axis = c.from + c.t / 2.0; return when (this) { BEAK -> f.and(axis + 180, 44.0, 48f); STEP -> f.and(axis + 180, 92.0, 18f).and(axis + 118, 62.0).and(axis - 118, 62.0); GATE -> f.and(c.from + 180, 150.0, 8f); DOOR -> f.and(c.from + 180, 120.0, 6f).and(c.from - 90, 100.0, 6f).and(c.from - 34, 180.0, 6f); KNEE -> f.and(c.from - 16, 142.0, 14f); COMPASSES -> f.and(axis + 180, 30.0); else -> f.and(axis + 180, 16.0) } }
    companion object {
        /** Something from the learner's world, opened some way that is true to life. */
        fun pick(stage: Stage, not: Set<Real> = emptySet()): Real { repeat(12) { val n = stage.thing(Form.CORNER).name; entries.firstOrNull { it.thing == n && it !in not }?.let { return it } }; return entries.filter { it !in not }.random(stage.rng) }
        /** Something that is really opened [t] degrees now and then, or null. */
        fun fits(t: Int, world: World, rng: Random): Real? { val fit = entries.filter { t in it.range }; if (fit.isEmpty()) return null
            val home = World.SHAPES.flatMap { (life, ts) -> ts.map { it.name to world.weight(life) } }.toMap(); return fit.maxBy { (home[it.thing] ?: 0.1) * (0.3 + rng.nextDouble()) } }
    }
}

private fun poly(a: Offset, b: Offset, c: Offset, d: Offset) = Path().apply { listOf(a, b, c, d).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
/** A long part from the point outwards, [w0] thick at the start and [w1] at the end, its middle along [deg]. */
private fun DrawScope.limb(v: View, deg: Double, r0: Double, r1: Double, w0: Double, w1: Double, color: Color) { val n = ray(deg + 90); val a = v.at(deg, r0); val b = v.at(deg, r1); val k = v.u / 2.0
    drawPath(poly(a + n * (w0 * k), b + n * (w1 * k), b - n * (w1 * k), a - n * (w0 * k)), color); drawCircle(color, (w0 * k).toFloat(), a); drawCircle(color, (w1 * k).toFloat(), b) }
/** A board whose inner face lies along [deg]; it is [thick] deep on the side [out] (1 is anticlockwise). */
private fun DrawScope.board(v: View, deg: Double, r0: Double, r1: Double, thick: Double, out: Int, color: Color) { val n = ray(deg + 90 * out) * (thick * v.u); val a = v.at(deg, r0); val b = v.at(deg, r1); drawPath(poly(a, b, b + n, a + n), color) }
private fun DrawScope.floor(v: View, c: Corner, len: Double, color: Color) { val a = v.at(c.from, len); val b = v.at(c.end, len); val d = b - a; val l = d.getDistance().coerceAtLeast(1f); drawLine(color, a - d * (24.0 * v.u / l), b + d * (24.0 * v.u / l), 3 * v.u, StrokeCap.Round) }

/** Draws the thing with its opening exactly as wide as [c]. */
internal fun DrawScope.real(v: View, it: Real, c: Corner) { val steel = Color(0xFF9AA9B8); val dark = Color(0xFF5C6B7E); val wood = Color(0xFFC88B4A); val woodDark = Color(0xFF8F5C28); val u = v.u; val lo = c.from; val hi = c.end; val axis = lo + c.t / 2.0
    when (it) {
        Real.TONGS -> { for (d in listOf(lo, hi)) { limb(v, d, 0.0, 128.0, 9.0, 11.0, steel); limb(v, d, 116.0, 138.0, 15.0, 17.0, dark) }; drawCircle(dark, 9 * u, v.c) }
        Real.BEAK -> { val head = v.at(axis + 180, 38.0); drawCircle(Color(0xFF2E9E8F), 46 * u, head); drawPath(poly(v.c, v.at(hi, 118.0), v.at(hi + 24, 62.0), v.at(hi + 74, 34.0)), Color(0xFFF2A32C)); drawPath(poly(v.c, v.at(lo, 104.0), v.at(lo - 20, 60.0), v.at(lo - 74, 32.0)), Color(0xFFD9861A)); val eye = head + ray(axis + 60) * (18.0 * u); drawCircle(Color.White, 9 * u, eye); drawCircle(Hue.ink, 5 * u, eye + ray(axis) * (2.0 * u)) }
        Real.LAPTOP -> { board(v, lo, 0.0, 138.0, 9.0, -1, steel); board(v, lo, 18.0, 96.0, 3.0, 1, dark); board(v, hi, 0.0, 134.0, 7.0, 1, dark); board(v, hi, 12.0, 126.0, 2.5, -1, Color(0xFF7FC8F0)); drawCircle(dark, 5 * u, v.c) }
        Real.KNEE -> { limb(v, hi, 0.0, 138.0, 34.0, 44.0, Color(0xFF3569B5)); limb(v, lo, 0.0, 122.0, 32.0, 20.0, Color(0xFFB9784A)); limb(v, lo, 92.0, 120.0, 25.0, 23.0, Color.White); val heel = v.at(lo, 130.0); limb(v.on(heel), lo - 82, -6.0, 40.0, 20.0, 15.0, Color(0xFFE2553D)); drawCircle(Color(0xFF3569B5), 18 * u, v.c) }
        Real.STEP -> { limb(v, axis + 180, 0.0, 58.0, 30.0, 38.0, Color(0xFFD3225F)); val neck = v.at(axis + 180, 84.0); limb(v.on(v.at(axis + 180, 52.0)), axis + 118, 0.0, 62.0, 11.0, 8.0, Color(0xFFB9784A)); limb(v.on(v.at(axis + 180, 52.0)), axis - 118, 0.0, 62.0, 11.0, 8.0, Color(0xFFB9784A)); drawCircle(Color(0xFF2B1D1A), 15 * u, neck); drawCircle(Color(0xFFB9784A), 12.5f * u, neck + ray(axis) * (3.0 * u)); for (d in listOf(lo, hi)) { limb(v, d, 0.0, 122.0, 25.0, 13.0, Color(0xFF6B3FA0)); limb(v, d, 124.0, 138.0, 12.0, 9.0, Color(0xFFB9784A)) } }
        Real.GATE -> { arm(v, lo + 180, 150.0, woodDark, 6f, from = 10.0); arm(v, lo, 138.0, woodDark.copy(alpha = 0.35f), 3f, dash = true); limb(v, hi, 0.0, 134.0, 9.0, 9.0, wood); for (k in 0..4) { val o = v.at(hi, 18.0 + 27 * k); drawCircle(woodDark, 2.6f * u, o) }; val post = 9 * u; drawRect(woodDark, v.c - Offset(post, post), androidx.compose.ui.geometry.Size(2 * post, 2 * post)); drawCircle(woodDark, 7 * u, v.at(lo, 146.0)) }
        Real.FLIPPER -> { limb(v, lo, 0.0, 128.0, 30.0, 15.0, Color(0xFFE2553D).copy(alpha = 0.3f)); limb(v, hi, 0.0, 128.0, 30.0, 15.0, Color(0xFFE2553D)); limb(v, hi, 0.0, 128.0, 18.0, 7.0, Color(0xFFFFB199)); drawCircle(steel, 9 * u, v.c); drawCircle(steel, 11 * u, v.at(hi + 16, 118.0)); drawCircle(Color.White, 4 * u, v.at(hi + 17, 122.0)) }
        Real.DOOR -> { val side = ray(lo - 90); fun p(along: Double, out: Double) = v.c + ray(lo) * (along * u) + side * (out * u)
        drawPath(poly(p(-120.0, 0.0), p(150.0, 0.0), p(150.0, 100.0), p(-120.0, 100.0)), Color(0xFF3B8FC4)); drawPath(poly(p(4.0, 16.0), p(96.0, 16.0), p(96.0, 84.0), p(4.0, 84.0)), Color(0xFF21577A)); drawPath(poly(p(18.0, 24.0), p(52.0, 24.0), p(52.0, 50.0), p(18.0, 50.0)), Color(0xFFE8C9A0)); limb(v, hi, 0.0, 128.0, 9.0, 7.0, Color(0xFF2A6F9E)); limb(v, hi, 96.0, 112.0, 3.0, 3.0, Color.White) }
        Real.LADDER -> { floor(v, c, 138.0, Hue.soft); for (k in 1..4) { val r = 28.0 * k; val a = v.at(lo, r); val step = ray(lo + 90 + c.t / 2.0); drawLine(wood, a, a + step * (17.0 * u), 6 * u, StrokeCap.Round) }; limb(v, lo, 0.0, 136.0, 9.0, 9.0, wood); limb(v, hi, 0.0, 136.0, 7.0, 7.0, woodDark); limb(v, axis + 90, -14.0, 14.0, 9.0, 9.0, wood) }
        Real.STAND -> { board(v, lo, 0.0, 130.0, 8.0, -1, dark); board(v, hi, 0.0, 88.0, 7.0, 1, steel); board(v, hi, 6.0, 136.0, 8.0, -1, Hue.ink); board(v, hi, 12.0, 130.0, 2.0, -1, Color(0xFF7FC8F0)); drawCircle(dark, 6 * u, v.c) }
        Real.COMPASSES -> { limb(v, axis + 180, 0.0, 26.0, 9.0, 9.0, dark); limb(v, lo, 0.0, 118.0, 11.0, 6.0, steel); limb(v, lo, 118.0, 138.0, 3.0, 1.2, dark); limb(v, hi, 0.0, 96.0, 11.0, 7.0, steel); limb(v, hi, 82.0, 124.0, 10.0, 10.0, Color(0xFFF2A32C)); limb(v, hi, 126.0, 138.0, 7.0, 1.5, Hue.ink); drawCircle(dark, 10 * u, v.c); drawCircle(steel, 4 * u, v.c) }
        Real.EASEL -> { floor(v, c, 138.0, Hue.soft); board(v, lo, 30.0, 112.0, 9.0, -1, Color.White); board(v, lo, 30.0, 112.0, 4.0, -1, Color(0xFFF2A32C)); limb(v, lo, 0.0, 136.0, 8.0, 8.0, wood); limb(v, hi, 0.0, 136.0, 7.0, 7.0, woodDark); limb(v.on(v.at(lo, 114.0)), lo - 90, 0.0, 14.0, 5.0, 5.0, woodDark) }
    }
    // The corner itself, thin and plain on top.
    val pale = Color.White.copy(alpha = 0.9f); for ((d, l) in listOf(lo to c.a, hi to c.b)) { arm(v, d, l.toDouble(), pale, 4.4f); arm(v, d, l.toDouble(), Hue.ink, 2f) }
    drawCircle(pale, 5.5f * u, v.c); drawCircle(Hue.ink, 4 * u, v.c); bow(v, lo, c.t.toDouble(), 40.0, pale, 5f); drawPath(Path().apply { val r = 40 * u; arcTo(androidx.compose.ui.geometry.Rect(v.c, r), -lo.toFloat(), -c.t.toFloat(), true) }, Hue.ink, style = Stroke(2.2f * u)) }
