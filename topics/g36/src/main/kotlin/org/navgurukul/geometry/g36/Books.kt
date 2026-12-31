package org.navgurukul.geometry.g36

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.Keepsake
import org.navgurukul.geometry.kit.LocalSounds
import org.navgurukul.geometry.kit.Press
import org.navgurukul.geometry.kit.Stage
import org.navgurukul.geometry.kit.T
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.sans

// Way in 6. Two books explain one word. A shape that one book takes and the other refuses shows that they do not mean the same.

private val OLD = Color(0xFF8E2A2F); private val NEW = Color(0xFF2B6CB0)
/** One open book: the word, what it says, and whether it takes the shape in front of it (null: not told). */
@Composable internal fun Book(word: String, says: String, old: Boolean, takes: Boolean?, modifier: Modifier, title: String = if (old) "Red book" else "Blue book", said: String = "") = Column(modifier.heightIn(min = 118.dp).drawBehind { val r = CornerRadius(7.dp.toPx()); drawRoundRect(Color(0x55000000), Offset(0f, 4.dp.toPx()), size, r); drawRoundRect(if (old) OLD else NEW, Offset.Zero, size, r); val m = 5.dp.toPx(); for (i in 0..1) drawRoundRect(if (i == 0) Color(0xFFE6D9B8) else Color(0xFFFFFAEB), Offset(m, m - i * 2.dp.toPx() + 1.dp.toPx()), Size(size.width - 2 * m - i * 2.dp.toPx(), size.height - 2 * m), CornerRadius(3.dp.toPx())); drawLine(Color(0x22000000), Offset(size.width * (if (old) 0.93f else 0.07f), m), Offset(size.width * (if (old) 0.93f else 0.07f), size.height - m), 5.dp.toPx())
    drawLine(Color(0xFFF2B632), Offset(size.width * 0.8f, 0f), Offset(size.width * 0.8f, 17.dp.toPx()), 7.dp.toPx()) }.padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 10.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(3.dp)) {
    T(title, sans(14.sp, if (old) OLD else NEW, FontWeight.Bold)); T(word, display(19.sp, WAX)); T(says, sans(16.sp, WAX, FontWeight.SemiBold))
    if (said.isNotEmpty() || takes != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { if (takes != null) Canvas(Modifier.size(18.dp)) { yesNo(takes) }; T(said.ifEmpty { if (takes == true) "takes it" else "refuses" }, sans(16.sp, if (takes == true) Color(0xFF2E6B1F) else Color(0xFFA3182E), FontWeight.Bold)) } }
internal fun DrawScope.yesNo(yes: Boolean) { val c = center; val u = size.width / 18f; drawCircle(if (yes) Color(0xFF3F8F2C) else Color(0xFFC01F3A), 9 * u, c); if (yes) { drawLine(Color.White, c + Offset(-4 * u, 0f), c + Offset(-1 * u, 4 * u), 2.4f * u, StrokeCap.Round); drawLine(Color.White, c + Offset(-1 * u, 4 * u), c + Offset(5 * u, -4 * u), 2.4f * u, StrokeCap.Round) } else { drawLine(Color.White, c + Offset(-3.6f * u, -3.6f * u), c + Offset(3.6f * u, 3.6f * u), 2.4f * u, StrokeCap.Round); drawLine(Color.White, c + Offset(-3.6f * u, 3.6f * u), c + Offset(3.6f * u, -3.6f * u), 2.4f * u, StrokeCap.Round) } }
@Composable internal fun Pair36(modifier: Modifier = Modifier, a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) = Row(modifier.fillMaxWidth().padding(horizontal = 12.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) { a(Modifier.weight(1f).fillMaxHeight()); b(Modifier.weight(1f).fillMaxHeight()) }
private fun DrawScope.lampGlow() = drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x44FFE9A8), Color(0x00FFE9A8)), Offset(size.width * 0.5f, size.height * 0.3f), size.width), size.width, Offset(size.width * 0.5f, size.height * 0.3f))

private val CLOTH_INK = Color(0xFFFBF6E4); private val YARN = Color(0xFFFFD773); private val GREEN = Color(0xFF33593F)
/** Four corners on the baize; each book says at once whether it takes the shape. */
@Composable internal fun Shaping(word: Word, at: List<P>, fixed: Set<P>, step: Any?, enabled: Boolean, tell: Boolean, modifier: Modifier, onChange: (List<P>) -> Unit) = Column(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { val ok = proper(at, 4)
    Pair36(a = { Book(word.name, word.old.says, true, if (tell && ok) word.old.takes(at) else null, it) }, b = { Book(word.name, word.new.says, false, if (tell && ok) word.new.takes(at) else null, it) })
    DotCloth(at, 4, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), step, enabled, fixed, ink = CLOTH_INK, thread = YARN, paper = GREEN, onChange = onChange) }

