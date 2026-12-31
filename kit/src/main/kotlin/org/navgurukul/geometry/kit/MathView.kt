package org.navgurukul.geometry.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.math.Equation
import org.navgurukul.geometry.core.math.Expr
import org.navgurukul.geometry.core.math.show

/** Laid-out maths: a size, a line it sits on, and a way to draw it. [parts] says where each piece of the expression landed. */
class MathBox(val w: Float, val up: Float, val down: Float, val parts: List<Pair<Expr, Rect>> = emptyList(), private val paint: DrawScope.(Offset) -> Unit) {
    val h get() = up + down
    /** Draws with the top left corner at [at]. */
    fun draw(scope: DrawScope, at: Offset) = scope.paint(at)
}

/**
 * Sets algebra the way it is written on paper: stacked fractions, raised powers, roots with a roof. Letters are slanted, so
 * the letter x never looks like ×, and signs have room around them. [tint] can colour any part of the tree. With flat = true, division
 * is written 6 ÷ 2 on one line instead of as a fraction.
 */
class MathSetter(private val m: TextMeasurer, private val d: Density) {
    fun set(e: Expr, size: TextUnit, color: Color = Ella.ink, tint: (Expr) -> Color? = { null }, flat: Boolean = false): MathBox = Job(color, tint, flat).go(e, with(d) { size.toPx() }, color)
    fun set(q: Equation, size: TextUnit, color: Color = Ella.ink, tint: (Expr) -> Color? = { null }, flat: Boolean = false): MathBox {
        val px = with(d) { size.toPx() }; val j = Job(color, tint, flat)
        return j.row(listOf(j.go(q.left, px, color), j.sign(q.rel.toString(), px, color, 0.34f), j.go(q.right, px, color)))
    }

