package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.kit.Body
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.MathBox
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.quoted
import org.navgurukul.geometry.kit.sans

// Geometry's own signs, drawn by us: our fonts have no ∠ △ ∥ ⟂ ≅, and one of them has no √ or π, so a phone would borrow them from
// some other font, or show an empty box. Write them in ordinary text: "∠ABC = 40°", "△ABC ≅ △PQR", "AB ∥ CD", "5√2", "√(a² + b²)", bar("AB"), rayBar("AB"), lineBar("AB").

/** "AB" with one bar over it: the segment from A to B, with two ends. */
fun bar(name: String) = name.map { "$it$OVER" }.joinToString("")
/** "AB" with an arrow over it: the ray that starts at A and runs on past B. */
fun rayBar(name: String) = name.map { "$it$RAY" }.joinToString("")
/** "AB" with an arrow both ways over it: the whole line through A and B, without ends. */
fun lineBar(name: String) = name.map { "$it$LINE" }.joinToString("")
private const val OVER = '\u0305'
private const val RAY = '\u20D7'
private const val LINE = '\u20E1'
private const val OVERS = "$OVER$RAY$LINE"
private const val SIGNS = "∠△∆∥⟂⊥≅~∼√⌒→↔′θ₀₁₂₃₄₅₆₇₈₉$OVERS"
private const val BALOO_LACKS = "π≈≠≤≥"
/** True when some of [text] has to be drawn by hand. */
fun hasSigns(text: CharSequence, baloo: Boolean = true) = text.any { it in SIGNS || baloo && it in BALOO_LACKS }

/** How a screen reader should say it: "angle A B C = 40°". */
fun spoken(text: String): String {
    if (!hasSigns(text)) return text
    val t = Regex("(?:[A-Za-z0-9′]$OVER)+|(?:[A-Za-z0-9′]$RAY)+|(?:[A-Za-z0-9′]$LINE)+").replace(text) { m -> (when (m.value[1]) { RAY -> " ray "; LINE -> " line "; else -> " segment " }) + spell(m.value.filter { it !in OVERS }) + " " }
    return Regex("[∠△∆]([A-Z]′?)*").replace(t) { m -> (if (m.value[0] == '∠') "angle " else "triangle ") + spell(m.value.drop(1)) }
        .replace("∥", " is parallel to ").replace("⟂", " is square on to ").replace("⊥", " is square on to ").replace("≅", " is exactly the same as ").replace("~", " is the same shape as ").replace("∼", " is the same shape as ")
        .replace("√", " root ").replace("π", " pi ").replace("⌒", " arc ").replace("→", " to ").replace("↔", " goes with ").replace("′", " dash ").replace("θ", " theta ").replace("≈", " is about ").replace("≠", " is not equal to ").replace("≤", " is at most ").replace("≥", " is at least ")
        .map { if (it in '₀'..'₉') '0' + (it - '₀') else it }.joinToString("").replace(Regex(" +"), " ").replace(Regex(" ([,.;:!?])"), "$1").trim()
}
private val UNIT = Regex("(?<=[0-9½¼¾]) (?=(?:mm|cm|m|km|g|kg|l|ml)[²³]?(?![\\p{L}\\d²³]))")
/** A number and its unit stay on one line: "42 m" never ends a line with 42. The length stays the same, so colours keep their places. */
internal fun held(t: AnnotatedString): AnnotatedString { if (!UNIT.containsMatchIn(t.text)) return t; return AnnotatedString(UNIT.replace(t.text, "\u00A0"), t.spanStyles, t.paragraphStyles) }
private fun spell(name: String) = name.map { "$it" }.joinToString(" ")

