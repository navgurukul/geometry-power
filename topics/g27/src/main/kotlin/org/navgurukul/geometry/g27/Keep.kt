package org.navgurukul.geometry.g27

import org.navgurukul.geometry.kit.Keepsake

/** What goes into the Rule Book. The example is always something that was just on the screen. */
internal object Keep {
    fun ask(q: Q): Keepsake = when (val t = q.task) {
        is Task.Halves -> if (t.through) Keepsake("A chord through the centre is cut in half there: both parts are spokes.", "AO = OB", "A ${t.c} cm chord: ${q.answer} and ${q.answer}.") else Keepsake("Halfway and square-on points home: from the centre, square-on, cuts a chord in half. One of the two alone promises nothing.", if (q.answer == Make.OPEN) "" else "OP ⟂ AB, so AP = PB", if (q.answer == Make.OPEN) "A ${t.c} cm chord with only one mark: its parts can't be told." else "A ${t.c} cm chord: ${q.answer} and ${q.answer}.")
        is Task.Nearer -> Keepsake("The longer the chord, the nearer it runs to the centre.", "", "Of ${Make.listed(t.cs.sorted().map { "$it" })} cm, the ${q.answer} cm chord ran nearest.")
        is Task.Same -> if (t.wide != null) Keepsake("On a wider circle the same chord lies farther from the centre.", "", "${t.c} cm: ${t.d} cm out on the small plate, ${nice(Rim.out(t.r * t.wide, t.c.toDouble()))} on the wide one.") else Keepsake("Equal chords of one circle are equally far from its centre, whichever way they point.", "", "Two chords of ${t.c} cm, both ${t.d} cm out.")
        is Task.Pieces -> Keepsake("A short piece of rim looks flatter than it is. The same stick with the same gap means the same circle.", "", "An 8 cm stick: ${Make.rise(t.ra)} mm on A, ${Make.rise(t.rb)} mm on B.")
        is Task.Pin -> Keepsake("The square-on line from a chord's middle runs through the centre. Two such lines find it.", "", if (t.dots == null) "Two chords on one broken piece gave back its centre." else "Three dots gave back their circle's centre.")
        is Task.Many -> Keepsake(if (t.dots.size < 3) "One circle needs three places. Through one or two there is no end of circles." else if (t.dots.size == 3) "Three places fix one circle, unless they are in a row." else "Three places fix the circle. A fourth must lie on it.", "", "${listOf("One dot", "Two dots", "Three dots", "Four dots")[t.dots.size - 1]}: ${if (q.answer == Make.ENDLESS) "no end of circles" else if (q.answer == Make.NONE) "no circle" else "one circle"}.")
        is Task.Full -> Keepsake("Half the chord, its distance from the centre and a spoke make a triangle with a square corner.", "r² = d² + (c ÷ 2)²", "${2 * t.a} cm long and ${t.d} cm out: ${2 * t.r} cm wide.")
        is Task.Gap -> Keepsake("A stick across a piece of rim, and the gap over its middle, give back the whole width.", "width = (c ÷ 2)² ÷ gap + gap", "${2 * t.a} cm and a gap of ${t.h} cm: ${t.w} cm wide.")
        Task.Scene -> Keepsake("Halfway and square-on points home.") }
    fun mended(bug: String): Keepsake = when (bug) {
        Bug.ANY -> Keepsake("A line from the centre cuts a chord in half only when it is square-on to it.", "OM ⟂ AB, so AM = MB", "The rod swung: a 16 cm chord was cut 8 and 8 in one place only.")
        Bug.SQUARE -> Keepsake("A square-on line cuts a chord in half only when it runs through the centre.", "", "The set square slid along 16 cm: 8 and 8 in one place only.")
        Bug.FAR -> Keepsake("The longer the chord, the nearer it runs to the centre.", "", "On a 26 cm plate: 24 cm long, 5 out. 10 cm long, 12 out.")
        Bug.FLAT -> Keepsake("A short piece of rim looks flatter than it is. It bends as much as the whole.", "", "One rim, seen a little at a time.")
        Bug.ACROSS -> Keepsake("A chord is as long as the circle is wide only when it runs through the centre.", "", "A 24 cm chord on a plate 26 cm wide.")
        Bug.WHOLE -> Keepsake("From a chord's middle to the rim is only half the chord.", "r² = d² + (c ÷ 2)²", "24 cm long, 5 cm out: 5² + 12² = 13².")
        Bug.PARALLEL -> Keepsake("Equal chords are equally far from the centre, whichever way they point.", "", "A 10 cm stick wheeled round a 26 cm plate: always 12 cm out.")
        else -> Keepsake("Three places fix one circle only when they are not in a row.", "", "Three chips in a row: the ring grew past every size, and was gone.") }
}
