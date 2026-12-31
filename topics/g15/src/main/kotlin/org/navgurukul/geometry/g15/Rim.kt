package org.navgurukul.geometry.g15

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.round
import kotlin.random.Random
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Tag
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.names
import org.navgurukul.geometry.kit.geo.near
import org.navgurukul.geometry.kit.geo.onSide
import org.navgurukul.geometry.kit.geo.rememberNames
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberBuzz
import org.navgurukul.geometry.kit.wakes

// A carrom board: the rim is the mirror. A striker bounces off it nearly as light does.

/** What stays the same on the board from frame to frame. Its places are those of a dark room: the torch is the striker, the keys are the queen, the cupboard is a crowd of coins. */
internal class RimArt(val v: Night, val plot: Plot, size: Size, private val d: Float) { private fun around(ps: List<P>) = Path().apply { ps.map(plot::at).forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }; close() }
    private val board = around(v.floor); private val grain = Path().apply { val r = Random(6); repeat(22) { val y = -0.2 + r.nextDouble() * v.room.roof; val x = v.room.left + r.nextDouble() * (v.room.right - v.room.left - 3); val a = plot.at(v.at(P(x, y))); val b = plot.at(v.at(P(x + 1 + 2 * r.nextDouble(), y))); moveTo(a.x, a.y); lineTo(b.x, b.y) } }; private val pen = Stroke(1.4f * d, cap = StrokeCap.Round)
    val coin = (0.42f * plot.scale).coerceAtLeast(9 * d); private val line = listOf(P(v.room.left + 0.8, v.room.roof - 0.7), P(v.room.right - 0.8, v.room.roof - 0.7)).map { plot.at(v.at(it)) }
    private val coins = listOf(P(-0.45, -0.32), P(0.45, -0.32), P(-0.45, 0.42), P(0.45, 0.42)).map { plot.at(v.at(P(v.room.middle, (v.room.p + v.room.q) / 2) + it)) }
    fun draw(s: DrawScope, crowd: Boolean = true) = with(s) { drawPath(board, Color(0xFFE9BE7C)); clipPath(board) { drawPath(grain, Color(0x33935A1E), style = pen); drawLine(Color(0xFF8A2B1C), line[0], line[1], 1.6f * d) }; for (i in 1..3) side(plot, v.floor[i], v.floor[(i + 1) % 4], Color(0xFF7A3F1D), 9.dp); side(plot, v.floor[0], v.floor[1], Color(0xFF5A2A10), 11.dp); side(plot, v.floor[0] + v.glass.n * (v.front * 0.12), v.floor[1] + v.glass.n * (v.front * 0.12), Hue.silver.copy(alpha = 0.75f), 2.dp)
        if (crowd) for ((i, c) in coins.withIndex()) disc(c, coin, if (i % 2 == 0) Color(0xFF2B2320) else Color(0xFFF1E3C4)) }
    companion object { @Composable fun of(v: Night, s: Size): RimArt { val d = LocalDensity.current.density; return remember(v, s, d) { RimArt(v, Plot.fit(v.all, s, 14 * d, 40 * d), s, d) } } } }
internal fun DrawScope.disc(c: Offset, r: Float, color: Color, alpha: Float = 1f) { drawCircle(Color(0x33000000), r, c + Offset(0f, 2 * density), alpha); drawCircle(color, r, c, alpha); drawCircle(Color(0x40000000), r * 0.68f, c, alpha, Stroke(1.5f * density)); drawCircle(Color(0x33000000), r, c, alpha, Stroke(1f * density)) }
internal val STRIKER = Color(0xFFFFF7E6); internal val QUEEN = Color(0xFFD12A36)