/** A piece of a line: words the font can write, or something we draw. [at] is where it starts in the text, for its colour. */
internal sealed interface Bit { val at: Int
    data class Text(override val at: Int, val s: String) : Bit
    data class Sign(override val at: Int, val c: Char) : Bit
    data class Low(override val at: Int, val s: String) : Bit
    /** Letters under a bar or arrow, [over] being the mark written after each. */
    data class Bar(override val at: Int, val s: String, val over: Char = '\u0305') : Bit
    data class Root(override val at: Int, val inside: List<Bit>) : Bit
}
internal fun bits(t: String, baloo: Boolean, from: Int = 0): List<Bit> {
    val out = ArrayList<Bit>(); val run = StringBuilder(); var i = 0
    fun flush() { if (run.isNotEmpty()) { out += Bit.Text(from + i - run.length, run.toString()); run.clear() } }
    while (i < t.length) { val c = t[i]
        when {
            i + 1 < t.length && t[i + 1] in OVERS && c !in OVERS -> { flush(); val s = StringBuilder(); val at = i; val over = t[i + 1]; while (i + 1 < t.length && t[i + 1] == over && t[i] !in OVERS) { s.append(t[i]); i += 2 }; out += Bit.Bar(from + at, s.toString(), over) }
            c in OVERS -> i++
            c == '√' -> { flush(); val at = i++
                if (i < t.length && t[i] == '(') { var deep = 0; var j = i; while (j < t.length) { if (t[j] == '(') deep++; if (t[j] == ')' && --deep == 0) break; j++ }; out += Bit.Root(from + at, bits(t.substring(i + 1, j), baloo, from + i + 1)); i = minOf(t.length, j + 1) }
                else { var j = i; if (j < t.length && t[j].isDigit()) { while (j < t.length && (t[j].isDigit() || t[j] == '.' && t.getOrNull(j + 1)?.isDigit() == true)) j++ } else if (j < t.length && t[j].isLetter()) j++
                    while (j > i && j < t.length && t[j] in "²³") j++
                    out += Bit.Root(from + at, bits(t.substring(i, j), baloo, from + i)); i = j } }
            c in '₀'..'₉' -> { flush(); val at = i; val s = StringBuilder(); while (i < t.length && t[i] in '₀'..'₉') s.append('0' + (t[i++] - '₀')); out += Bit.Low(from + at, s.toString()) }
            hasSigns("$c", baloo) -> { flush(); out += Bit.Sign(from + i, c); i++ }
            else -> { run.append(c); i++ }
        } }
    flush(); return out
}

