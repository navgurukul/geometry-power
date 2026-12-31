package org.navgurukul.geometry.bench

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult

private val anything = SemanticsMatcher("anything") { true }
private val SemanticsNode.says get() = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.trim().orEmpty()
private fun SemanticsNode.inside(what: (SemanticsNode) -> Boolean) = generateSequence(this) { it.parent }.any(what)
/** The end of a sentence: not the dot of "1." in a list, and not a "?" that stands for a number. */
private val SENTENCE = Regex("(?<=\\p{L}|\\s\\d{1,9}|[°'’)²])[.?!](?=\\s|$)")

/**
 * What a picture may show and a tired eye may miss: more than three sentences or 34 words to read at once, words or buttons half hidden at the edge of what scrolls, a word broken in the middle because its
 * button was squeezed, a main button in two lines, words lying over a button. These are hints, printed as SAY lines with the name of the picture: look at each and mend it, or know why it is fine.
 * Words drawn on a Canvas by hand are not seen here.
 */
internal fun TopicBench.faults(dp: Float): List<String> { val out = ArrayList<String>()
    val nodes = rule.onAllNodes(anything).fetchSemanticsNodes().filter { it.size.width > 0 && it.size.height > 0 }
    fun SemanticsNode.pressed() = inside { SemanticsActions.OnClick in it.config }
    val told = nodes.filter { it.says.isNotEmpty() && !it.pressed() && !it.boundsInRoot.isEmpty }.map { it.says }; val n = told.sumOf { SENTENCE.findAll(it).count() }
    val many = told.sumOf { t -> t.split(Regex("\\s+")).count { w -> w.any(Char::isLetter) } }; if (n > 3 || n > 1 && many > 34) out += "$n sentences, $many words: ${told.joinToString(" / ")}"
    for (x in nodes) if ((x.says.isNotEmpty() || SemanticsActions.OnClick in x.config) && x.parent?.inside { SemanticsActions.ScrollBy in it.config } == true) { val seen = x.boundsInRoot.height; val name = x.says.ifEmpty { x.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty() }
        if (seen < x.size.height - 3 * dp) out += if (seen <= 0) "'$name' is out of sight until one scrolls" else "'$name' is partly hidden" }
    val loud = nodes.filter { it.says.isNotEmpty() && !it.boundsInRoot.isEmpty }
    for ((i, a) in loud.withIndex()) for (b in loud.drop(i + 1)) if (a.pressed() != b.pressed() || a.pressed()) { if (a.inside { it.id == b.id } || b.inside { it.id == a.id }) continue
        val both = a.boundsInRoot.intersect(b.boundsInRoot); if (both.width > 4 * dp && both.height > 4 * dp) out += "'${a.says}' and '${b.says}' overlap" }
    for (x in rule.onAllNodes(anything, useUnmergedTree = true).fetchSemanticsNodes()) { val got = ArrayList<TextLayoutResult>(); x.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(got); val l = got.firstOrNull() ?: continue; val t = l.layoutInput.text.text
        for (k in 0 until l.lineCount - 1) { val e = l.getLineEnd(k); if (e in 1 until t.length && t[e - 1].isLetterOrDigit() && t[e].isLetterOrDigit()) { out += "'$t' is broken in the middle of a word"; break } }
        if (l.lineCount > 1 && l.layoutInput.style.fontSize.value >= 26 && x.pressed()) out += "the main button '$t' takes ${l.lineCount} lines" }
    return out.distinct() }
