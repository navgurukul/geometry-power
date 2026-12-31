package org.navgurukul.geometry.g29

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

// What a question is about, as it looks from above, and what it lies on. Every disc is pale and has nothing but rings and dots in it: no line of its own that could be taken for a line of the question.

internal enum class Stuff { PAGE, WHEEL, PLATE, ROTI, COIN, PIECE, LID, GLASS, DRUM, CYMBAL, WOOD, WELL, FIELD, RANGOLI, LAKE }

/** How something round from the learner's own world is drawn. */
internal fun stuff(name: String): Stuff = when (name.substringAfter(' ')) { "wheel", "bus wheel", "bike wheel" -> Stuff.WHEEL; "plate" -> Stuff.PLATE; "roti" -> Stuff.ROTI; "coin" -> Stuff.COIN; "game piece" -> Stuff.PIECE; "lid" -> Stuff.LID; "camera lens", "glass dish" -> Stuff.GLASS; "drum skin" -> Stuff.DRUM
    "cymbal" -> Stuff.CYMBAL; "table top" -> Stuff.WOOD; "well" -> Stuff.WELL; "centre circle" -> Stuff.FIELD; "rangoli" -> Stuff.RANGOLI; "lake" -> Stuff.LAKE; else -> Stuff.PAGE }

/** The place a question lies in. */
@Composable internal fun Ground(q: Q) { when (val t = q.task) { is Task.Wet -> Stones(); is Task.Pot -> Cement(); is Task.Fly -> when (t.kind) { Task.Kind.DROP -> Stones(); Task.Kind.BALL -> StoryGround(Tale.BALL); Task.Kind.TRAIN -> StoryGround(Tale.TRAIN) }
    else -> when (q.stuff) { Stuff.PAGE -> Page(); Stuff.WHEEL -> StoryGround(Tale.SCOOTER); Stuff.PLATE, Stuff.ROTI -> Check(Color(0xFFF4F1E8), Color(0xFFDDE7DE)); Stuff.LID, Stuff.GLASS -> Check(Color(0xFFF3ECE6), Color(0xFFEAD9CF)); Stuff.COIN, Stuff.PIECE, Stuff.WOOD -> Floor(); Stuff.DRUM, Stuff.CYMBAL -> Floor(true); Stuff.WELL, Stuff.RANGOLI -> Stones(puddles = false); Stuff.FIELD -> StoryGround(Tale.HOSE); Stuff.LAKE -> Tea() } } }

private val INK = Color(0xFF243B53)
private val DOTS = listOf(P3(35.0, 0.62f, 0.10f), P3(95.0, 0.78f, 0.07f), P3(150.0, 0.50f, 0.12f), P3(205.0, 0.74f, 0.09f), P3(250.0, 0.42f, 0.07f), P3(300.0, 0.66f, 0.11f), P3(340.0, 0.30f, 0.08f), P3(10.0, 0.86f, 0.05f), P3(180.0, 0.90f, 0.05f))
private class P3(val a: Double, val far: Float, val r: Float)

