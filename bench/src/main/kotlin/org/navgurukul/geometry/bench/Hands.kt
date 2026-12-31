package org.navgurukul.geometry.bench

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput

// Hands and eyes for tests that play a topic through to its end. Give controls a Modifier.testTag("name").

private val clicks = SemanticsMatcher("can be tapped") { it.config.getOrNull(SemanticsActions.OnClick) != null && !it.config.contains(SemanticsProperties.Disabled) }

/** Taps the button called [name], in words or in its spoken name; if there is none, one whose words contain it. So "clockwise" is never taken for "anticlockwise" while both are there. */
fun TopicBench.tapOn(name: String, nth: Int = 0, ms: Long = 400) {
    val said = SemanticsMatcher("says '$name'") { n -> (n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: "").contains(name) || (n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "").contains(name) }
    val exact = SemanticsMatcher("is called '$name'") { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } == name || n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() == name }
    val merged = rule.onAllNodes(clicks and exact).takeIf { it.fetchSemanticsNodes().size > nth } ?: rule.onAllNodes(clicks and said)
    if (merged.fetchSemanticsNodes().size <= nth) throw AssertionError("Nothing to tap called '$name'. On screen: ${onScreen()}")
    merged[nth].performSemanticsAction(SemanticsActions.OnClick); tick(ms)
}
/** Types on MathKeys. */
fun TopicBench.type(text: String) { val said = mapOf('−' to "minus", '+' to "plus", '×' to "times", '/' to "over", '=' to "equals", '^' to "to the power", '²' to "squared")
    for (c in text) { rule.onAllNodes(clicks and hasContentDescription(said[c] ?: "$c"))[0].performSemanticsAction(SemanticsActions.OnClick); tick(100) } }
/** For tests that import it: [TopicBench] itself now has words(), so a test that is called words() does not compile, where it used to call itself for ever. */
@Suppress("EXTENSION_SHADOWED_BY_MEMBER") fun TopicBench.words(): String = this.words()
fun TopicBench.sees(text: String): Boolean = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() || rule.onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
/** True when something called exactly [name] can be tapped now: unlike [sees], a sentence with the same words in it does not count. */
fun TopicBench.offers(name: String): Boolean = rule.onAllNodes(clicks and SemanticsMatcher("is called '$name'") { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } == name || n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() == name }).fetchSemanticsNodes().isNotEmpty()
fun TopicBench.has(tag: String): Boolean = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
/** Moves a control that offers setProgress (a slider or dial) to [value]. */
fun TopicBench.slide(tag: String, value: Float, nth: Int = 0) { rule.onAllNodes(hasTestTag(tag))[nth].performSemanticsAction(SemanticsActions.SetProgress) { it(value) }; tick(200) }
/** Drags inside the control tagged [tag] (or the whole screen) along [path], slowly, with frames drawn on the way. Lifts at the end unless [hold]. */
fun TopicBench.dragOn(tag: String? = null, steps: Int = 12, hold: Boolean = false, path: TouchInjectionScope.() -> Pair<Offset, Offset>) {
    // The whole movement goes to the screen itself: the dragged thing may rightly be gone before the finger lifts.
    fun node() = rule.onRoot()
    val from = if (tag == null) Offset.Zero else rule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot
    var a = Offset.Zero; var b = Offset.Zero
    (if (tag == null) rule.onRoot() else rule.onNodeWithTag(tag)).performTouchInput { val p = path(); a = p.first + from; b = p.second + from }
    node().performTouchInput { down(a) }
    for (i in 1..steps) { node().performTouchInput { moveTo(a + (b - a) * (i / steps.toFloat())) }; tick(20) }
    if (!hold) { node().performTouchInput { up() }; tick(300) }
}
/**
 * One finger goes round a point of the control tagged [tag] (or of the whole screen), for dials, wheels and rings: [by] degrees, anticlockwise above 0 and more than a full turn if you like,
 * starting in the direction [from] (0 is to the right, 90 up), [r] pixels out, about [about]. It rests before it lifts, so that nothing rolls on. Keeps touching with [hold]: then [letGo].
 */