@Composable internal fun TwoBooks(stage: Stage) { var step by remember { mutableIntStateOf(0) }; var mine by remember { mutableStateOf(false) }
    when (step) { 0 -> Watch(stage) { step = 1 }
        1 -> key(1) { Splitting(stage, Words.ALL[2], listOf(P(1, 0), P(4, 1), P(5, 3), P(2, 3)), setOf(P(1, 0), P(4, 1), P(2, 3)), listOf(P(1, 0), P(4, 1), P(5, 4), P(2, 3)), "Pull the loose corner until only 'one' book takes the shape.") { step = 2 } }
        2 -> key(2) { Splitting(stage, Words.ALL[1], Make.START[1], emptySet(), splitter(Words.ALL[1])!!, "Now all four corners are yours: 'split' these two books.") { mine = it; step = 3 } }
        3 -> key(3) { Splitting(stage, Words.ALL[0], Make.START[0], emptySet(), listOf(P(1, 1), P(5, 1), P(5, 4), P(1, 4)), "Can you split these two, or do they say 'the same'?") { step = 4 } }
        else -> Question(stage, remember { Make.split(listOf(Words.ALL[4], Words.ALL[5], Words.ALL[7]).random(stage.rng), stage.rng) }) { stage.done(Keepsake("What a word means must let in every one it should, and no others. So it works both ways.", "A → B, and B → A", if (mine) "I made a shape with two square corners that is not a rectangle." else "Two square corners alone do not make a rectangle.")) } } }

/** Watch one: three triangles are held up to both books in turn. The older book is Euclid's, who gave this word only to triangles with no third side the same. */
@Composable private fun Watch(stage: Stage, next: () -> Unit) { val shown = remember { listOf(tri(4.0, 7.0, 7.0), tri(8.0, 5.0, 6.0), tri(1.0, 1.0, 1.0)).map { posed(stage, it).ps } }; var at by remember { mutableIntStateOf(-1) }; val sound = LocalSounds.current; val sort = shown.getOrNull(at)?.let { sortOf(it, 1e-6) }; val old = sort?.let { it.sides == Sides.TWO }; val new = sort?.let { it.sides != Sides.DIFF }; val split = old != null && old != new; LaunchedEffect(split) { if (split) sound.good() }
    Place(Rooms.baize, when (at) { -1 -> "Two books explain one word: do they 'mean the same'?"; 0 -> "Two sides the same: 'both' books take it."; 1 -> "All sides different: 'both' books refuse it."; else -> "All three the same: this one 'splits' the books." }, when (at) { -1 -> "Hold up a triangle to see."; 0 -> "That does not tell them apart."; 1 -> "Still nothing to tell them apart."; else -> "Newer books mostly say 'at least two'." }, high = 72, back = { lampGlow() },
        pad = { if (split) Go("Finish one yourself") { next() } else Go(if (at < 0) "Hold one up" else "Hold up another") { at++; sound.pop() } }) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Pair36(a = { Book("isosceles", "only two sides the same", true, old, it, "Old book") }, b = { Book("isosceles", "at least two sides the same", false, new, it, "New book") })
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { if (at >= 0) Figure36(shown[at], Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 14.dp), CLOTH_INK, Color(0x33FFD773), tick = Color(0xFFFFE27A)) else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) { shown.forEachIndexed { i, ps -> Figure36(ps, Modifier.weight(1f).aspectRatio(1f), CLOTH_INK.copy(alpha = 0.55f), null, marks = false, says = "Triangle ${i + 1}, waiting") } } } } } }

/**
 * Finish one, then do one. A pair that says the same can only be given up on after honest tries. [shown]: a shape that splits the two, or for a pair that says the same one that both take:
 * whoever has moved many corners in vain may ask to see it. [onDone] hears whether the learner did it alone.
 */
@Composable private fun Splitting(stage: Stage, word: Word, start: List<P>, fixed: Set<P>, shown: List<P>, ask: String, onDone: (Boolean) -> Unit) { var at by remember { mutableStateOf(start) }; var tried by remember { mutableIntStateOf(0) }; var gave by remember { mutableStateOf(false) }; var helped by remember { mutableStateOf(false) }; val sound = LocalSounds.current; val split = Words.splits(word, at); val both = Words.takes(word.old, at) && Words.takes(word.new, at); var once by remember { mutableStateOf(false) }; LaunchedEffect(both) { if (both) once = true }; LaunchedEffect(split) { if (split) sound.good() }; val done = split || gave; val odd = amiss(at, 4)
    val stuck = !done && tried >= 6 && !(word.same && once)
    Place(Rooms.baize, if (gave) "No shape splits them: they say the 'same'." else if (split) (if (helped) "Here is one: one book takes it, and the other 'refuses'." else "Split: one takes it, and the other 'refuses'.") else odd ?: ask, if (done) word.because else if (odd != null) "" else if (tried == 0) "Drag a corner, or tap a dot for it." else if (!word.same) "" else if (once && tried >= 4) "Did one book ever take what the other refused?" else if (once) "One shape fits both: now try to spoil 'just one' book." else "First make a shape that both books 'take'.", high = 72, back = { lampGlow() },
        pad = { if (done) Go(if (fixed.isNotEmpty()) "Now a whole one" else if (gave) "Now you" else "One more pair") { onDone(!helped) } else Reach { if (stuck) Pick("Show me one") { helped = true; at = shown }; if (word.same) Go("They say the same", once && tried >= 4) { gave = true; sound.good() } } }) {
        Shaping(word, at, fixed, done, !done, true, Modifier.fillMaxSize()) { at = it; tried++ } } }
