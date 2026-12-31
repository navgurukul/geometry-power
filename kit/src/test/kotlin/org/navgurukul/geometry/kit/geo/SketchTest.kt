package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Drawn
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.along
import org.navgurukul.geometry.kit.Awake
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.rememberFrames
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class SketchTest : Pics() {
    private fun ink(ps: List<Offset>, lift: Boolean = true) { val n = rule.onNodeWithTag("sketch"); n.performTouchInput { down(ps[0]) }; ps.drop(1).forEachIndexed { i, p -> n.performTouchInput { moveTo(p) }; if (i % 6 == 0) tick(16) }; if (lift) { n.performTouchInput { up() }; tick(700) } }
    /** Straight strokes with a shaky hand. */
    private fun shaky(c: List<Offset>, r: Random = Random(1)) = c.zipWithNext().flatMap { (a, b) -> List(24) { a + (b - a) * (it / 24f) + Offset(r.nextFloat() * 5 - 2.5f, r.nextFloat() * 5 - 2.5f) } } + c.last()

    @Test fun drawingIsReadAndTidied() { val got = ArrayList<Drawn>(); val pad = Sketch(); put { Box(Modifier.fillMaxSize().padding(10.dp).background(Ella.white, RoundedCornerShape(24.dp))) { SketchPad({ got += it }, sketch = pad) } }
        ink(shaky(listOf(Offset(150f, 1000f), Offset(560f, 940f), Offset(330f, 420f), Offset(154f, 1006f))), lift = false); shoot("sketch-drawing"); rule.onNodeWithTag("sketch").performTouchInput { up() }; tick(100); shoot("sketch-settling"); tick(700); shoot("sketch-triangle")
        val t = got.single(); assertTrue("read as $t", t is Drawn.Poly && t.closed && t.ps.size == 3); val p = (t as Drawn.Poly).ps.minBy { it.y }; assertEquals("in dp, up from the bottom", 720 - 500.0, p.y, 8.0)
        rule.onNodeWithContentDescription("Rub out the last line").performSemanticsAction(SemanticsActions.OnClick); tick(); assertNull(pad.drawn); assertTrue(pad.strokes.isEmpty())
        ink(List(60) { Offset(340f + 180 * cos(it * 2 * PI / 59).toFloat(), 600f + 176 * sin(it * 2 * PI / 59).toFloat()) }); shoot("sketch-circle"); assertTrue("read as ${got.last()}", got.last() is Drawn.Round) }
    /** Once it is handed in: no more ink, not even from a stroke already begun, and nothing to rub out with. */
    @Test fun aDrawingRubbedOutIsHeard() { var last: Drawn? = null; var none = 0; val pad = Sketch(); put { SketchPad({ last = it }, sketch = pad, onEmpty = { last = null; none++ }) }; fun rub() { rule.onNodeWithContentDescription("Rub out the last line").performSemanticsAction(SemanticsActions.OnClick); tick() }
        ink(shaky(listOf(Offset(100f, 300f), Offset(500f, 320f)))); ink(shaky(listOf(Offset(100f, 500f), Offset(500f, 520f)))); rub(); assertEquals(0, none); assertTrue(last is Drawn.Line); rub(); assertEquals(1, none); assertNull(last) }
    @Test fun aDrawingHandedInStays() { val got = ArrayList<Drawn>(); val pad = Sketch(); var open by mutableStateOf(true); fun undo() = rule.onAllNodes(hasContentDescription("Rub out the last line")).fetchSemanticsNodes().size
        put { SketchPad({ got += it }, sketch = pad, enabled = open) }; val side = shaky(listOf(Offset(100f, 300f), Offset(500f, 320f))); ink(side); assertEquals(1, undo()); ink(shaky(listOf(Offset(100f, 500f), Offset(500f, 520f))), lift = false)
        open = false; tick(); rule.onNodeWithTag("sketch").performTouchInput { up() }; tick(); ink(side); assertEquals(0, undo()); assertEquals(1, pad.strokes.size); assertEquals(1, got.size); open = true; tick(); ink(side); assertEquals(2, pad.strokes.size) }
    @Test fun strokesAddUpAndCanStartAfresh() { val got = ArrayList<Drawn>(); put { SketchPad({ got += it }, view = Span(P(0, 0), P(10, 20))) }; ink(shaky(listOf(Offset(100f, 300f), Offset(500f, 320f)))); ink(shaky(listOf(Offset(504f, 322f), Offset(300f, 700f), Offset(104f, 304f)))); assertTrue(got[0] is Drawn.Line); assertTrue("read as ${got[1]}", got[1] is Drawn.Poly && got[1].closed); assertTrue((got[1] as Drawn.Poly).ps.all { it.x in 0.0..10.0 && it.y in 0.0..20.0 }) }

    @Test fun tiltIsReadRightly() { val g = 9.81; fun near(a: Double, b: Double?) = assertEquals(a, b!!, 0.01)
        Tilt.of(0.0, 0.0, g).let { near(0.0, it.roll); near(0.0, it.pitch); assertNull(it.turn) }; Tilt.of(0.0, g, 0.0).let { near(90.0, it.pitch); near(0.0, it.turn) }
        Tilt.of(-g * sin(PI / 6), 0.0, g * cos(PI / 6)).let { near(30.0, it.roll) } // right edge down
        Tilt.of(-g * sin(PI / 9), g * cos(PI / 9), 0.0).let { near(20.0, it.turn) } // turned clockwise, upright
        val r = Random(2); repeat(5000) { val t = Tilt.of(r.nextDouble() * 20 - 10, r.nextDouble() * 20 - 10, r.nextDouble() * 20 - 10); assertTrue(t.roll in -90.0..90.0 && t.pitch in -180.0..180.0) } }
    @Test fun aRestingPhoneSaysNothingNew() { val c = Calm(0.06); val r = Random(3); var said = 0; for (i in 0 until 500) if (c.next(r.nextDouble() * 0.02, r.nextDouble() * 0.02, 9.81, i * 20_000_000L) != null) said++; assertTrue("spoke $said times", said < 5)
        var last: Tilt? = null; for (i in 500 until 530) c.next(-9.81 * sin(0.5), 0.0, 9.81 * cos(0.5), i * 20_000_000L)?.let { last = it }; assertEquals(0.5 * 180 / PI, last!!.roll, 0.3) }
    @Test fun tiltingWakesARestingScene() { var held by mutableStateOf(Tilt(0.0, 40.0, 178.0)); val a = Awake(1f); put { CompositionLocalProvider(LocalTilt provides held) { rememberTilt(a); rememberFrames(awake = a) } }; tick(1500); assertTrue(a.asleep)
        held = Tilt(1.0, 41.0, -180.0); tick(300); assertTrue("a trembling hand is not a tilt", a.asleep); held = Tilt(1.0, 41.0, -170.0); tick(100); assertFalse(a.asleep); tick(1500); assertTrue(a.asleep) }
    @Test fun aPretendTiltIsUsed() { var t: State<Tilt?>? = null; put { CompositionLocalProvider(LocalTilt provides Tilt(12.0, 40.0)) { t = rememberTilt() } }; assertEquals(12.0, t!!.value!!.roll, 1e-9); put { t = rememberTilt() }; tick(); assertNull("no sensor on this pretend phone", t!!.value); along(P.O, P.O, 0.0) }
}
