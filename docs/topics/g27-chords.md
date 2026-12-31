# g27 Mend the broken plate

"Extract": only an abstract or search extract was read. * = our estimate. 'Thread' means chord; 'gap' is how far the rim rises past a thread's middle.

## 1. What the research says

- **Centres are hard to find.** One Indian Class IX kept missing the centre by eye, and took long to think of halving a chord ([TESS-India](https://www.open.edu/openlearncreate/mod/oucontent/view.php?id=57364&section=5)). Weak: one teacher's account. *So: hand them the chord.*
- **"Halfway" gets assumed.** Pupils may think [any radius halves a chord](https://www.thenational.academy/teachers/lessons/the-perpendicular-from-the-centre-of-a-circle-to-a-chord-bisects-the-chord). South African examiners saw [wrong reasons for `AM = MB`](https://www.ecexams.co.za/2024_Assessment_Instructions/ChiefMarkersReports/Non%20Languages/Mathematics%20P2.pdf) and [halves taken for granted](https://ecexams.co.za/2025_Assessment_Instructions/ChiefMarkersReps/Maths%20Paper%202.pdf). Weak: no counts. *So: ask what each mark allows.*
- **Short arcs look too flat,** up to about 60° ([lab study](https://researchportal.plymouth.ac.uk/en/publications/imagining-circles-empirical-data-and-a-perceptual-model-for-the-a/), extract). Moderate. *So: let a small piece fool the eye.*
- **Live figures help:** strong across [107 studies](../research/pedagogy.md). For circle theorems, [one thesis](https://uwcscholar.uwc.ac.za/items/f80bf701-60a5-4b6a-9004-dfeae065ef1e) (abstract). Weak.

No trial found on chords alone. **Seed changed:** the plate is [a known class task](https://www.geogebra.org/m/thDStPSQ); ours is mended by pushing one thread.

## 2. The big idea

**The middle of every chord lies straight out, square-on, from the centre; so two chords, or three places on the rim, give back the whole circle.**

**The "oh!":** you only pushed a thread, and its middle walked straight home.

## 3. Wrong ideas

`c` chord, `d` its distance from the centre. Plate 26 cm wide.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`any-line-halves`|a line from the centre halves any chord: `c÷2`|slanted, c 16: 8 (can't tell)|Swing the line. The parts change.|
|`square-is-enough`|a square-on line from anywhere halves it|no centre marked, c 16: 8 (can't tell)|Slide the T-square along.|
|`longer-farther`|longer chord, farther out|10 and 24: 24 (12 and 5 cm out)|Push a thread outwards. It shrinks.|
|`short-looks-flat`|the shorter rim piece is from the wider plate|50° and 120° of one plate: "wider" (same)|Slide it along the big piece.|
|`chord-is-across`|width = the chord shown|c 24: 24 (26)|That ring misses the rim.|
|`whole-chord`|radius = `√(c²+d²)`|c 24, d 5: width 49 (26)|The spoke meets only *half* the thread.|
|`equal-only-parallel`|equal chords are equally far only if parallel|two of 10, 70° apart: "can't tell" (12 both)|Wheel one stiff stick round.|
|`three-always`|three places always fix one circle|in a row: one (none)|Slide a chip into line. The ring outgrows everything.|

Rows 1, 2, 4: section 1. Others: guesses.

**First questions.** "Threads of 10 and 24 cm on one plate. Which is nearer the middle?" **24**; `longer-farther` says 10. "A line from the centre crosses a 16 cm thread at a slant. Its parts?" **Can't tell**; `any-line-halves` says 8. After g22: "c 24, d 5. How wide?" **26**, not 24 or 49.

## 4. The signature interaction: Follow the knot

**Place.** A dig. One piece of old plate in dark soil.

**On screen (360dp).** Task line, 56dp. Soil, 328 × 330dp, 9dp a centimetre. The piece keeps 140° of a 26 cm rim (radius 117dp), turned by `stage.pose()`. Buttons, 48dp.

1. **Bet.** "Where was the middle of this plate?" Tap. Your flag stays.
2. **Push.** An elastic thread is clipped across the rim, 24 cm long, a knot tied at its middle. "Push it outwards. Where will the knot go?" The clips run along the rim; the thread shrinks but never turns; the knot leaves chalk. Both halves count: `12 | 12`, `9 | 9`, `4 | 4`. The chalk is straight, 76dp long. A square mark lights where it crosses. "Take the line on." Drag it through the soil.
3. **A stingy corner.** A second thread, 11 cm long, sits by a broken end. It moves only 11dp. "Which way was it going?" Swing a line about the knot, then push. Only the square-on line follows the chalk: *halfway, square-on*.
4. **Mend it.** Pin a string where the lines cross, pull it to the rim, swing. Ink runs along the rim and on through the soil, which falls away: four lost pieces lie under it. Try your flag too.
5. **Three chips.** Only three chips are left: two threads, one centre. Slide the middle one towards the line of the others. The plate swells, 26, 40, 74, 145 cm. In a row, the lines never meet: no plate.
6. **Stiff stick.** Wheel a 10 cm stick round inside the mended rim. Its middle draws a second ring, always 12 cm out. A 24 cm stick: 5.

Words last: 'chord', `OM ⟂ AB`, `AM = MB`. First visit: 1–4.

**Without dragging:** *Push*, *Pull* (1 cm), *Turn* (5°, 1°), tap to pin, *Swing*.

**Builder.** Thread ends are `circle.at(m ± w)`. The finger changes only `w`: 70° to 8°; second thread, 25° to 8°, `m` 45° round. The square mark lights within 2°; no other magnet. A pin within `slack(LENGTH)` settles on the truth. Beat 5: `width = 144÷gap + gap`.

## 5. Ways in

1. **`knot-trail`, "Follow the knot".** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–3. First meetings; `chord-is-across`. Evidence: a guess, on live figures.
2. **`flat-liar`, "Your eyes will say no".** One big rim piece (120°) and two small (50°), one from a 20 cm plate. "Which is from this plate?" Bet, then slide each along the big rim, or tap *Lay it on*. Next, pieces that can't touch: lay an 8 cm stick across each. Same plate, same gap: 6 mm. (20 cm plate: 8; 34 cm: 5.) SEE, COMPARE, PREDICT. Depth 1–2. For quick eyes, `short-looks-flat`. Evidence: the arc study.
3. **`empty-ring`, "A hole nobody drew".** Eighteen nails on a 28 cm ring (280dp). Pull a thread between two nails; it repeats from every nail, and a round hole opens. "Make it just take this lamp." Three nails on: thread 14 cm, hole radius 12.1. Six: 24.2 and 7. Or tap *One nail more*. MAKE, PLAY. Depth 1–2. For makers; `longer-farther`, `equal-only-parallel`. Evidence: a guess.
4. **`phone-in-thali`, "Your phone can find the middle".** Lay the phone in a steel thali, 18–30 cm wide, both bottom corners against the rim. Drop a grain of rice where the arrow up its middle leaves the glass. Repeat from four sides: the grains ring the centre (thali 28, phone 16 × 7.5: 2.5 cm out). "Why does the arrow always point home?" The bottom edge is a chord. No thali? Slide a drawn card in a drawn one. STORY, HANDS, EXPLAIN. Depth 1–3. For practical people. Woodworkers have [a similar tool](https://makezine.com/article/craft/tool-review-robert-larson-800-2875-center-finder); untried on thalis.
5. **`any-dots`, "One ring through them all?"** Draw a ring through one paint drop, then two (`SketchPad`), or push its centre with arrows. "Another?" No end, and their centres fall in a row. Three: hunt for a second ring. Four: move the last drop until a ring exists. MAKE, PLAY, DISCOVER. Depth 1–3. For restless hands, `three-always`. Evidence: [drawing](../research/pedagogy.md), weak.
6. **`two-spokes`, "What holds the knot there?"** Centre, thread, knot. "Add two lines that explain it," from five. Spokes to the thread's ends make g10's triangle. Tiles: `OA = OB`, `OM` shared, `AM = MB`, so the corners at M match: 90° each. Then backwards. Last: "When does *any* line from the centre halve a thread?" (When it's a diameter.) EXPLAIN, GUIDED. Depth 3–4. For people who ask why. Evidence: [after dragging, people still ask why](../research/pedagogy.md), weak. Builder: drop `CHORD`, `CHORD_BACK` from the `Reasoner`'s rules.

## 6. The game: The Fire in the Middle

**Goal.** A round house stood here, its fire exactly in the middle. Find it with a few metres of trench and one pit. ([Real ones](https://swheritage.org.uk/avalon-archaeology/?p=487), with central hearths, were 5–8 m wide; ours are 8–13.)

**Rules.** The field is 20 × 20 m, 14dp a metre. One wall stone shows, and a smudge of dark soil whose middle is 1–2 m wrong.

- **Trench.** Draw a line from any stone or trench; see its cost; *Dig*. It stops at the wall: a new stone.
- **Thread.** Tap two stones.
- **T-square.** Slide it along a thread; it reads both parts. Its line is a *beam*: stones may have slipped 15 cm. Half-width anywhere: `15 cm × distance to a stone ÷ half the thread`.
- **Pit.** One, 1 m wide. It is dug only if it covers the whole patch where two beams cross.

**Checked field**, 20 m of trench. Stone A (4, 11.5).

- Trench to B (16, 11.5), 12 m. From its middle, up to C (10, 15.5), 4 m. Total 16.
- Threads AC and BC, 7.2 m each; T-squares at 3.6 | 3.6. They cross at **(10, 9)**, 6.5 m from every stone. The patch reaches 0.49 m: covered. Fire.
- AB with AC crosses there too, but flatly: 0.75 m, too wide.
- A second trench right across makes 25 m. A cheap plan, 8.4 then 1.5 m, leaves 1.3 m.

**Making fields.** Radius 4–6.5 m, a metre inside the edge. Budget: `2.8 × radius`, plus 1–2 m. Keep a field if two trenches from A can do it. Slowest of 450: 4 tries; after 50, use the one above.

**Growth.** (1) Trenches dug: set the T-squares. (2) Dig, `4.2 × radius`. (3) As above. (4) Trees: stay 1 m away. (5) Two houses overlap: a fourth stone tests the ring of three. (6) Bury a house for Ella. (5–6 untested.)

**After a wrong pit:** earth. Its ring misses a stone. Change anything; dig again. Only the first pit is evidence.

**Why guessing fails.** Simulated round 3: random trenches win 4.5% *even with perfect lines*; one long, then out from its middle, 94%. A quick search found no such game.

## 7. Problem families

A bracket is 1 if true; `tilt` is 0 to 1.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`halves` (1–2)|c even, 6–24; crossing line marked from the centre, square-on or both; or a chord through the centre|`.10+.20(one mark)+.10(through centre)+.10tilt`|both marks, or crossing at the centre: `c÷2`; else can't tell|rows 1, 2|
|`nearer` (1–2)|2–4 chords, 4 to `2r−1`, r 8–20|`.10+.10(n−2)+.15(numbers only)+.10tilt`|longest is nearest|`longer-farther`|
|`same-thread` (2)|equal chords 20–160° apart, d 2–12; one plate, or a wider second|`.20+.15(ask length)+.20(two plates)`|one plate: same d; wider: farther|`equal-only-parallel`|
|`same-plate` (1–2)|pieces of 50–58° and 90–160°; plates 20–34 cm, equal or 1.3 times apart; 8 cm stick|`.20+.15(no stick)+.10tilt`|compare radii; gap `r−√(r²−(c÷2)²)`|`short-looks-flat`|
|`pin-it` (2)|rim piece 100–180°, or three dots 56dp+ apart; r 80–125dp|`.30+.15(dots)+.10(short piece)+.10tilt`|`around(A,B,C).c`, within `slack(LENGTH)`|`chord-is-across`: middle of the longest thread|
|`how-many` (2–3)|1–4 dots: in a row, on one ring, or off by `gap`|`.20+.15(in a row)+.20(four)+.10(words)`|1–2: endless; 3: one, none in a row; 4: one or none|`three-always`|
|`full-size` (3)|`c÷2`, d, r whole: 16 sets, r 5–26|`.50+.15(ask c or d)+.10(r>15)+.10(no drawing)`|`r² = d² + (c÷2)²`|rows 5, 6|
|`from-gap` (3)|half-chord a, gap h < a, `a²÷h` whole, width 10–70: 43 pairs|`.60+.15(ask h)+.10(no drawing)`|width `a²÷h + h`|`chord-is-across`|

The last two need g22, so start at .50. The game reports `pin-it`. Accept 1.5% or half a unit: by script, no wrong width comes that near. In `pin-it` keep the centre 36dp, or `gap(LENGTH)`, from the longest thread's middle. Difficulties are guesses.

**Fair poses.** Chords on every side, at every slant. Often hide the centre. Slanted crossings are truly off-middle.

## 8. Parts of life

- **COOKING:** a thali, 26–33 cm.*
- **BUILD:** a door arch 120 cm wide rising 40: a ring 130 cm wide, centred 25 cm *below* its feet.
- **SCIENCE:** pots are measured with [a chart of curves](https://thesga.org/archive/2010/12/interpreting-broken-pottery-exploring-rim-diameters/).
- **ART:** thread pictures, 18–36 nails.*

**Misleading.** Hanging chains, egg-shaped dishes and a crescent moon's *inner* edge are not parts of circles.

## 9. Hints

- **Depth 1.** "Find the middle of the thread." → "Push it in your mind. Which way does the knot go?" → "Now from another side."
- **Depth 2.** "What do the marks promise?" → "Which places are equally far from both ends?" → "One line isn't enough. Where could another start?"
- **Depth 3–4.** "Draw a spoke to the thread's end." → "Which side of that triangle is only *half* of something?" → "Which side faces the square corner?"

## 10. Proof of learning

1. **The pond path (depth 2).** "A round pond has a path round it, equally wide all the way. A dog runs straight across: onto the path at P, into water at Q, out at R, off at S. PQ is 3 m, QR 10. How long is RS? Nearer the middle, does RS still match PQ?" **3 m; yes:** one square-on line halves PS and QR. Report `halves`.
2. **Two ripples (depth 3).** "Two rings on water cross at P and Q, 24 cm apart. Their centres, on opposite sides of PQ, are 13 and 15 cm from P. How does the line joining them cut PQ? How long is it?" **In half, square-on; 14 cm** (5 + 9). Report `full-size`. Without g22, ask only the first part; report `halves`.

**A week later, words only.** "A 24 cm stick spans a piece of plate rim, which rises 8 cm past its middle. Will the whole plate lie flat in a box 25 cm wide?" **No: 144 ÷ 8 + 8 = 26.** Without g22: "Three lamps stand in a straight row. Can one ring pass through all three?" **No.**

## 11. For the app

- **Rule Book: "Halfway and square-on points home".** "The square-on line from a chord's middle runs through the centre. Two such lines find it, so three places not in a row fix one circle. Equal chords are equally far from the centre; longer ones are nearer." `OM ⟂ AB`, so `AM = MB`, and back (unless AB runs through O). `r² = d² + (c÷2)²`. Example: their own plate.
- **Opening question:** "You dig up a piece of an old plate, no bigger than your hand. How wide was the whole plate?"
- **Words people type:** chord, circle theorems, find centre of circle, perpendicular bisector, circumcentre, three points, equal chords, jiva, vritt, kendra.
- **You can** find the centre and full size of a circle from a small piece of its edge.