/** Lays out one line of geometry writing with a tight box round what you can see, so words can sit close to a figure without touching it. */
class GeoSetter(private val m: TextMeasurer, private val d: Density) {
    private val kept = object : LinkedHashMap<Triple<String, TextStyle, Unit>, MathBox>(64, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<Triple<String, TextStyle, Unit>, MathBox>) = size > 160 }
    fun set(text: String, style: TextStyle = display(17.sp)): MathBox = kept.getOrPut(Triple(text, style, Unit)) { set(text, style) { null } }
    /** [ink] can colour the text piece by piece, by where a piece starts. */
    fun set(text: String, style: TextStyle, ink: (Int) -> Color?): MathBox {
        val px = with(d) { style.fontSize.toPx() }; val f = Face.of(style)
        return row(bits(text, f.baloo).ifEmpty { listOf(Bit.Text(0, " ")) }.map { one(it, px, f, style, ink) })
    }
    private fun row(bs: List<MathBox>): MathBox { val up = bs.maxOf { it.up }; val down = bs.maxOf { it.down }
        return MathBox(bs.sumOf { it.w.toDouble() }.toFloat(), up, down) { at -> var x = at.x; for (b in bs) { b.draw(this, Offset(x, at.y + up - b.up)); x += b.w } } }
    private fun text(s: String, px: Float, f: Face, st: TextStyle, c: Color): MathBox {
        val r = m.measure(s, st.copy(color = c, fontSize = with(d) { px.toSp() }, textDecoration = null), softWrap = false, maxLines = 1)
        val low = if (s.any { it in "gjpqy()[],;Q|{}/" }) 0.2f else 0.015f; val high = f.cap + if (s.any { it in "²³½¼" }) 0.09f else if (s.any { it in "()[]|/{}" }) 0.05f else 0.01f
        return MathBox(r.size.width.toFloat(), px * high, px * low) { at -> drawText(r, topLeft = Offset(at.x, at.y + px * high - r.firstBaseline)) }
    }
    private fun one(b: Bit, px: Float, f: Face, st: TextStyle, ink: (Int) -> Color?): MathBox { val c = ink(b.at) ?: st.color.let { if (it.isSpecified) it else Ella.ink }
        return when (b) {
            is Bit.Text -> text(b.s, px, f, st, c)
            is Bit.Low -> { val t = text(b.s, px * 0.62f, f, st, c); val drop = px * 0.16f; MathBox(t.w + px * 0.03f, maxOf(0f, t.up - drop), t.down + drop) { at -> t.draw(this, at) } }
            is Bit.Bar -> { val t = text(b.s, px, f, st, c); val plain = b.over == OVER; val s = f.pen * px * if (plain) 0.8f else 0.7f; val head = if (plain) 0f else px * 0.10f; val g = px * 0.15f + head * 1.5f; val out = if (plain) -px * 0.05f else px * 0.03f // arrows reach a little past the letters
                MathBox(t.w + 2 * maxOf(0f, out + s / 2), t.up + g, t.down) { at -> val x = at.x + maxOf(0f, out + s / 2); t.draw(this, Offset(x, at.y + g)); val y = at.y + s / 2 + head; val l = x - out; val r = x + t.w + out
                    drawLine(c, Offset(l, y), Offset(r, y), s, StrokeCap.Round)
                    fun tip(x: Float, way: Float) = drawPath(Path().apply { moveTo(x - way * head * 1.15f, y - head); lineTo(x, y); lineTo(x - way * head * 1.15f, y + head) }, c, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    if (!plain) tip(r, 1f); if (b.over == LINE) tip(l, -1f) } }
            is Bit.Root -> { val t = if (b.inside.isEmpty()) MathBox(px * 0.3f, px * f.cap, 0f) {} else row(b.inside.map { one(it, px, f, st, ink) }); val s = f.pen * px * 0.8f; val roof = s * 0.7f + px * 0.09f; val g = px * 0.5f; val end = px * 0.05f
                MathBox(g + t.w + end + s / 2, t.up + roof, maxOf(t.down, px * 0.03f)) { at -> val y = at.y + roof + t.up; val top = at.y + s / 2; val h = y - top; val x = at.x
                    drawPath(Path().apply { moveTo(x + px * 0.03f + s / 2, y - h * 0.40f); lineTo(x + px * 0.13f + s / 2, y - h * 0.47f); lineTo(x + px * 0.245f, y - s * 0.35f); lineTo(x + g - px * 0.02f, top); lineTo(x + g + t.w + end, top) }, c, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    t.draw(this, Offset(x + g, at.y + roof)) } }
            is Bit.Sign -> sign(b.c, px, f, c)
        } }

    /** Each sign as strokes: x to the right, y up from the line the letters stand on, both in letter sizes. */
    private fun sign(ch: Char, px: Float, f: Face, c: Color): MathBox {
        val w = f.pen * 0.92f; val h = f.cap; val e = w / 2; val x0 = e + 0.03f
        fun box(wide: Float, up: Float = h, down: Float = 0f, thick: Float = w, draw: Path.() -> Unit): MathBox { val p = Path().apply(draw); val style = Stroke(thick * px, cap = StrokeCap.Round, join = StrokeJoin.Round)
            return MathBox(wide * px, up * px, down * px) { at -> withTransformAt(at.x, at.y + up * px) { drawPath(p, c, style = style) } } }
        fun Path.go(x: Float, y: Float) = moveTo(x * px, -y * px)
        fun Path.to(x: Float, y: Float) = lineTo(x * px, -y * px)
        fun Path.wave(x: Float, y: Float, wide: Float, tall: Float) { go(x, y - tall * 0.5f); cubicTo((x + wide * 0.22f) * px, -(y + tall * 1.15f) * px, (x + wide * 0.45f) * px, -(y + tall * 0.75f) * px, (x + wide / 2) * px, -y * px); cubicTo((x + wide * 0.55f) * px, -(y - tall * 0.75f) * px, (x + wide * 0.78f) * px, -(y - tall * 1.15f) * px, (x + wide) * px, -(y + tall * 0.5f) * px) }
        val mid = h * 0.47f
        return when (ch) {
            '∠' -> box(0.70f) { go(0.50f, h - e); to(x0, e); to(0.64f - e, e) }
            '△', '∆' -> box(0.76f) { go(0.38f, h - e * 0.6f); to(x0 + 0.01f, e); to(0.73f - e, e); close() }
            '∥' -> box(0.44f, h + 0.03f, 0.06f) { go(x0 + 0.02f, -0.06f + e); to(x0 + 0.13f, h + 0.03f - e); go(x0 + 0.21f, -0.06f + e); to(x0 + 0.32f, h + 0.03f - e) }
            '⟂', '⊥' -> box(0.70f) { go(x0, e); to(0.67f - e, e); go(0.35f, e); to(0.35f, h - e) }
            '~', '∼' -> box(0.64f, mid + 0.14f) { wave(x0, mid - 0.02f, 0.58f - w, 0.10f) }
            '≈' -> box(0.64f, mid + 0.24f) { wave(x0, mid + 0.10f, 0.58f - w, 0.08f); wave(x0, mid - 0.13f, 0.58f - w, 0.08f) }
            '≅' -> box(0.66f, h, 0f, w * 0.86f) { wave(x0, h - 0.10f, 0.60f - w, 0.075f); go(x0, mid - 0.04f); to(0.63f - e, mid - 0.04f); go(x0, mid - 0.24f); to(0.63f - e, mid - 0.24f) }
            '≠' -> box(0.62f) { go(x0, mid + 0.11f); to(0.59f - e, mid + 0.11f); go(x0, mid - 0.11f); to(0.59f - e, mid - 0.11f); go(0.20f, mid - 0.27f); to(0.42f, mid + 0.27f) }
            '≤' -> box(0.62f) { go(0.56f - e, h - e); to(x0, mid + 0.06f); to(0.56f - e, 0.17f + e); go(x0, e * 0.6f); to(0.56f - e, e * 0.6f) }
            '≥' -> box(0.62f) { go(x0, h - e); to(0.56f - e, mid + 0.06f); to(x0, 0.17f + e); go(x0, e * 0.6f); to(0.56f - e, e * 0.6f) }
            '→' -> box(0.86f, mid + 0.22f) { go(x0, mid); to(0.80f - e, mid); go(0.60f - e, mid + 0.19f); to(0.80f - e, mid); to(0.60f - e, mid - 0.19f) }
            '↔' -> box(1.0f, mid + 0.22f) { go(x0, mid); to(0.96f - e, mid); go(0.77f - e, mid + 0.19f); to(0.96f - e, mid); to(0.77f - e, mid - 0.19f); go(x0 + 0.19f, mid + 0.19f); to(x0, mid); to(x0 + 0.19f, mid - 0.19f) }
            '⌒' -> box(0.70f, h) { go(x0, h * 0.42f); cubicTo((x0 + 0.1f) * px, -(h * 1.1f) * px, (0.60f - e) * px, -(h * 1.1f) * px, (0.67f - e) * px, -(h * 0.42f) * px) }
            '′' -> box(0.25f, h + 0.03f) { go(0.17f, h + 0.02f - e); to(0.09f, h - 0.17f) }
            'θ' -> box(0.52f, h, 0.01f) { addOval(androidx.compose.ui.geometry.Rect(Offset(x0 * px, -(h - e) * px), Size((0.49f - e - x0) * px, (h - w) * px))); go(x0, h / 2); to(0.49f - e, h / 2) }
            'π' -> { val x = f.x; box(0.64f, x + 0.01f) { go(x0, x - e - 0.045f); cubicTo((x0 + 0.05f) * px, -(x - e) * px, (x0 + 0.09f) * px, -(x - e) * px, (x0 + 0.13f) * px, -(x - e) * px); to(0.61f - e, x - e); go(0.225f, x - e); cubicTo(0.225f * px, -(x * 0.55f) * px, 0.20f * px, -(x * 0.25f) * px, 0.15f * px, -e * px); go(0.43f, x - e); to(0.43f, 0.16f); cubicTo(0.43f * px, -(e * 0.9f) * px, 0.50f * px, -(e * 0.7f) * px, (0.60f - e) * px, -(e + 0.02f) * px) } }
            else -> box(0.3f) {}
        }
    }
}
private inline fun DrawScope.withTransformAt(x: Float, y: Float, draw: DrawScope.() -> Unit) { drawContext.transform.translate(x, y); draw(); drawContext.transform.translate(-x, -y) }

/** What our two families look like, so drawn signs match the letters beside them: height of capitals and of x, and how thick a stroke is. */
private class Face(val baloo: Boolean, val cap: Float, val x: Float, val pen: Float) { companion object {
    fun of(s: TextStyle): Face { val w = (s.fontWeight ?: FontWeight.Medium).weight
        return if (s.fontFamily == Body) Face(false, 0.70f, 0.49f, if (w >= 700) 0.145f else if (w >= 600) 0.118f else 0.092f) else Face(true, 0.617f, 0.49f, if (w >= 800) 0.145f else 0.125f) } } }

@Composable fun rememberGeo(): GeoSetter { val m = rememberTextMeasurer(64); val d = LocalDensity.current; return remember(m, d) { GeoSetter(m, d) } }

/** Writes [text] while drawing, its middle at [at]. (To keep words clear of a figure, use [names] instead.) */
fun DrawScope.geo(set: GeoSetter, text: String, at: Offset, style: TextStyle = display(17.sp)) { val b = set.set(text, style); b.draw(this, at - Offset(b.w / 2, b.h / 2)) }

/** Geometry writing as a piece of the screen. Wraps like any text, never in the middle of a name. 'Quoted' words are coloured when [glow] is given. */
@Composable
fun Geo(text: String, modifier: Modifier = Modifier, style: TextStyle = display(24.sp), glow: Color? = null) = Geo(if (glow != null) quoted(text, glow) else AnnotatedString(text), modifier, style)

@Composable
fun Geo(text: AnnotatedString, modifier: Modifier = Modifier, style: TextStyle = sans(18.sp)) {
    val baloo = style.fontFamily != Body; val whole = remember(text) { held(text) }
    // Read out, and found by tests, as it was written.
    if (!hasSigns(text, baloo)) { BasicText(whole, if (whole === text) modifier else modifier.semantics { this.text = text }, style); return }
    val set = rememberGeo(); val d = LocalDensity.current
    val (line, drawn) = remember(text, style, set) {
        val drawn = HashMap<String, InlineTextContent>()
        // A whole word is drawn as one piece, so a line never breaks between ∠ and its letters.
        val line = buildAnnotatedString { var i = 0
            while (i < text.length) { var j = i; var deep = 0 // a root's brackets keep their spaces
                while (j < text.length && (deep > 0 || whole[j] != ' ' && text[j] != '\n')) { if (text[j] == '(' && (deep > 0 || j > i && text[j - 1] == '√')) deep++; if (text[j] == ')' && deep > 0) deep--; j++ }
                val word = text.text.substring(i, j)
                if (hasSigns(word, baloo)) { val from = i; val span = text.spanStyles.filter { it.start < j && it.end > i }
                    val st = span.firstNotNullOfOrNull { it.item.fontWeight }?.let { style.copy(fontWeight = it) } ?: style
                    val b = set.set(word, st) { k -> span.lastOrNull { from + k in it.start until it.end }?.item?.color?.takeIf { it.isSpecified } }
                    val id = "$i"; appendInlineContent(id, word)
                    drawn[id] = with(d) { InlineTextContent(Placeholder(b.w.toSp(), b.up.toSp(), PlaceholderVerticalAlign.AboveBaseline)) { Canvas(Modifier.fillMaxSize()) { b.draw(this, Offset(0f, size.height - b.up)) } } } }
                else append(text.subSequence(i, j))
                if (j < text.length) append(text.subSequence(j, j + 1)); i = j + 1 } }
        line to drawn }
    val said = remember(text) { spoken(text.text) }
    BasicText(line, modifier.semantics { contentDescription = said }, style, inlineContent = drawn)
}

/** Keys for lengths and angles: "5√2", "9π", "12.5", "40°". Read what was typed with Exact.parse. */
val GEO_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "√ π ° . / del")
/** The same with signs, for answers such as "3 + 2√5" or "−4". */
val GEO_SUM_KEYS = listOf("1 2 3 4 5", "6 7 8 9 0", "+ − × ( )", "√ π ° . / del")
