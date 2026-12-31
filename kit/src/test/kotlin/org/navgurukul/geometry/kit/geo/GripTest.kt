package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.Move
import org.navgurukul.geometry.core.geo.P
import kotlin.random.Random

class GripTest : Pics() {
    private val plot = Plot(Rect(0f, 0f, 720f, 1480f), Span(P(0, 0), P(18, 37))) // 40 px a step
    private var film by mutableStateOf(Move.STAY); private var was = Move.STAY; private var last: Grip? = null; private var ends = 0
    private fun two(from: List<Offset>, to: List<Offset>, steps: Int = 12) { rule.onRoot().performTouchInput { down(0, from[0]) }; tick(16); rule.onRoot().performTouchInput { down(1, from[1]) }; tick(16); for (i in 1..steps) { rule.onRoot().performTouchInput { for (k in 0..1) updatePointerTo(k, from[k] + (to[k] - from[k]) * (i / steps.toFloat())); move() }; tick(16) } }
    private fun up() { rule.onRoot().performTouchInput { up(1) }; tick(16); rule.onRoot().performTouchInput { up(0) }; tick(50) }
    private fun Modifier.film(one: Boolean = false) = grip({ plot }, one, onEnd = { was = film; ends++ }) { last = it; film = was then it.move }
    private fun px(p: P) = plot.at(p)
    private fun near(a: P, b: P, by: Double = 0.05) = assertTrue("$a is not $b", a.near(b, by))

