package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.AngleIs
import org.navgurukul.geometry.core.geo.Fact
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.angle
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Ella

class BoardTest : Pics() {
    private var fig by mutableStateOf(Figure())
    private val tri = Figure.of("ABC", P(0, 0), P(8, 0), P(3, 6)).mid("M", "AB").foot("D", "C", "AB").join("CM")
    /** Pulls a bead by some dp, with frames on the way. */
    private fun pull(name: String, x: Float, y: Float, lift: Boolean = true) { val n = rule.onNodeWithTag("point $name"); val c = n.getBoundsInRoot().let { androidx.compose.ui.geometry.Offset((it.left + it.right).value, (it.top + it.bottom).value) } // px at 2 a dp
        rule.onRoot().performTouchInput { down(c) }; for (i in 1..10) { rule.onRoot().performTouchInput { moveTo(c + androidx.compose.ui.geometry.Offset(x, y) * (2f * i / 10)) }; tick(16) }; if (lift) { rule.onRoot().performTouchInput { up() }; tick(300) } }

    /** On its way to a new place a word never passes over anything, and it always arrives, fully shown. */
    @Test fun wordsNeverCrossALineOnTheirWay() { lateinit var n: Names; put { n = rememberNames().let { Names(it.set, 1f, true) } }; val r = kotlin.random.Random(12); fun some() = androidx.compose.ui.geometry.Offset(r.nextFloat() * 200, r.nextFloat() * 200)
        var glid = 0; var hid = 0
        repeat(5000) { k -> val wall = 60f + r.nextFloat() * 80; val free = { o: androidx.compose.ui.geometry.Offset -> kotlin.math.abs(o.x - wall) > 12f }; fun open(): androidx.compose.ui.geometry.Offset { while (true) { val o = some(); if (free(o)) return o } }
            val key = "w$k"; val a = open(); val b = open(); assertEquals(a, n.glide(key, a, free)); var last = a
            for (i in 0 until 60) { last = n.glide(key, b, free); assertTrue("on the wall at $last", free(last)); if (i == 0) if (last == b) hid++ else glid++; n.step(1 / 60f) }
            assertEquals(b, last); assertEquals(1f, n.shown(key), 0f) }
        assertTrue("$glid glided, $hid appeared", glid > 1000 && hid > 1000) }

    @Test fun aPointIsPulledAndTheRestFollows() { fig = tri; var trail: Trail = emptyList(); var held = ""
        put { Box(Modifier.fillMaxSize().padding(10.dp).background(Ella.white, RoundedCornerShape(24.dp))) { Board(fig, { fig = it }, free = setOf("C"), onHold = { held = it }, onLift = { _, t -> trail = t }, tags = listOf(inCorner("${Math.round(angle(fig["A"], fig["C"], fig["B"]))}°", fig["A"], fig["C"], fig["B"]))) { p -> corner(p, fig["A"], fig["C"], fig["B"]); side(p, fig["C"], fig["D"], Ella.purple, dash = true); corner(p, fig["C"], fig["D"], fig["B"], Ella.blue) } } }
        shoot("board"); val was = fig["C"]; pull("C", 60f, 40f, lift = false); shoot("board-held-first"); tick(300); shoot("board-held"); rule.onRoot().performTouchInput { up() }; tick(400); shoot("board-pulled")
        assertEquals("C", held); assertTrue("C moved from $was to ${fig["C"]}", fig["C"].x > was.x + 1 && fig["C"].y < was.y - 0.5); assertTrue(fig["M"].near(mid(fig["A"], fig["B"]))); assertEquals(fig["C"].x, fig["D"].x, 1e-9); assertTrue("trail of ${trail.size}", trail.size >= 10 && trail.last().first >= 0) }

    @Test fun aPointSnapsToRoundPlacesAndStaysOnTheBoard() { fig = tri; put { Board(fig, { fig = it }, free = setOf("B", "C"), snap = 1.0) }; pull("C", 37f, 21f); assertEquals(Math.round(fig["C"].x).toDouble(), fig["C"].x, 1e-9); assertEquals(Math.round(fig["C"].y).toDouble(), fig["C"].y, 1e-9)
        pull("B", 900f, 0f); val b = rule.onNodeWithTag("point B").getBoundsInRoot(); assertTrue("B went off: $b", b.right.value <= 364) }

    @Test fun arrowsMoveAPointWithoutDragging() { fig = tri; put { Board(fig, { fig = it }, free = setOf("C"), snap = 1.0) }
        rule.onNodeWithTag("point C").performSemanticsAction(SemanticsActions.OnClick); tick(); shoot("board-arrows"); rule.onNodeWithContentDescription("C right").performSemanticsAction(SemanticsActions.OnClick); tick(); rule.onNodeWithContentDescription("C up").performSemanticsAction(SemanticsActions.OnClick); tick(); assertEquals(P(4, 7), fig["C"])
        // A plain tap with a finger opens the arrows too, and does not move the point.
        fig = tri; put { Board(fig, { fig = it }, free = setOf("C")) }; val c = rule.onNodeWithTag("point C").getBoundsInRoot(); rule.onRoot().performTouchInput { down(androidx.compose.ui.geometry.Offset((c.left + c.right).value, (c.top + c.bottom).value)); up() }; tick(); rule.onNodeWithContentDescription("C left").assertExists(); assertEquals(P(3, 6), fig["C"]) }

    @Test fun givenMarks() { val f = Figure.of("ABCD", P(0, 0), P(7, 0), P(9, 5), P(2, 5)).meet("X", "AC", "BD").join("AC", "BD"); fig = f
        val facts = listOf("AB ∥ CD", "BC ∥ DA", "AB = CD", "AX = XC", "∠XAB = ∠XCD", "∠XBA = ∠XDC", "BC = 5.4").map { Fact.read(it)!! }
        put { Board(fig, { fig = it }, given = facts, glow = Fact.read("AB = CD")!!.parts()) }; shoot("board-given")
        fig = Figure.of("ABC", P(0, 0), P(8, 0), P(0, 5)).circle("k", "A", "C").join("AB"); put { Board(fig, { fig = it }, given = listOf(Fact.read("AB ⟂ AC")!!, AngleIs("ABC", 32), Fact.read("AC = 5")!!), glow = listOf(org.navgurukul.geometry.core.geo.Corner("BAC"), org.navgurukul.geometry.core.geo.Dot("C"))) }; shoot("board-circle") }
}
