package org.navgurukul.geometry.g15

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.path
import org.navgurukul.geometry.kit.geo.side

// The room in a power cut, seen from above: one wall is a mirror. Used by the first way in, by two repairs, by a question and by the poster.

/** A dark room as it lies on the page: turned, and perhaps the other way round. */
internal class Night(val room: DarkRoom, swap: Boolean, turn: ((P) -> P)) {
    private val m: (P) -> P = { p -> turn(if (swap) P(-p.x, p.y) else p) }
    /** From the room's own steps to the page, and back. */
    fun at(p: P) = m(p)
    private val o = m(P.O); private val e = m(P(1, 0)) - o; private val f = m(P(0, 1)) - o
    fun back(p: P) = P((p - o) dot e, (p - o) dot f)
    val glass = Glass(at(P(room.middle, 0.0)), e); val torch = at(room.torch); val keys = at(room.keys); val twin = glass.twin(keys)
    /** Which side of the mirror is the room. */
    val front = if (glass.off(keys) > 0) 1 else -1
    val keysLie = Pose(keys, (at(room.keys + P.polar(1.0, 38.0)) - keys).dir, swap)
    val shoeLie = Pose(at(room.shoe), (at(room.shoe + P.polar(1.0, -25.0)) - at(room.shoe)).dir, swap)
    val floor = listOf(P(room.left, 0.0), P(room.right, 0.0), P(room.right, room.roof), P(room.left, room.roof)).map(::at)
    val cupboard = room.cupboard.map(::at)
    /** All that must be in sight: the room, and as much behind the glass. */
    val all = floor + listOf(P(room.left, -room.q - 1.3), P(room.right, -room.q - 1.3)).map(::at)
    /** How the mirror lies, for the app: what makes a flip hard is its slant. */
    val look get() = Look.of(listOf(floor[0], floor[1]), closed = false)
    /** The mirror's own left and right, as they look on the page. */
    val level get() = abs(e.x) >= abs(e.y); val ahead get() = if (level) e.x > 0 else e.y > 0
    companion object { fun make(room: DarkRoom, stage: Stage, least: Double = 17.0): Night { val swap = stage.rng.nextBoolean(); fun s(p: P): P { return (if (swap) P(-p.x, p.y) else p).left }
        // A phone is tall, so the mirror stands rather than lies, whatever else the look asks.
        val m = lean(listOf(s(room.torch), s(P(room.spot, 0.0)), s(room.keys)), P(0, 1), stage.pose(), stage.rng, least); val d = (m(P(0, 1)) - m(P.O)).dir.mod(180.0)
        return Night(room, swap) { p -> m(p.left).let { if (d in 40.0..140.0) it else it.left } } } } }

/** Everything of a dark room that stays the same from frame to frame. */
internal class NightArt(val v: Night, val plot: Plot, size: Size, private val d: Float) {
    val floor = around(v.floor); private val chips = Chips(plot, size, d, listOf(Color(0xFF3A5157), Color(0xFF4D5450), Color(0xFF223439))); private val wood = around(v.cupboard)
    val step = plot.scale; private val pool = Brush.radialGradient(listOf(Color(0x66FFD37A), Color(0x26FFC46B), Color(0x00FFC46B)), Offset.Zero, 3.4f * step)
    private val lamp = Brush.radialGradient(listOf(Color(0xB3FFE7A3), Color(0x33FFD37A), Color(0x00FFC46B)), Offset.Zero, 1.5f * step)
    val key get() = (1.35f * step).coerceIn(30f * d, 46f * d)
    private fun around(ps: List<P>) = Path().apply { ps.map(plot::at).forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    fun glow(s: DrawScope, at: Offset, big: Boolean, alpha: Float = 1f) = with(s) { withTransform({ translate(at.x, at.y) }) { drawCircle(if (big) pool else lamp, (if (big) 3.4f else 1.5f) * step, Offset.Zero, alpha) } }
    /** The floor, the walls, the cupboard, the shoe and the keys; without the torch and its light. [mark]: where the torch points, in steps along the mirror. */
    fun draw(s: DrawScope, lit: DarkRoom.Lit? = null, mark: Double? = null, keys: Boolean = true, alpha: Float = 1f) = with(s) {
        drawPath(floor, Color(0xFF2B3F45), alpha); clipPath(floor) { chips.draw(this, alpha * 0.9f); glow(this, plot.at(v.torch), true, alpha * 0.8f) }
        val w = Color(0xFF6F8287).copy(alpha = alpha); for ((a, b) in listOf(1 to 2, 2 to 3, 3 to 0)) side(plot, v.floor[a], v.floor[b], w, 7.dp)
        drawPath(wood, if (lit == DarkRoom.Lit.CUPBOARD) Color(0xFFB98251) else Color(0xFF7A5434), alpha); path(plot, v.cupboard, Color(0xFF3E2817).copy(alpha = alpha), 2.dp, closed = true); side(plot, mid(v.cupboard[0], v.cupboard[1]), mid(v.cupboard[2], v.cupboard[3]), Color(0xFF3E2817).copy(alpha = alpha), 2.dp)
        if (v.room.shoe far v.room.keys > 0.9) put(Things.shoe, plot, v.shoeLie, key * 0.95f, alpha = alpha * if (lit == DarkRoom.Lit.SHOE) 1f else 0.62f)
        if (keys) { if (lit == DarkRoom.Lit.KEYS) glow(this, plot.at(v.keys), false); put(Things.key, plot, v.keysLie, key, alpha = alpha) }
        val aim = v.at(P(mark ?: v.room.spot, 0.0)); val u = (aim - v.torch); put(Things.torch, plot, Pose(v.torch - u.unit * 0.25, u.dir), key * 1.15f, alpha = alpha) }
    companion object { @Composable fun of(v: Night, s: Size): NightArt { val d = LocalDensity.current.density; return remember(v, s, d) { NightArt(v, Plot.fit(v.all, s, 14 * d, 40 * d), s, d) } } }
}
/** Two arrows that go along the mirror, whichever way it lies. */
@Composable internal fun AlongKeys(t: Tone, v: Night, what: String, on: Boolean = true, onStep: (Double) -> Unit) = Line(8) { val s = if (v.ahead) 1 else -1
    if (v.level) { Key(t, "$what left", Icon.LEFT, on) { onStep(-s * 0.5) }; Key(t, "$what right", Icon.RIGHT, on) { onStep(s * 0.5) } } else { Key(t, "$what down", Icon.DOWN, on) { onStep(-s * 0.5) }; Key(t, "$what up", Icon.UP, on) { onStep(s * 0.5) } } }

/** Two keys that pull something nearer to the glass or away from it, set out the way they point. */
@Composable internal fun NearAndFar(t: Tone, v: Night, near: String, far: String, plate: String, canNear: Boolean, canFar: Boolean, onStep: (Double) -> Unit) = Line { val up = if (v.level) v.glass.n.y * v.front > 0 else v.glass.n.x * v.front > 0
    val more = @Composable { Key(t, far, if (v.level) (if (up) Icon.UP else Icon.DOWN) else if (up) Icon.RIGHT else Icon.LEFT, canFar) { onStep(0.5) } }; val less = @Composable { Key(t, near, if (v.level) (if (up) Icon.DOWN else Icon.UP) else if (up) Icon.LEFT else Icon.RIGHT, canNear) { onStep(-0.5) } }
    if (up) { less(); Plate(t, plate); more() } else { more(); Plate(t, plate); less() } }