/** The round thing itself, its edge exactly [u] from the middle. */
internal fun DrawScope.disc(k: Kit29, o: Offset, u: Float, what: Stuff) { val d = k.d
    fun fill(r: Float, c: Long) = drawCircle(Color(c), u * r, o)
    fun line(r: Float, c: Long, w: Float = 1.6f) = drawCircle(Color(c), u * r, o, style = k.flat(w))
    fun beads(n: Int, r: Float, size: Float, c: Long) { for (i in 0 until n) drawCircle(Color(c), size * d, o.toward(i * 360.0 / n, u * r)) }
    if (what != Stuff.PAGE && what != Stuff.FIELD && what != Stuff.LAKE) drawCircle(Color.Black.copy(alpha = 0.14f), u, o + Offset(2 * d, 6 * d))
    when (what) {
        Stuff.PAGE -> drawCircle(Color.White.copy(alpha = 0.7f), u, o)
        Stuff.WHEEL -> { fill(1f, 0xFFA3AEB8); fill(0.87f, 0xFFF6F9FA); line(0.82f, 0xFFCBD5DC); fill(0.15f, 0xFFDDE4E9) }
        Stuff.PLATE -> { fill(1f, 0xFFFEFEFE); line(0.95f, 0xFF7FA6D6, 2.4f); fill(0.70f, 0xFFF0F4F8); line(0.70f, 0xFFD6DFE8) }
        Stuff.ROTI -> { fill(1f, 0xFFF8E7C4); line(0.96f, 0xFFEBCF9B, 3f); for (p in DOTS) drawCircle(Color(0xFFE3BB7C).copy(alpha = 0.6f), u * p.r, o.toward(p.a, u * p.far)) }
        Stuff.COIN -> { fill(1f, 0xFFDCE1E6); beads(40, 0.95f, 1.5f, 0xFF9CA8B3); fill(0.89f, 0xFFF1F4F6); line(0.89f, 0xFFB9C3CC, 2f) }
        Stuff.PIECE -> { fill(1f, 0xFFF3B9B4); fill(0.86f, 0xFFFBE3E0); line(0.62f, 0xFFF0B4AE, 2.4f) }
        Stuff.LID -> { fill(1f, 0xFFD3DEE6); fill(0.92f, 0xFFEDF3F6); line(0.66f, 0xFFC3D0DA, 2f); line(0.62f, 0xFFFFFFFF, 2f); fill(0.14f, 0xFFD3DEE6) }
        Stuff.GLASS -> { fill(1f, 0xFFC2DFEB); fill(0.90f, 0xFFE4F2F8); bow(o, u * 0.78f, 105.0, 52.0, Color.White, k.pen(6f)); line(0.90f, 0xFFA5CBDB) }
        Stuff.DRUM -> { fill(1f, 0xFFC69A6A); fill(0.93f, 0xFFFCF5E6); fill(0.55f, 0xFFF8EDD5) }
        Stuff.CYMBAL -> { fill(1f, 0xFFF3E3AE); for (i in 3..9) line(i / 10f, 0xFFE2CB85, 1.3f); fill(0.20f, 0xFFFAF0CD) }
        Stuff.WOOD -> { fill(1f, 0xFFD9B384); fill(0.95f, 0xFFF1DDBF); for (i in 1..4) line(i / 5f, 0xFFE5C89E, 2f) }
        Stuff.WELL -> { fill(1f, 0xFFC4B8A6); beads(20, 0.94f, 2.2f, 0xFFA99B87); fill(0.88f, 0xFFD3EAF1); line(0.60f, 0xFFB8DCE7); line(0.36f, 0xFFB8DCE7) }
        Stuff.FIELD -> { drawCircle(Color.White.copy(alpha = 0.42f), u, o); drawCircle(Color.White, u, o, style = k.flat(9f)) }
        Stuff.RANGOLI -> { fill(1f, 0xFFFDF0F3); beads(24, 0.86f, 4f, 0xFFEFA3B8); beads(16, 0.64f, 3.6f, 0xFFF3C97D); beads(8, 0.40f, 3.2f, 0xFF9FD0B8) }
        Stuff.LAKE -> { drawCircle(Color(0xFFEBD9A8), u + 7 * d, o); fill(1f, 0xFFB4DEE6); fill(0.80f, 0xFFCBE9EF); line(0.45f, 0xFFDDF2F6, 2f) } }
    drawCircle(INK, u, o, style = k.flat(if (what == Stuff.FIELD) 2.2f else 3.2f)) }

/** What flies on after it was let go: a ball or a carriage. A drop has its own picture. */
internal fun DrawScope.rider(k: Kit29, at: Offset, dir: Double, kind: Task.Kind) { val d = k.d; when (kind) { Task.Kind.DROP -> drop(k, at, 7.5f); Task.Kind.TRAIN -> car(k, at, dir, Hue.cloth, true)
    Task.Kind.BALL -> { drawCircle(Color.Black.copy(alpha = 0.18f), 10 * d, at + Offset(1.5f * d, 4 * d)); drawCircle(Hue.cloth, 10 * d, at); drawArc(Color.White, -30f, 120f, false, at - Offset(5.5f * d, 5.5f * d), Size(11 * d, 11 * d), style = k.flat(2.2f)) } } }

/** A page of squared paper. */
@Composable internal fun Page() = Spacer(Modifier.fillMaxSize().drawWithCache { val g = 24 * density; onDrawBehind { drawRect(Color(0xFFF1F6F9)); var x = g / 2; while (x < size.width) { drawLine(Color(0xFFDDE8EF), Offset(x, 0f), Offset(x, size.height), 1f); x += g }; var y = g / 2; while (y < size.height) { drawLine(Color(0xFFDDE8EF), Offset(0f, y), Offset(size.width, y), 1f); y += g } } })
/** A checked cloth: where the bands cross, the colour is stronger. */
@Composable private fun Check(base: Color, band: Color) = Spacer(Modifier.fillMaxSize().drawWithCache { val g = 34 * density; val soft = band.copy(alpha = 0.62f); onDrawBehind { drawRect(base); var x = 0f; while (x < size.width) { drawRect(soft, Offset(x, 0f), Size(g, size.height)); x += 2 * g }; var y = 0f; while (y < size.height) { drawRect(soft, Offset(0f, y), Size(size.width, g)); y += 2 * g } } })