fun TopicBench.roundOn(tag: String? = null, by: Double, from: Double = 0.0, r: Float? = null, hold: Boolean = false, about: TouchInjectionScope.() -> Offset = { center }) {
    val corner = if (tag == null) Offset.Zero else rule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot; var c = Offset.Zero; var far = 0f
    (if (tag == null) rule.onRoot() else rule.onNodeWithTag(tag)).performTouchInput { c = about() + corner; far = r ?: (0.35f * minOf(width, height)) }
    val n = (kotlin.math.abs(by) / 6).toInt() + 1; fun at(i: Int) = ((from + by * i / n) * Math.PI / 180).let { c + Offset(kotlin.math.cos(it).toFloat(), -kotlin.math.sin(it).toFloat()) * far }
    rule.onRoot().performTouchInput { down(at(0)) }; tick(16); for (i in 1..n) { rule.onRoot().performTouchInput { moveTo(at(i)) }; tick(16) }
    tick(150); rule.onRoot().performTouchInput { moveTo(at(n) + Offset(0.4f, 0f)) }; tick(16); if (!hold) letGo()
}
fun TopicBench.letGo() { rule.onRoot().performTouchInput { up() }; tick(300) }
@Deprecated("The lift belongs to the screen", ReplaceWith("letGo()")) fun TopicBench.letGo(@Suppress("UNUSED_PARAMETER") tag: String?) = letGo()
/** Two fingers inside the control tagged [tag] (or the whole screen): the [first] and the [second] each go along their own path, together, with frames on the way. Lift with [letGoBoth] after [hold]. */
fun TopicBench.twoOn(tag: String? = null, steps: Int = 12, hold: Boolean = false, first: TouchInjectionScope.() -> Pair<Offset, Offset>, second: TouchInjectionScope.() -> Pair<Offset, Offset>) =
    fingers(tag, steps, hold) { val a = first(); val b = second(); { t -> a.first + (a.second - a.first) * t to b.first + (b.second - b.first) * t } }
/** Two fingers that turn (degrees, anticlockwise above 0), stretch by [grow] times and slide by [by] pixels, about [about]; they start [apart] pixels from each other. */
fun TopicBench.twistOn(tag: String? = null, turn: Double = 0.0, grow: Double = 1.0, by: Offset = Offset.Zero, apart: Float = 200f, steps: Int = 24, hold: Boolean = false, about: TouchInjectionScope.() -> Offset = { center }) =
    fingers(tag, steps, hold) { val c = about(); { t -> val a = -turn * t * Math.PI / 180; val r = apart / 2 * (1 + (grow - 1) * t).toFloat(); val u = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * r; c + by * t - u to c + by * t + u } }
private fun TopicBench.fingers(tag: String?, steps: Int, hold: Boolean, path: TouchInjectionScope.() -> (Float) -> Pair<Offset, Offset>) {
    val from = if (tag == null) Offset.Zero else rule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot; lateinit var at: (Float) -> Pair<Offset, Offset>
    (if (tag == null) rule.onRoot() else rule.onNodeWithTag(tag)).performTouchInput { at = path() }
    rule.onRoot().performTouchInput { down(0, at(0f).first + from) }; tick(20); rule.onRoot().performTouchInput { down(1, at(0f).second + from) }; tick(20)
    for (i in 1..steps) { val (a, b) = at(i / steps.toFloat()); rule.onRoot().performTouchInput { updatePointerTo(0, a + from); updatePointerTo(1, b + from); move() }; tick(20) }
    if (!hold) letGoBoth()
}
fun TopicBench.letGoBoth() { rule.onRoot().performTouchInput { up(1) }; tick(20); rule.onRoot().performTouchInput { up(0) }; tick(300) }
/** Taps [names] in turn, whichever is there, until the topic says it is done. */
fun TopicBench.tapToTheEnd(h: Heard, vararg names: String, most: Int = 30) { repeat(most) { if (h.done) return; val n = names.firstOrNull { sees(it) } ?: throw AssertionError("Stuck. On screen: ${onScreen()}"); tapOn(n, ms = 900) }; if (!h.done) throw AssertionError("Never finished. On screen: ${onScreen()}") }