    /** The move told is the one that carries both first touches to where the fingers are, however they went, and turns are counted past a full one. */
    @Test fun movesTakeTheFingersWithThem() { val r = Random(3); fun p() = P(r.nextDouble(20.0), r.nextDouble(20.0))
        repeat(3000) { val a = p(); val b = p(); if ((a far b) < 1) return@repeat; val m = Move.grow(p(), r.nextDouble(0.3, 3.0)) then Move.spin(p(), r.nextDouble(-170.0, 170.0)) then Move.slide(p()); val g = Grip(listOf(a, b)).on(listOf(m.apply(a), m.apply(b))); assertTrue(g.move.same(m, 1e-6)); assertEquals(m.size, g.grow, 1e-9); assertEquals(m.turn, g.turn, 1e-6); near(g.about, (a + b) / 2.0, 1e-9) }
        for (way in listOf(1, -1)) { var g = Grip(listOf(P(0, 0), P(4, 0))); for (i in 1..210) { val m = Move.spin(P(2, 0), 5.0 * i * way); g = g.on(listOf(m.apply(P(0, 0)), m.apply(P(4, 0)))) }; assertEquals(1050.0 * way, g.turn, 1e-6); assertEquals(1.0, g.grow, 1e-9) }
        val one = Grip(listOf(P(1, 1))).on(listOf(P(4, 5))); assertFalse(one.two); assertTrue(one.move.same(Move.slide(3, 4))); assertEquals(1.0, one.grow, 0.0)
        val thumbs = Grip(listOf(P(0, 0), P(0.01, 0.0)), least = 1.0).on(listOf(P(0, 0), P(0, 3))); assertEquals("fingers that start together don't blow it up", 3.0, thumbs.grow, 1e-9) }
    @Test fun twoFingersTurnStretchAndSlide() { film = Move.STAY; put { Canvas(Modifier.fillMaxSize().film()) { shape(plot, listOf(P(6, 12), P(12, 12), P(8, 18)).map(film::apply)) } }
        val a = P(6, 20); val b = P(12, 20); val m = Move.grow(P(9, 20), 1.5) then Move.spin(P(9, 20), 40.0) then Move.slide(1, -3); two(listOf(px(a), px(b)), listOf(px(m.apply(a)), px(m.apply(b)))); shoot("grip-two")
        near(film.apply(a), m.apply(a)); near(film.apply(P(8, 14)), m.apply(P(8, 14)), 0.1); assertEquals(1.5, last!!.grow, 0.02); assertEquals(40.0, last!!.turn, 0.5); up(); assertEquals(1, ends)
        // A second grip goes on from where the first ended, and one finger alone does nothing.
        two(listOf(px(a), px(b)), listOf(px(a), px(b)), 2); up(); near(film.apply(P(8, 14)), m.apply(P(8, 14)), 0.1); val now = film; rule.onRoot().performTouchInput { down(px(a)) }; tick(); rule.onRoot().performTouchInput { moveTo(px(b)) }; tick(); rule.onRoot().performTouchInput { up() }; tick(); assertTrue(film.same(now)) }
    /** One finger pushes; a second ends that and holds; the finger left over does nothing until both are up. */
    @Test fun oneFingerMayPushToo() { film = Move.STAY; put { Canvas(Modifier.fillMaxSize().film(one = true)) { } }; val a = P(5, 20); rule.onRoot().performTouchInput { down(0, px(a)) }; tick(); rule.onRoot().performTouchInput { moveTo(0, px(P(8, 22))) }; tick(); assertTrue(film.same(Move.slide(3, 2), 0.05))
        rule.onRoot().performTouchInput { down(1, px(P(8, 12))) }; tick(); assertEquals(1, ends); for (i in 1..9) { rule.onRoot().performTouchInput { moveTo(0, px(Move.spin(P(8, 12), 10.0 * i).apply(P(8, 22)))) }; tick(16) }; assertEquals(90.0, last!!.turn, 0.5); near(film.apply(Move.slide(-3, -2).apply(P(8, 12))), P(8, 12)) // the still finger is the pin
        rule.onRoot().performTouchInput { up(1) }; tick(); val now = film; rule.onRoot().performTouchInput { moveTo(0, px(P(2, 2))) }; tick(); assertTrue(film.same(now)); rule.onRoot().performTouchInput { up(0) }; tick(); assertEquals(2, ends) }
    /** Round a board: one finger pulls a point, two take the whole figure, and the point held at that moment stays where it was. */
    @Test fun beadsAndTwoFingersLiveTogether() { film = Move.STAY; var fig by mutableStateOf(Figure.of("ABC", P(4, 12), P(13, 12), P(8, 20))); var lifts = 0; put { Box(Modifier.fillMaxSize().film()) { Board(fig, { fig = it }, onLift = { _, _ -> lifts++ }) } }
        fun at(n: String) = rule.onNodeWithTag("point $n").getBoundsInRoot().let { Offset((it.left + it.right).value, (it.top + it.bottom).value) }
        val c = at("C"); rule.onRoot().performTouchInput { down(0, c) }; tick(); for (i in 1..5) { rule.onRoot().performTouchInput { moveTo(0, c + Offset(8f * i, 0f)) }; tick(16) }; val pulled = fig; assertTrue(fig["C"].x > 8.3); assertTrue(film.same(Move.STAY))
        rule.onRoot().performTouchInput { down(1, c + Offset(40f, 400f)) }; tick(); assertEquals(1, lifts); for (i in 1..8) { rule.onRoot().performTouchInput { updatePointerTo(0, c + Offset(40f, -20f * i)); updatePointerTo(1, c + Offset(40f, 400f + 20f * i)); move() }; tick(16) }; assertEquals(1.8, last!!.grow, 0.02); assertEquals(pulled["C"], fig["C"]); up(); assertEquals(0.0, last!!.turn, 0.5)
        val b = at("B"); rule.onRoot().performTouchInput { down(b) }; tick(); rule.onRoot().performTouchInput { moveTo(b + Offset(-60f, 0f)) }; tick(); rule.onRoot().performTouchInput { up() }; tick(); assertTrue("beads still listen", fig["B"].x < 12.5) }
    /** One finger on the handle, or taps, do all that two fingers do. */
    @Test fun aHandleAndButtonsDoTheSame() { film = Move.STAY; was = film; val hub = P(9, 18); val knob = P(14, 18); put { Box(Modifier.fillMaxSize()) { Canvas(Modifier.fillMaxSize()) { shape(plot, listOf(P(6, 16), P(12, 16), P(8, 21)).map(film::apply)) }
            GripHandle(plot, hub, film.apply(knob), "the sheet", grows = true, onEnd = { was = film; ends++ }) { last = it; film = was then it.move }; GripKeys(hub, Modifier.align(Alignment.BottomCenter).padding(20.dp), "the sheet", turn = 1.0, grow = 1.25, slide = 1.0) { film = film then it; was = film } } }; shoot("grip-handle")
        rule.onRoot().performTouchInput { down(px(knob) + Offset(6f, 4f)) }; tick(16); for (i in 1..40) { rule.onRoot().performTouchInput { moveTo(px(Move.spin(hub, 10.0 * i).apply(knob)) + Offset(6f, 4f)) }; tick(16); assertEquals("step $i", 10.0 * i, last!!.turn, 0.2) }; near(film.apply(hub), hub); shoot("grip-handle-turned")
        rule.onRoot().performTouchInput { moveTo(px(Move.spin(hub, 400.0).apply(P(16.5, 18.0))) + Offset(6f, 4f)) }; tick(16); assertEquals(1.5, last!!.grow, 0.02); rule.onRoot().performTouchInput { up() }; tick(); assertEquals(1, ends)
        film = Move.STAY; was = film; tick(); fun press(n: String) { rule.onNodeWithContentDescription(n).performSemanticsAction(SemanticsActions.OnClick); tick() }
        repeat(3) { press("Turn the sheet anticlockwise") }; assertTrue(film.same(Move.spin(hub, 3.0))); repeat(4) { press("Turn the sheet clockwise") }; assertTrue(film.same(Move.spin(hub, -1.0))); film = Move.STAY; tick(); press("Make the sheet bigger"); assertTrue(film.same(Move.grow(hub, 1.25))); press("Make the sheet smaller"); assertTrue(film.same(Move.STAY)); press("The sheet up"); assertTrue(film.same(Move.slide(0, 1))); film = Move.STAY; tick()
        // held down, it goes on turning; a real tap turns once
        rule.onNodeWithContentDescription("Turn the sheet anticlockwise").performTouchInput { down(center) }; tick(40); rule.onNodeWithContentDescription("Turn the sheet anticlockwise").performTouchInput { up() }; tick(); assertEquals(1.0, film.turn, 1e-9); rule.onNodeWithContentDescription("Turn the sheet anticlockwise").performTouchInput { down(center) }; tick(1500); rule.onNodeWithContentDescription("Turn the sheet anticlockwise").performTouchInput { up() }; tick(); val t = film.turn; assertTrue("$t", t > 10); tick(1000); assertEquals(t, film.turn, 0.0) }
}