    private inner class Job(val base: Color, val tint: (Expr) -> Color?, val flat: Boolean) {
        fun text(s: String, px: Float, c: Color, slant: Boolean = false): MathBox {
            val st = if (slant) TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold) else TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold)
            val r: TextLayoutResult = m.measure(s, st.copy(color = c, fontSize = with(d) { (px * if (slant) 1.04f else 1f).toSp() }), softWrap = false, maxLines = 1)
            val b = r.firstBaseline; val up = px * 0.74f; val down = px * 0.24f; val pad = if (slant) px * 0.03f else 0f
            return MathBox(r.size.width + pad * 2, up, down) { at -> drawText(r, topLeft = Offset(at.x + pad, at.y + up - b)) }
        }
        fun sign(s: String, px: Float, c: Color, gap: Float): MathBox { val t = text(s, px, c); val g = px * gap; return MathBox(t.w + g * 2, t.up, t.down) { t.draw(this, it + Offset(g, 0f)) } }
        fun row(bs: List<MathBox>): MathBox {
            val up = bs.maxOf { it.up }; val down = bs.maxOf { it.down }; val parts = ArrayList<Pair<Expr, Rect>>(); var x = 0f
            val at = bs.map { b -> Offset(x, up - b.up).also { o -> b.parts.forEach { (e, r) -> parts += e to r.translate(o) }; x += b.w } }
            return MathBox(x, up, down, parts) { p -> bs.forEachIndexed { i, b -> b.draw(this, p + at[i]) } }
        }
        fun fence(b: MathBox, px: Float, c: Color, bars: Boolean = false): MathBox {
            val g = px * if (bars) 0.2f else 0.3f; val s = px * 0.08f; val over = px * 0.04f
            return MathBox(b.w + g * 2, b.up + over, b.down + over, b.parts.map { (e, r) -> e to r.translate(Offset(g, over)) }) { at ->
                val top = at.y; val bot = at.y + b.h + over * 2; val r = at.x + b.w + g * 2
                if (bars) { drawLine(c, Offset(at.x + g / 2, top), Offset(at.x + g / 2, bot), s, StrokeCap.Round); drawLine(c, Offset(r - g / 2, top), Offset(r - g / 2, bot), s, StrokeCap.Round) }
                else for ((x0, x1) in listOf(at.x + g * 0.78f to at.x + g * 0.05f, r - g * 0.78f to r - g * 0.05f))
                    drawPath(Path().apply { moveTo(x0, top); cubicTo(x1, top + (bot - top) * 0.28f, x1, top + (bot - top) * 0.72f, x0, bot) }, c, style = Stroke(s, cap = StrokeCap.Round))
                b.draw(this, at + Offset(g, over))
            }
        }
        fun go(e: Expr, px: Float, inherit: Color): MathBox {
            val c = tint(e) ?: inherit
            val b = make(e, px, c)
            return MathBox(b.w, b.up, b.down, b.parts + (e to Rect(0f, 0f, b.w, b.h))) { b.draw(this, it) }
        }
        private fun wrap(e: Expr, px: Float, c: Color) = if (e is Expr.Add || e is Expr.Neg || (e is Expr.Num && e.v.sign < 0)) fence(go(e, px, c), px, c) else go(e, px, c)
        private fun make(e: Expr, px: Float, c: Color): MathBox = when (e) {
            is Expr.Num -> if (e.v.isInt) text(e.v.toString(), px, c) else { val f = over(text(e.v.abs().n.toString(), px * 0.72f, c), text(e.v.d.toString(), px * 0.72f, c), px, c); if (e.v.sign < 0) row(listOf(text("−", px, c), f)) else f }
            is Expr.Var -> text(e.name, px, c, slant = true)
            is Expr.Add -> row(e.terms.flatMapIndexed { i, t -> when {
                t is Expr.Add -> (if (i == 0) emptyList() else listOf(sign("+", px, c, 0.2f))) + fence(go(t, px, c), px, c)
                i == 0 -> listOf(go(t, px, c))
                t is Expr.Neg -> listOf(sign("−", px, tint(t) ?: c, 0.2f), wrap(t.e, px, tint(t) ?: c))
                t is Expr.Num && t.v.sign < 0 -> listOf(sign("−", px, tint(t) ?: c, 0.2f), go(Expr.Num(-t.v), px, tint(t) ?: c))
                else -> listOf(sign("+", px, tint(t) ?: c, 0.2f), go(t, px, c))
            } })
            is Expr.Mul -> row(e.factors.flatMapIndexed { i, f ->
                val b = if (i == 0 && f is Expr.Num) go(f, px, c) else wrap(f, px, c)
                val digit = f is Expr.Num && f.v.sign >= 0 || f is Expr.Pow && f.base is Expr.Num || f is Expr.Mul && f.show().first().isDigit()
                if (i > 0 && (e.dot || digit)) listOf(sign("×", px, c, 0.18f), b) else listOf(b) })
            is Expr.Neg -> row(listOf(text("−", px, c), if (e.e is Expr.Add || e.e is Expr.Neg) fence(go(e.e, px, c), px, c) else go(e.e, px, c)))
            is Expr.Div -> if (flat) row(listOf(wrap(e.top, px, c), sign("÷", px, c, 0.18f), if (e.bottom is Expr.Mul || e.bottom is Expr.Div) fence(go(e.bottom, px, c), px, c) else wrap(e.bottom, px, c))) else over(go(e.top, px * 0.82f, c), go(e.bottom, px * 0.82f, c), px, c)
            is Expr.Pow -> {
                val b = if (e.base is Expr.Var || (e.base is Expr.Num && e.base.let { it as Expr.Num }.v.let { it.isInt && it.sign >= 0 })) go(e.base, px, c) else fence(go(e.base, px, c), px, c)
                val x = go(e.exp, px * 0.62f, c); val lift = b.up - px * 0.30f
                val up = maxOf(b.up, lift + x.up); val at = Offset(b.w + px * 0.03f, up - lift - x.up)
                MathBox(at.x + x.w, up, b.down, b.parts.map { (k, r) -> k to r.translate(Offset(0f, up - b.up)) } + x.parts.map { (k, r) -> k to r.translate(at) }) { p -> b.draw(this, p + Offset(0f, up - b.up)); x.draw(this, p + at) }
            }
            is Expr.Root -> {
                val b = go(e.e, px, c); val g = px * 0.62f; val roof = px * 0.14f; val s = px * 0.07f; val k = if (e.index != 2) text(e.index.toString(), px * 0.5f, c) else null
                MathBox(b.w + g + px * 0.1f, b.up + roof, b.down, b.parts.map { (x, r) -> x to r.translate(Offset(g, roof)) }) { at ->
                    val h = b.h + roof
                    drawPath(Path().apply { moveTo(at.x + px * 0.06f, at.y + h * 0.60f); lineTo(at.x + px * 0.2f, at.y + h * 0.54f); lineTo(at.x + px * 0.36f, at.y + h * 0.96f); lineTo(at.x + px * 0.56f, at.y + s); lineTo(at.x + g + b.w + px * 0.06f, at.y + s) }, c, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    k?.draw(this, at + Offset(0f, h * 0.1f)); b.draw(this, at + Offset(g, roof)) }
            }
            is Expr.Call -> when (e.name) {
                "abs" -> fence(go(e.args[0], px, c), px, c, bars = true)
                "log" -> if (e.args.size == 2) { val n = text("log", px * 0.9f, c); val b = go(e.args[0], px * 0.6f, c); val a = go(e.args[1], px, c); val arg = if (e.args[1] is Expr.Num || e.args[1] is Expr.Var) a else fence(a, px, c)
                    val sub = MathBox(b.w + px * 0.12f, b.up - px * 0.2f, b.down + px * 0.2f, b.parts) { b.draw(this, it) }; row(listOf(n, sub, arg)) } else row(listOf(text("log", px * 0.9f, c), fence(go(e.args[0], px, c), px, c)))
                else -> row(listOf(text(e.name, px, c, slant = true), fence(row(e.args.flatMapIndexed { i, a -> if (i == 0) listOf(go(a, px, c)) else listOf(text(", ", px, c), go(a, px, c)) }), px, c)))
            }
        }
        private fun over(a: MathBox, b: MathBox, px: Float, c: Color): MathBox {
            val g = px * 0.1f; val s = px * 0.065f; val w = maxOf(a.w, b.w) + px * 0.24f; val axis = px * 0.27f
            val up = axis + s / 2 + g + a.h; val ao = Offset((w - a.w) / 2, 0f); val bo = Offset((w - b.w) / 2, a.h + g * 2 + s)
            return MathBox(w, up, a.h + b.h + g * 2 + s - up, a.parts.map { (e, r) -> e to r.translate(ao) } + b.parts.map { (e, r) -> e to r.translate(bo) }) { at ->
                a.draw(this, at + ao); b.draw(this, at + bo); drawLine(c, at + Offset(px * 0.05f, a.h + g + s / 2), at + Offset(w - px * 0.05f, a.h + g + s / 2), s, StrokeCap.Round) }
        }
    }
}