@Composable internal fun AskBounce(stage: Stage, q: Bounce, onDone: () -> Unit) { val t = Hue.wood; val v = remember { Night.make(q.room, stage) }; val r = v.room; val sounds = LocalSounds.current; val buzz = rememberBuzz(); val names = rememberNames(); val awake = rememberAwake(); val breath = rememberBreath(stage.still, awake); var x by remember { mutableDoubleStateOf(if (r.spot < r.middle) r.l - 1.0 else 1.0) }; var moved by remember { mutableStateOf(false) }; var held by remember { mutableStateOf(false) }; var said by remember { mutableStateOf<Boolean?>(null) }; val fly = rememberEase(0.0, stage.still); val rounded = if (q.tiles) round(x * 2) / 2 else x
    fun slide(to: Double) { x = to.coerceIn(0.2, r.l - 0.2).let { if (q.tiles) round(it * 2) / 2 else it }; if (q.tiles && x != rounded) buzz(); moved = true }
    fun tell() = if (said == true) "It bounces as if it ran straight to the queen's 'twin'." else if (abs(x - r.middle) < 0.4) "Halfway is right only at 'equal' distances. Aim at the queen's 'twin'." else if (abs(x - r.l) < 0.8) "That is only near the queen. Aim at her 'twin', behind the rim." else "It ran past. Aim at the queen's 'twin', straight through the rim."
    Place(t, if (said != null) tell() else "Where must the striker touch the 'rim', to reach the red queen?", if (said == null) (if (q.tiles) "Striker ${num(r.p)} off, queen ${num(r.q)} off, ${num(r.l)} apart." else "Coins block the straight way.") else "Real strikers do it 'nearly' so.", pad = { if (said == null) { AlongKeys(t, v, "Mark") { slide(x + it) }; Go(t, "Strike", moved && !held) { val near = if (q.tiles) 0.2 else stage.slack(Sense.LENGTH, r.spot).coerceIn(0.35, 0.8).coerceAtMost(abs(r.spot - r.middle) * 0.45); if (!q.tiles) stage.estimated(Sense.LENGTH, x, r.spot); val ok = abs(x - r.spot) <= near
            val given = if (ok) q.answer else if (abs(x - r.middle) <= near) num(r.middle) else if (abs(x - r.l) <= near + 0.2) num(r.l) else num(x).let { if (it == q.answer) "about $it" else it }; stage.answered(q, given, ok, look = v.look, stage = 2); if (ok) x = r.spot; awake.stir(); fly.go(1.0, 1500, even = true) { said = ok; if (ok) sounds.good() else sounds.thud() } } } else Go(t, "Next") { onDone() } }) { s ->
        val art = RimArt.of(v, s); val plot = art.plot; val d = LocalDensity.current.density
        val ray = remember(x) { r.shine(x).first.map(v::at) }
        Scene("A carrom board from above: a striker, a red queen and coins between them", Seen(if (said == null) "RIM" else "TOLD", plot::at, v, x), Modifier.strokes(said == null, onDown = { o -> val p = plot.back(o); (said == null && !fly.busy && abs(v.glass.off(p)) * plot.scale < 42 * d).also { if (it) { held = true; slide(v.back(p).x) } } }, onMove = { o, _ -> slide(v.back(plot.back(o)).x) }, onUp = { _, _ -> held = false }).wakes(awake)) { plot.ink.clear(); art.draw(this); val tags = ArrayList<Tag>(); val at = v.at(P(x, 0.0)); val way = ray
            if (q.tiles) { val f0 = v.at(P.O); val f1 = v.at(P(r.l, 0.0)); for ((p, f, n) in listOf(Triple(v.torch, f0, r.p), Triple(v.keys, f1, r.q))) { side(plot, p, f, t.ink.copy(alpha = 0.55f), 1.5.dp, dash = true); tags += onSide(num(n), p, f, color = t.ink, size = 18f) }; if (said == null) tags += near(if (moved) num(x) else num(r.l) + " long", if (moved) at else v.at(P(r.middle, 0.0)), (v.glass.n * -v.front.toDouble()).dir, if (moved) t.glow else t.ink, 19f) }
            if (said != null) { for ((a, b) in way.zipWithNext()) side(plot, a, b, Color(0xFF7A1E12), 2.5.dp); val y = v.at(P(r.spot, 0.0)); if (said == false) { side(plot, v.torch, y, Hue.goodDeep, 2.5.dp); side(plot, y, v.keys, Hue.goodDeep, 2.5.dp) }; side(plot, y, v.twin, Hue.twinDeep, 2.5.dp, dash = true); disc(plot.at(v.twin), art.coin, Hue.twinDeep, 0.55f); dot(plot, y, Hue.goodDeep, 6.dp); if (q.tiles) tags += near(num(r.spot), y, (v.glass.n * -v.front.toDouble()).dir, Hue.goodDeep, 19f) }
            else chalk(plot, v.glass, at, held, if (moved) 0f else breath.value, Color(0xFFFFFFFF))
            disc(plot.at(v.keys), art.coin, QUEEN); val run = way.zipWithNext().sumOf { (a, b) -> a far b } * fly.v; var left = run; var c = v.torch; for ((a, b) in way.zipWithNext()) { val l = a far b; if (left <= 0) break; c = if (left >= l) b else a + (b - a) * (left / l); left -= l }; disc(plot.at(c), art.coin * 1.2f, STRIKER); plot.ink.dot(plot.at(v.keys), art.coin); names(plot, names, tags, Color(0xFFE9BE7C)) } } }
