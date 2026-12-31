package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Blade
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.Solid
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.core.geo.fold
import org.navgurukul.geometry.kit.Ella
import kotlin.random.Random

class Solid3Test : Pics() {
    private fun sheet(name: String, high: Int = 168, wide: Int = 2, drawings: List<DrawScope.(Names) -> Unit>) { put { Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(8.dp)) { drawings.chunked(wide).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { r.forEach { d ->
        val n = rememberNames(); Canvas(Modifier.weight(1f).height(high.dp).clip(RoundedCornerShape(18.dp)).background(Ella.white)) { d(n) } } } } } }; shoot(name) }
    private fun DrawScope.view(s: Solid, turn: Double = 28.0, lift: Double = 24.0) = Scene3.fit(s, Eye(turn, lift), size, 16.dp.toPx())

    @Test fun solids() { val vase = Solid.spun(listOf(P(0, 0), P(2, 0), P(2.6, 1.5), P(1.2, 3.5), P(1.8, 5), P(0, 5))); val ell = Solid.prism(listOf(P(0, 0), P(4, 0), P(4, 1.5), P(1.5, 1.5), P(1.5, 4), P(0, 4)), 2)
        sheet("solids", 112, 3, listOf(Solid.cube(3), Solid.box(5, 2, 3), Solid.prism(3, 3, 5), Solid.prism(6, 2, 3), Solid.pyramid(4, 4, 4), Solid.pyramid(3, 4, 4), Solid.cylinder(2, 4), Solid.cone(2, 4), Solid.sphere(2), vase, ell, Solid.pyramid(5, 3, 4)).mapIndexed<Solid, DrawScope.(Names) -> Unit> { i, s -> { _ -> val v = view(s); shadow(v, s); solid(v, s, listOf(Ella.purple, Ella.blue, Ella.orange, Ella.green)[i % 4]) } } + listOf(
            { _ -> val s = Solid.cylinder(2, 4); val v = view(s, lift = -20.0); solid(v, s) }, { _ -> val s = Solid.cone(2, 4); val v = view(s, lift = 75.0); solid(v, s, Ella.blue) }, { _ -> val s = Solid.cube(3); val v = view(s, 0.0, 0.0); solid(v, s, Ella.orange) },
            { _ -> val s = Solid.box(3, 3, 5); val v = view(s, 200.0, -30.0); solid(v, s) }, { _ -> val s = Solid.pyramid(4, 4, 4); val v = view(s, 60.0, 60.0); solid(v, s, Ella.blue) }, { _ -> val s = Solid.sphere(2); val v = view(s, lift = 70.0); solid(v, s, Ella.orange) })) }
    @Test fun workings() = sheet("solid-workings", 230, 2, listOf(
        { n -> val s = Solid.cylinder(2, 4); val v = view(s); shadow(v, s); val (top, low) = s.split(Blade.level(2.2)); solid(v, low!!, Ella.blue, edges = false); solid(v, s, Ella.purple, glass = true); val a = V3(0, 0, 4); val b = V3(2, 0, 4); path3(v, listOf(a, b), Ella.pink); names(v.plot, n, onSide("r", v.flat(a), v.flat(b)), onSide("h", v.flat(V3(-1.9, -0.9, 0)), v.flat(V3(-1.9, -0.9, 4)))); check(top != null) },
        { n -> val s = Solid.box(5, 3, 3); val v = view(s); shadow(v, s); solid(v, s, chosen = listOf(Pick.Face(3), Pick.Edge(4), Pick.Corner(4))); names(v.plot, n, s.corners.mapIndexed { i, c -> name("ABCDEFGH"[i].toString(), v.flat(c)) }) },
        { _ -> val s = Solid.cube(3); val b = Blade(V3(0.0, 0.0, 1.5), V3(1, -1, 1)); val v = view(s, 20.0, 20.0); val (up, low) = s.split(b); shadow(v, s); solid(v, low!!); sheets(v, listOf(s.slice(b).ps.map { b.lift(it) }), Ella.sun); val far = Scene3(v.plot, 20.0, 20.0, s.middle - V3(0.6, -0.6, 0.9)); solid(far, up!!, hidden = false) },
        { _ -> val s = Solid.cube(2); val net = s.nets()[3]; val faces = fold(net, 0.35); val v = Scene3(Plot.fit(Span(P(-5, -5), P(5, 5)), size, 6.dp.toPx()), 24.0, 40.0, V3(1, 1, 1)); sheets(v, faces, Ella.blue) { if (it == 0) Ella.sun else null } },
        { _ -> val s = Solid.pyramid(4, 3, 3); val net = s.nets()[0]; val v = Scene3(Plot.fit(Span(P(-5, -5), P(5, 5)), size, 6.dp.toPx()), 24.0, 35.0, V3(0, 0, 1)); sheets(v, fold(net, 0.7), Ella.green) },
        { _ -> val s = Solid.box(4, 3, 2); val v = view(s, 35.0, 30.0); shadow(v, s); solid(v, s); val w = s.shortestWalk(V3(2.0, -1.5, 0.0), V3(-2.0, 1.5, 2.0)); path3(v, w.path, Ella.pink, 4.dp); for (q in listOf(w.path.first(), w.path.last())) dot(v.plot, v.flat(q), Ella.pink) }))

    @Test fun turnsAndTellsWhatWasTouched() { val s = Solid.box(5, 3, 3); val eye = Eye(); val got = ArrayList<Pick?>(); put { Solid3(s, eye = eye, kinds = Pick.ALL, onPick = { got += it }, chosen = listOfNotNull(got.lastOrNull())) }; shoot("solid-turntable")
        val t = eye.turn; val l = eye.lift; val n = rule.onNodeWithTag("solid"); n.performTouchInput { down(Offset(300f, 700f)) }; for (i in 1..10) { n.performTouchInput { moveTo(Offset(300f + 10 * i, 700f + 6 * i)) }; tick(16) }; assertTrue(eye.turn < t - 20); assertTrue(eye.lift > l + 8); assertTrue(got.isEmpty()); n.performTouchInput { up() }; tick(100); tick(3000); val rest = eye.turn; tick(600); assertEquals("it comes to rest", rest, eye.turn, 1e-9)
        rule.onNodeWithTag("face 1").performSemanticsAction(SemanticsActions.OnClick); assertEquals(Pick.Face(1), got.last()); rule.onNodeWithTag("corner 2").performSemanticsAction(SemanticsActions.OnClick); assertEquals(Pick.Corner(2), got.last())
        n.performTouchInput { down(Offset(6f, 6f)); up() }; tick(); assertNull(got.last()); shoot("solid-arrows") }

    /** Whatever the solid and wherever we stand, a touch on the middle of a face we can see finds that face, and a touch on a corner in front finds the corner. */
    @Test fun aTouchFindsWhatIsSeen() { val r = Random(8); val all = listOf(Solid.cube(3), Solid.box(5, 2, 3), Solid.prism(3, 3, 5), Solid.prism(6, 2, 3), Solid.pyramid(4, 4, 4), Solid.cylinder(2, 4), Solid.cone(2, 4), Solid.sphere(2)); var faces = 0
        repeat(4000) { val s = all.random(r); val v = Scene3.fit(s, Eye(r.nextDouble() * 360, r.nextDouble() * 176 - 88), Size(700f, 700f), 40f); val f = s.faces.indices.random(r)
            assertEquals(v.near(s.middle) + 0.0, 0.0, 1e-9); assertEquals(1.0, v.up.len, 1e-9); assertEquals(0.0, v.up dot v.right, 1e-9)
            if ((s.normal(f) dot v.toward) > 0.12) { faces++; assertEquals(Pick.Face(s.skins[f]), pick(v, s, v.at(s.middle(f)), setOf(Pick.Kind.FACE), 2f)) }
            if (!s.round) { val c = s.corners.indices.maxBy { v.near(s.corners[it]) }; assertEquals(Pick.Corner(c), pick(v, s, v.at(s.corners[c]), Pick.ALL, 2f)) }
            assertNull(pick(v, s, Offset(-300f, -300f), Pick.ALL, 2f)) }
        assertTrue(faces > 1000) }
    @Test fun rimsAreTouchedWhole() { val s = Solid.cylinder(2, 4); val v = Scene3.fit(s, Eye(0.0, 30.0), Size(600f, 600f), 40f); val top = pick(v, s, v.at(V3(0.0, -2.0, 4.0)), setOf(Pick.Kind.EDGE), 2f); val back = pick(v, s, v.at(V3(0.0, 2.0, 4.0)), setOf(Pick.Kind.EDGE), 2f); assertEquals(top, back); assertTrue(top != null && top != pick(v, s, v.at(V3(0.0, -2.0, 0.0)), setOf(Pick.Kind.EDGE), 2f))
        assertEquals(Pick.Corner(Solid.cone(2, 4).corners.indexOfFirst { it.z == 4.0 }), pick(Scene3.fit(Solid.cone(2, 4), Eye(), Size(600f, 600f), 40f).let { it }, Solid.cone(2, 4), Scene3.fit(Solid.cone(2, 4), Eye(), Size(600f, 600f), 40f).at(V3(0, 0, 4)), setOf(Pick.Kind.CORNER), 2f)) }
}