@Composable fun rememberMathSetter(): MathSetter { val m = rememberTextMeasurer(64); val d = LocalDensity.current; return remember(m, d) { MathSetter(m, d) } }

/** Drawn maths as a piece of the screen. Shrinks nothing: give it room, or a smaller [size]. */
@Composable
fun MathView(e: Expr, modifier: Modifier = Modifier, size: TextUnit = 30.sp, color: Color = Ella.ink, tint: (Expr) -> Color? = { null }, flat: Boolean = false) = Boxed(rememberMathSetter().set(e, size, color, tint, flat), e.show(), modifier)

@Composable
fun MathView(q: Equation, modifier: Modifier = Modifier, size: TextUnit = 30.sp, color: Color = Ella.ink, tint: (Expr) -> Color? = { null }, flat: Boolean = false) = Boxed(rememberMathSetter().set(q, size, color, tint, flat), q.show(), modifier)

/** Reads "3x + 2 = 7" or "x²/4". Shows the text itself if it can't be read, so a slip never crashes a lesson. */
@Composable
fun MathView(text: String, modifier: Modifier = Modifier, size: TextUnit = 30.sp, color: Color = Ella.ink, flat: Boolean = false) {
    val q = remember(text) { Equation.parseOrNull(text) }; val e = remember(text) { if (q == null) Expr.parseOrNull(text) else null }
    when { q != null -> MathView(q, modifier, size, color, flat = flat); e != null -> MathView(e, modifier, size, color, flat = flat); else -> T(text, display(size, color), modifier) }
}

@Composable
private fun Boxed(b: MathBox, said: String, modifier: Modifier) {
    val d = LocalDensity.current
    Canvas(modifier.size(with(d) { b.w.toDp() + 1.dp }, with(d) { b.h.toDp() }).semantics { contentDescription = said }) { b.draw(this, Offset.Zero) }
}
