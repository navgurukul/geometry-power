package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.*
import org.navgurukul.geometry.core.learn.Evidence
import org.navgurukul.geometry.core.learn.Look
import org.navgurukul.geometry.core.learn.Sense
import org.navgurukul.geometry.core.learn.World
import org.navgurukul.geometry.kit.Mode
import org.navgurukul.geometry.kit.Problem
import org.navgurukul.geometry.kit.Stage
import java.io.File
import kotlin.random.Random

/** The examples of docs/USING.md, line for line, so that the page cannot go out of date. */
class UsingTest : Pics() {
    private val heard = ArrayList<Evidence>(); private val stage = Stage(Mode.TEACH, World(), Random(4), report = { heard += it })
    private val problem = object : Problem { override val family = "f"; override val difficulty = 0.4; override val answer = "50"; override val bugAnswers = emptyMap<String, String>() }
    private val tri = Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC").mid("M", "AB").mid("N", "AC").join("MN")
    private val fact = Fact.read("MN ∥ BC")!!
    private val ps = make(Kind.KITE, Random(2))

    @Test fun thePageSaysWhatIsHere() { val mine = File("src/test/kotlin/org/navgurukul/geometry/kit/geo/UsingTest.kt").readLines().map { it.trim() }.toSet(); val page = File("../docs/USING.md").readText()
        val code = Regex("```kotlin\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(page).flatMap { it.groupValues[1].lines() }.map { it.trim() }.filter { it.isNotEmpty() }.toList(); assertTrue(code.size > 30)
        assertEquals(emptyList<String>(), code.filter { it !in mine && "private $it" !in mine }); assertTrue(page.split(Regex("\\s+")).size < 1080) }

    @Test fun shapesAndAnswers() {
        val ps = stage.pose().pose(make(Kind.KITE, stage.rng), stage.rng)
        val names = kinds(ps)
        val short = nearly(Kind.SQUARE, stage.rng)
        val why = lacks(Kind.SQUARE, short)
        val move = carry(ps, ps.map { spin(it, P.O, 90.0) }, anyOrder = true)?.name()
        assertTrue(Kind.KITE in names); assertTrue(Kind.RHOMBUS in kinds(regular(4))); assertTrue(why.isNotEmpty()); assertNotNull(move)
        val truth = Exact.root(50)
        val typed = truth.judge("7.07")
        val unit = Exact.unit("7.07 sq cm")
        assertEquals(Exact.Typed.ROUNDED, typed); assertEquals("cm²", unit); assertEquals(Exact.Typed.SAME, truth.judge("5√2")); assertEquals(Exact.Typed.UNREAD, truth.judge("about 7 or so"))
        val close = stage.estimated(Sense.ANGLE, said = 47.0, truth = 50.0)
        stage.answered(problem, "50", correct = close, look = Look.of(ps), stage = 2, turned = 0.0)
        assertEquals(1, heard.size)
    }
    @Test fun figuresAndReasons() {
        val pulled = tri.drag("C", P(5, 7))
        val fresh = tri.shake(stage.rng)
        val verdict = tri.verdict(fact, stage.rng)
        assertTrue(fact.holds(pulled)); assertTrue(fact.holds(fresh)); assertEquals(Verdict.Always, verdict)
        for (t in listOf("AB = CD", "∠ABC = 40", "AB ⟂ CD", "M mid AB", "ABC ≅ DEF", "∠ABC + ∠CBD = 180", "AB = 2CD")) assertNotNull(t, Fact.read(t))
        val r = Reasoner(tri.facts(), tri)
        val hint = r.next(fact)
        val said = when (val j = r.check(fact, Reason.MIDLINE, from = emptyList())) {
            is Judged.Right -> "yes"
            is Judged.TrueNotYet -> "first show ${j.missing.first().say()}"
            is Judged.WrongReason -> "true, because ${j.right.first().plain}"
            is Judged.False -> "look at this picture"
            is Judged.Unknown -> "not sure"
        }
        assertNotNull(hint); assertEquals("yes", said)
        val riddle = Riddles.make(stage.rng, steps = 3)
        assertTrue(riddle == null || riddle.steps == 3)
    }
    @Composable private fun ByHand() {
        val names = rememberNames()
        Canvas(Modifier.fillMaxSize()) {
            val plot = Plot.fit(ps, size, 40.dp.toPx())
            area(plot, ps)
            corner(plot, ps[1], ps[0], ps[3])
            shape(plot, ps, fill = null)
            names(plot, names, name("A", ps[0]), onSide("5√2", ps[0], ps[1], away = ps[2]))
        }
    }
    @Composable private fun Tilting() {
        val tilt = rememberTilt()
        Canvas(Modifier.fillMaxSize()) { val roll = tilt.value?.roll ?: 0.0; side(Plot.fit(ps, size, 40f), P.O, P.polar(3.0, -roll)) }
    }
    private var film by mutableStateOf(Move.STAY); private var was by mutableStateOf(Move.STAY)
    @Test fun twoFingers() { put {
        val plot = remember { Plot(Rect(0f, 0f, 700f, 700f), Span(P(-7, -7), P(7, 7))) }
        Box(Modifier.fillMaxSize().grip({ plot }, onEnd = { was = film }) { film = was then it.move }) {
            GripHandle(plot, P.O, film.apply(P(3, 0)), "the sheet", onEnd = { was = film }) { film = was then it.move }
        } }
        rule.onRoot().performTouchInput { down(0, Offset(250f, 350f)); down(1, Offset(450f, 350f)); for (i in 1..10) { updatePointerTo(0, Offset(250f, 350f + 10 * i)); updatePointerTo(1, Offset(450f, 350f - 10 * i)); move() }; up(1); up(0) }; tick()
        assertEquals(45.0, film.apply(P(1, 0)).dir, 1.0) }
    private var found = ""; private var picked by mutableStateOf<Pick?>(null)
    @Test fun drawings() { put { Column { val part = Modifier.weight(1f).fillMaxWidth()
        Box(part) {
            var fig by remember { mutableStateOf(tri) }
            Board(fig, { fig = it }, free = setOf("C"), given = listOf(fact), tags = listOf(onSide("8 cm", fig["A"], fig["B"], away = fig["C"]))) { plot -> side(plot, fig["C"], fig["M"], dash = true) }
        }
        Box(part) { ByHand() }; Box(part) { Tilting() } } }; shoot("using-1"); tick(300); shoot("using-1")
        put { Column { val part = Modifier.weight(1f).fillMaxWidth()
            Box(part) {
                SketchPad({ d -> if (d is Drawn.Poly && d.closed) found = called(d.ps, slack = 0.1) })
            }
            Box(part) {
                val box = Solid.box(2, 3, 4)
                val eye = rememberEye()
                Solid3(box, eye = eye, kinds = setOf(Pick.Kind.FACE), onPick = { picked = it }, chosen = listOfNotNull(picked))
                val volume = box.volume.show()
                val cut = box.slice(Blade.level(2.0)).name
                val folds = box.edges.filter { it.left == 0 || it.right == 0 } + box.edges.first { it.left == 1 || it.right == 1 }
                val flat = box.opened(folds)?.let { fold(it, 0.5) }
                val giant = box.stretched(2, 1, 3)
                assertEquals("24", volume); assertEquals("rectangle", cut); assertEquals(6, flat!!.size); assertEquals("144", giant.volume.show())
            } } }
        rule.onNodeWithTag("sketch").performTouchInput { val q = listOf(Offset(200f, 150f), Offset(500f, 150f), Offset(500f, 450f), Offset(200f, 450f), Offset(200f, 150f)); down(q[0]); for (i in 1..4) for (k in 1..12) moveTo(q[i - 1] + (q[i] - q[i - 1]) * (k / 12f)); up() }; tick(300)
        rule.onNodeWithTag("solid").performTouchInput { down(center); up() }; tick(300); shoot("using-2"); assertEquals("square", found); assertTrue(picked is Pick.Face) }
}
