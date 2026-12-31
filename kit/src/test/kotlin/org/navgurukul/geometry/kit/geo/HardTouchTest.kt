package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Buttons
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.QuietButton
import org.navgurukul.geometry.kit.QuietSpot
import org.navgurukul.geometry.kit.finger
import org.navgurukul.geometry.kit.fingerFor
import org.navgurukul.geometry.kit.onSlip
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes

/** Touches at bad moments: the screen changes under the finger, or the touch was never ours. Nothing may crash or stay stuck. */
class HardTouchTest : Pics() {
    private var fig by mutableStateOf(Figure()); private var free by mutableStateOf(setOf("C")); private val tri = Figure.of("ABC", P(0, 0), P(8, 0), P(3, 6))
    private fun at(name: String) = rule.onNodeWithTag("point $name").getBoundsInRoot().let { Offset((it.left + it.right).value, (it.top + it.bottom).value) } // px at 2 a dp
    private fun down(o: Offset) = rule.onRoot().performTouchInput { down(o) }
    private fun to(o: Offset) { rule.onRoot().performTouchInput { moveTo(o) }; tick(32) }
    private fun up() { rule.onRoot().performTouchInput { up() }; tick(100) }

    @Test fun aBoardMayStartEmpty() { fig = Figure(); put { Board(fig, { fig = it }) }; down(Offset(200f, 400f)); to(Offset(260f, 460f)); up(); fig = fig.free("A", 5, 5); tick(); val c = at("A"); down(c); to(c + Offset(60f, 0f)); up(); assertTrue(fig["A"].x > 5) }
    @Test fun aPointCanBeFixedUnderTheFinger() { fig = tri; free = setOf("B", "C"); var lifts = 0; put { Board(fig, { fig = it; if (it["C"].x > 4) free = setOf("B") }, free = free, onLift = { _, _ -> lifts++ }) }
        val c = at("C"); down(c); for (i in 1..12) to(c + Offset(12f * i, 0f)); val kept = fig["C"]; for (i in 1..5) to(c + Offset(150f, 20f * i)); assertEquals(kept, fig["C"]); up(); assertEquals(1, lifts)
        // and the board still listens
        val b = at("B"); down(b); to(b + Offset(-60f, 0f)); up(); assertTrue(fig["B"].x < 7.5); assertEquals(kept, fig["C"]) }
    @Test fun thePointHeldMayVanish() { fig = tri; free = setOf("C"); put { Board(fig, { fig = it }, free = free) }; val c = at("C"); down(c); to(c + Offset(20f, 0f)); fig = Figure.of("PQ", P(1, 1), P(6, 3)); free = setOf("P"); tick(); to(c + Offset(40f, 0f)); up(); assertEquals(P(1, 1), fig["P"]); val p = at("P"); down(p); to(p + Offset(40f, 0f)); up(); assertNotEquals(P(1, 1), fig["P"]) }
    /** A dial with places on it: a finger may start on any of them, and a screen reader can still press them. */
    @Test fun fingersPassThroughAQuietSpot() { var far = 0f; var taps = 0; var pressed = 0; val at = Offset(300f, 600f); put { Box(Modifier.fillMaxSize().finger({ true }, { _, by -> far += by.x }, { _, tapped -> if (tapped) taps++ })); QuietSpot("Leaf 1", at) { pressed++ } }
        down(at); for (i in 1..5) to(at + Offset(20f * i, 0f)); up(); assertEquals(100f, far, 0.5f); down(at); up(); assertEquals(1, taps); assertEquals(0, pressed); rule.onNodeWithContentDescription("Leaf 1").performSemanticsAction(SemanticsActions.OnClick); assertEquals(1, pressed) }
    /** One long pull does one step: what is left of it is lost, and the next touch counts again. */
    @Test fun aStrokeEndsWithItsStep() { var step by mutableStateOf(0); var far = 0f; val ends = ArrayList<Boolean>(); put { Box(Modifier.fillMaxSize().fingerFor(step, { true }, { _, by -> far += by.x; if (far >= 60f && step == 0) step = 1 }, { _, tapped -> ends += tapped })) }
        val at = Offset(200f, 600f); down(at); for (i in 1..10) to(at + Offset(20f * i, 0f)); assertEquals(1, step); assertEquals(60f, far, 0.5f); assertEquals(listOf(false), ends); up(); assertEquals(1, ends.size); down(at); to(at + Offset(50f, 0f)); up(); assertEquals(110f, far, 0.5f); assertEquals(2, ends.size) }
    /** The last move of a stroke ends the step and the finger lifts at once: the very next touch counts. */
    @Test fun theTouchAfterAFinishedStepCounts() { var step by mutableStateOf(0); var far = 0f; val ends = ArrayList<Boolean>(); put { Box(Modifier.fillMaxSize().fingerFor(step, { true }, { _, by -> far += by.x; if (far >= 60f && step == 0) step = 1 }, { _, tapped -> ends += tapped })) }
        val at = Offset(200f, 600f); down(at); for (i in 1..3) to(at + Offset(20f * i, 0f)); assertEquals(1, step); up(); assertEquals(listOf(false), ends); down(at); to(at + Offset(50f, 0f)); up(); assertEquals(110f, far, 0.5f); down(at); up(); assertEquals(listOf(false, false, true), ends) }
    /** The bench hears of a scene that slides away under a finger. */
    @Test fun aSceneThatSlidesIsNoticed() { var gap by mutableStateOf(0); val slips = ArrayList<Float>(); onSlip = { slips += it }
        try { put { Column { Box(Modifier.height(gap.dp)); Box(Modifier.size(300.dp).finger({ true })) } }; val at = Offset(300f, 300f); down(at); to(at + Offset(40f, 0f)); up(); assertTrue(slips.isEmpty()); down(at); gap = 60; tick(); to(at + Offset(40f, 0f)); up(); assertEquals(listOf(120f), slips) } finally { onSlip = null } }
    /** New words above a scene push it down under a finger that rests: that is still a tap. */
    @Test fun aSceneThatMovesUnderARestingFinger() { var gap by mutableStateOf(0); val taps = ArrayList<Boolean>(); put { Column { Box(Modifier.height(gap.dp)); Box(Modifier.size(300.dp).finger({ true }, onUp = { _, t -> taps += t })) } }
        val at = Offset(300f, 300f); down(at); gap = 60; tick(); to(at + Offset(1f, 0f)); up(); assertEquals(listOf(true), taps) }
    /** While words push the scene along, only the finger's own movement is told: a resting finger moves nothing, and a drag goes on without a jump. */
    @Test fun aSlidingSceneMovesNothing() { var gap by mutableStateOf(0); val moves = ArrayList<Offset>(); put { Column { Box(Modifier.height(gap.dp)); Box(Modifier.size(300.dp).finger({ true }, { _, by -> moves += by })) } }
        val at = Offset(300f, 300f); down(at); to(at + Offset(20f, 0f)); assertEquals(listOf(Offset(20f, 0f)), moves); gap = 60; tick(); to(at + Offset(21f, 0f)); to(at + Offset(22f, 1f)); assertEquals("a finger at rest", 1, moves.size)
        to(at + Offset(60f, 10f)); assertEquals(2, moves.size); assertEquals(40f, moves[1].x, 0.1f); assertEquals(10f, moves[1].y, 0.1f); to(at + Offset(80f, 10f)); assertEquals(20f, moves[2].x, 0.1f); assertEquals(0f, moves[2].y, 0.1f); up() }
    /** A scene asleep hears a button that stands outside it. */
    @Test fun aButtonOutsideWakesAScene() { var frames = 0; lateinit var awake: Awake; put { awake = rememberAwake(2f); rememberFrames(awake = awake) { frames++ }; Column { Box(Modifier.size(100.dp).wakes(awake)); MainButton("Go", {}) } }
        tick(4000); assertTrue("after $frames frames", awake.asleep); val was = frames; tick(500); assertEquals(was, frames); rule.onNodeWithText("Go").performSemanticsAction(SemanticsActions.OnClick); tick(50); tick(500); assertTrue("asleep ${awake.asleep}, $was then $frames", !awake.asleep && frames > was + 5) }
    /** Two buttons stand side by side while their words fit, and one above the other when they do not. */
    @Test fun buttonsStackWhenTheyMust() { var long by mutableStateOf(false); put { Buttons(Modifier.width(300.dp)) { MainButton(if (long) "Open the gate" else "Go", {}); QuietButton("Hint, please", {}) } }
        fun top(s: String) = rule.onNodeWithText(s).getBoundsInRoot().let { (it.top + it.bottom).value / 2 }
        assertEquals(top("Go"), top("Hint, please"), 6f); long = true; tick(); assertTrue(top("Hint, please") > top("Open the gate") + 40) }
    /** A solid that does not listen must not remember the touch: once it may be turned, a flick sets it rolling. */
    @Test fun aSolidThatRefusesATouchForgetsIt() { val s = Solid.cube(3); val eye = Eye(); var turns by mutableStateOf(false); put { Solid3(s, eye = eye, turns = turns) }; val t = eye.turn; down(Offset(300f, 700f)); to(Offset(400f, 700f)); turns = true; tick(); up(); assertEquals(t, eye.turn, 0.0)
        down(Offset(300f, 700f)); for (i in 1..8) to(Offset(300f + 20 * i, 700f)); up(); assertTrue(eye.turn < t - 10); tick(3000); val rest = eye.turn; tick(400); assertEquals(rest, eye.turn, 1e-9) }
}
