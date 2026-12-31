package org.navgurukul.geometry.kit.geo

import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertTrue
import org.navgurukul.geometry.kit.quoted
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.MathKeys
import org.navgurukul.geometry.kit.Say
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.sans
import kotlin.random.Random

class WordsShapeTest : Pics() {
    @Test fun writing() {
        put { Column(Modifier.fillMaxSize().padding(18.dp), Arrangement.spacedBy(12.dp)) {
            Geo("∠ABC = 40°", style = display(34.sp)); Geo("△ABC ≅ △PQR"); Geo("AB ∥ CD   PQ ⟂ RS"); Geo("△ABC ~ △DEF   ∠A′ ≠ ∠B₁"); Geo("5√2 + √50 = √(a² + b²)"); Geo("9π ≈ 28.3   r₁ ≤ r₂ → θ"); Geo("${bar("AB")} = ${bar("CD")}   ⌒AB"); Geo("${bar("AB")}   ${rayBar("AB")}   ${lineBar("AB")}   8 ↔ 6"); Geo("ray ${rayBar("PQ")}, line ${lineBar("A′B′")}, A ↔ B", style = sans(20.sp))
            Geo("∠ABC = 40° △PQR ∥ ⟂ ≅ ~ √2 π θ", style = sans(20.sp)); Geo("∠ABC = 40° △PQR ∥ ⟂ ≅ ~ √2 π θ", style = sans(16.sp, Ella.muted))
            Say("∠ABC and ∠PQR are equal, because '△ABC' ≅ '△PQR'. So AB ∥ CD, and the length is '5√2' cm.") } }
        shoot("words")
    }
    @Test fun keys() { put { Column(Modifier.fillMaxSize().padding(14.dp), Arrangement.spacedBy(24.dp)) { MathKeys("", {}, keys = GEO_KEYS); MathKeys("", {}, keys = GEO_SUM_KEYS) } }; shoot("keys") }
    @Test fun saidAloud() {
        assertEquals("angle A B C = 40°", spoken("∠ABC = 40°")); assertEquals("triangle A B C is exactly the same as triangle P Q R", spoken("△ABC ≅ △PQR")); assertEquals("segment A B is parallel to segment C D", spoken("${bar("AB")} ∥ ${bar("CD")}")); assertEquals("ray A B lies on line A B.", spoken("${rayBar("AB")} lies on ${lineBar("AB")}.")); assertEquals("segment A dash B dash", spoken(bar("A′B′"))); assertEquals("Is it ray B A, or segment P1 Q?".replace("P1", "P 1"), spoken("Is it ${rayBar("BA")}, or ${bar("P1Q")}?")); assertEquals("8 goes with 6", spoken("8 ↔ 6")); assertEquals("5 root 2", spoken("5√2")); assertEquals("Plain words, no signs.", spoken("Plain words, no signs."))
    }
    /** Whatever is typed, nothing is lost and nothing breaks. */
    @Test fun anyTextCanBeWritten() { val r = Random(1); val all = "AB∠△∥√(()²³ 12.5π′₀₉~≅\u0305\u20D7\u20E1↔x+−"; fun flat(b: List<Bit>): String = b.joinToString("") { when (it) { is Bit.Text -> it.s; is Bit.Sign -> "${it.c}"; is Bit.Low -> it.s.map { c -> '₀' + (c - '0') }.joinToString(""); is Bit.Bar -> it.s; is Bit.Root -> "√" + flat(it.inside) } }
        fun bare(s: String) = s.filter { it !in "()\u0305\u20D7\u20E1" }
        repeat(20000) { val t = String(CharArray(r.nextInt(12)) { all[r.nextInt(all.length)] }); assertEquals(t, bare(t), bare(flat(bits(t, r.nextBoolean())))); spoken(t) } }
    /** "42" at the end of one line and "m" at the start of the next reads as two things. The words themselves stay as written, for tests and for a voice. */
    @Test fun aNumberKeepsItsUnit() {
        fun h(t: String) = held(AnnotatedString(t)).text.replace('\u00A0', '_')
        assertEquals("a wall 42_m long, 3_cm², 2½_km", h("a wall 42 m long, 3 cm², 2½ km")); assertEquals("5 mats, 4 more, 3 litres, 6 metres", h("5 mats, 4 more, 3 litres, 6 metres")); assertEquals("12_m.", h("12 m."))
        var lines = 0; val said = "All round it is 42 m here"
        put { Column(Modifier.fillMaxSize()) { for (w in 60..240 step 6) Geo(quoted(said, Ella.blue), Modifier.width(w.dp).testTag("w$w"), sans(20.sp)) } }
        for (w in 60..240 step 6) { val n = rule.onNodeWithTag("w$w").fetchSemanticsNode(); assertEquals(said, n.config[SemanticsProperties.Text].single().text); val out = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action!!(out)
            val l = out.single(); val t = l.layoutInput.text.text; lines = maxOf(lines, l.lineCount); if (w >= 90) assertEquals("at $w wide", l.getLineForOffset(t.indexOf("42")), l.getLineForOffset(t.indexOf("m here"))) }
        assertTrue("the words did wrap", lines > 2) }
}
