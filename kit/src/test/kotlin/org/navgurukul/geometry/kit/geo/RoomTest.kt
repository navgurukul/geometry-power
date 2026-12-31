package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.navgurukul.geometry.core.geo.Figure
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.kit.MainButton
import org.navgurukul.geometry.kit.Room
import org.navgurukul.geometry.kit.square
import org.navgurukul.geometry.kit.tall
import org.robolectric.annotation.Config

/** No big empty band on a tall phone, nothing cut off on a short one. */
class RoomTest : Pics() {
    private fun box(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().let { val d = view.resources.displayMetrics.density; val b = it.boundsInRoot; Rect(b.left / d, b.top / d, b.right / d, b.bottom / d) }
    private fun lay(letters: Float = 1f, square: Boolean = true) = put(letters = letters) { Room("Pull the corner. What 'stays'?", pad = { Box(Modifier.testTag("pad")) { MainButton("Next", {}) } }) {
        Box((if (square) Modifier.square() else Modifier.tall(300)).testTag("scene")) { Board(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC"), {}) } } }

    @Test fun aSquareSceneFillsAnOrdinaryPhone() { lay(); shoot("room"); val s = box("scene"); assertEquals(324f, s.width, 1f); assertTrue("$s", s.height in 324f..406f); assertTrue("empty below: ${box("pad").top - s.bottom}", box("pad").top - s.bottom < 190) }
    @Config(qualifiers = "w411dp-h914dp-xhdpi") @Test fun aTallPhoneGrowsTheScene() { lay(square = false); shoot("room-tall"); val s = box("scene"); assertEquals("grown as far as it may", 420f, s.height, 2f)
        val above = s.top - 80; val below = box("pad").top - s.bottom; assertTrue("above $above, below $below", below < 260 && above > 40) }
    @Config(qualifiers = "w360dp-h600dp-xhdpi") @Test fun aShortPhoneShowsItAll() { for (l in listOf(1f, 1.3f)) { lay(l); shoot("room-short-$l"); val s = box("scene"); val pad = box("pad"); assertTrue("letters $l: $s over $pad", s.bottom <= pad.top + 1 && pad.bottom <= 600) } }

    /** The arrows for people who tap may not lie on a corner of the figure when there is a clear place for them. */
    @Test fun arrowsLeaveTheFigureClear() { var fig by mutableStateOf(Figure().free("A", 0, 0).free("B", 8, 0).free("C", 1, 6).face("ABC"))
        for (f in listOf("A", "B", "C")) { put { Box(Modifier.fillMaxSize()) { Board(fig, { fig = it }) } }; rule.onNodeWithTag("point $f").performSemanticsAction(SemanticsActions.OnClick); tick(); shoot("room-arrows-$f"); val d = view.resources.displayMetrics.density
            val ways = listOf("up", "down", "left", "right").map { rule.onNodeWithContentDescription("$f $it").fetchSemanticsNode().boundsInRoot }
            for (g in listOf("A", "B", "C")) { val at = rule.onNodeWithTag("point $g").fetchSemanticsNode().boundsInRoot.center; assertTrue("arrows for $f lie on $g", ways.none { it.inflate(4 * d).contains(at) }) } } }
}
