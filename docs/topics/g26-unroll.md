# g26 Unroll a circle

* = our estimate. 'Rim' is the distance round, 'cover' the area, 'reach' the radius.

## 1. What the research says

- **People own the rule, not the reason.** Asked before lessons why `πr²` works, 19 of 69 US trainee teachers gave nothing, 18 took `r²` for the diameter, 7 cut the circle up ([Cox and Lo](https://files.eric.ed.gov/fulltext/ED606937.pdf)). Moderate.
- **Straightened rings can give the reason.** Four eighth graders could use the rule, not explain it. After a film of rings opening into a triangle, all rebuilt it, with help. Two would not call the straight base 'circumference': it was no longer round. Advice: make your own rule *first* ([O'Dell](https://files.eric.ed.gov/fulltext/ED583700.pdf)). Weak: tiny, guided.
- **Slices hide the half.** Of 32 Indonesian pupils, some could not see that the re-stacked slices' long side is half the rim ([Rejeki and Putri](https://iopscience.iop.org/article/10.1088/1742-6596/948/1/012058/pdf)). Weak.
- **Arc and slice rules get swapped,** say examiners in [Wales](https://www.wjec.co.uk/media/rzuhtddx/wjec-gcse-maths-numeracy-final-report-s24-e.pdf) and [England](https://qualifications.pearson.com/content/dam/pdf/International%20GCSE/Further%20Pure%20Mathematics/2009/Exam%20materials/Examiner-report-Paper-2-June-2014.pdf). Weak: no counts.
- **"Double" spreads both ways.** Of 145 Belgians aged 15–16, 85% were right about an enlarged edge, 23% about its inside ([study](https://files.eric.ed.gov/fulltext/ED500944.pdf)). Strong for the error, though not circles. Ten lessons lifted 18 pupils from 29% to 61%, but right answers on *true* doubling fell from 83% to 58% ([follow-up](https://files.eric.ed.gov/fulltext/ED501140.pdf)). Weak: one small class.

We found no trial of rings against slices. **So:** rings first; the rim stays red when straight; the learner's rule comes before `πr²`; true doubling sits beside false. The seed's triangle needs "÷ 2" and a very wide screen; *half*-rings make a box.

## 2. The big idea

**Straighten a round thing and it fills a box, half its rim long and one radius wide; every slice and ring is part of that box.**

**The "oh!":** the longest rope and the shortest fill one lane exactly. So does every other pair.

## 3. Wrong ideas

`r` radius, `d` width, `a` degrees; ring from `c` out to `b`.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`rim-for-inside`|cover `2πr`|r 5: 10π (25π)|The red thread edges the box. It fills nothing.|
|`width-as-radius`|cover `πd²`|10 wide: 100π (25π)|Count radius squares: 3 and a bit.|
|`double-double`|cover grows like the reach: `×k`; ring `πb(b−c)`|r 4 to 8: ×2 (×4)|Outer two ropes, or inner three?|
|`always-square`|turn or rim grows `×k²`|slice 30° to 60°: ×4 (×2)|Turn twice as far. Watch the paint.|
|`width-squared`|ring `π(b−c)²`|5 and 2: 9π (21π)|Its ropes overfill a disc reaching 3.|
|`arc-for-slice`|cover `a/360 × 2πr`, or arc `a/360 × πr²`|r 6, 60°: 2π (6π)|Two counters, edge and paint.|
|`other-slice`|uses `360 − a`|same slice: 30π (6π)|Colour it, then cut.|
|`arc-only`|whole edge = arc|same: 2π (2π + 12)|Walk all the way round.|

Row 1: [area and edge swapped](../research/mistakes.md). Row 2: [a lesson's warning](https://im.kendallhunt.com/MS/teachers/2/3/8/index.html). Rows 3, 4, 6: section 1. The rest: guesses.

**First question.** "A round lawn is 10 m across. A round pond in its middle is 4 m across. How much is grass?" Truth 66 m². Rows 1, 2, 3, 5 say 19, 264, 47, 28. Then row 6's slice: "Its cover? Its whole edge?"

## 4. The signature interaction: Lay the mat straight

**Place.** A rope maker's yard. A round mat of separate rope rings.

**On screen (360dp).** Task line, 56dp. Scene, 328 × 330dp, 2dp a centimetre. Left: the mat, 200dp; five ropes, 10 cm (20dp) thick, light and dark in turn; red thread round the rim. Right: a bench **exactly as wide as the mat's reach**, 100dp, ruled into squares, running off the bottom. Symbols and buttons: 48dp.

1. **Bet.** "How many squares of bench will this mat fill?" Slider, 1 to 6, in halves (`estimated(AREA)`).
2. **Cut.** One stroke through the middle, any slant (12dp magnet).
3. **Straighten.** Pull the end of the longest half-ring to the bench. It unbends under the finger, same length, same thickness, into a lane. Four more follow, each 31 cm shorter: an even stair.
4. **Fill the gaps.** Carry the longest of the other five. In four lanes it sticks out, by 31, 63, 94 or 126 cm. With the *shortest* it ends level. So do all: `45π+5π`, `35π+15π`, `25π+25π`, always `50π`, 157 cm. A straight box.
5. **Read it.** The red thread peels off and lies along both long sides, half on each. The short side is one radius. `half the rim × radius` becomes `πr × r`, then `πr²`: `50π × 50 = 2,500π`, about 7,854 cm². The bench shows **3 squares and a bit**: that is what π counts.
6. **Thinner rope.** Ten ropes, then twenty. The same box, exactly.
7. **Take some out.** "Which is more rope: the outer two rings, or the inner three?" The outer two: `1,600π` against `900π`. The three make a small box of their own: `π50² − π30²`. Then swing a slice open to 90°: a quarter of every rope, so a quarter of the rim ('arc') and of the cover ('sector').

First visit: 1–5.

**Without dragging:** − and +; *Cut*; tap a rope, then a lane; *Thinner*; ±15°.

**Builder.** The middle line of half-ring `k` is `π(k−½)w`; times thickness `w`, that is its *exact* cover: nothing here is "nearly". Opening, draw an arc of turn `180s` and radius `ρ÷s`, one end fixed, `s` from 1 to 0. Gaps show half-way, as with real rope. Take the nearest rope within 24dp. Hatch any overhang. Say once: "Our rope bends but never stretches."

## 5. Ways in

1. **`rope-mat`, "Lay the mat straight".** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–3. First meetings; `rim-for-inside`. Evidence: O'Dell, weak; half-rings are our guess.
2. **`night-coil`, "Where is the spark at 2 o'clock?"** A mosquito coil, 12 cm wide, lit at its outer end at 10 pm, burns evenly till 6 am. Slide the spark to 2 am; run the night. It is only 1.8 cm in, of 6. Half-way in comes at 4 am. Pull the coil straight: the spark moves evenly. STORY, PREDICT, SEE. Depth 1–3. For `double-double`. Left to burn: `(distance from middle ÷ 6)²`. [Real coils](https://en.wikipedia.org/wiki/Mosquito_coil) last 7–12 hours. Evidence: a guess.
3. **`two-witnesses`, "Which box do you believe?"** Cut the same mat into 8 slices, points up, points down. Four crusts above: half the rim. Dial 16, then 32. Crusts bulge 7.6, 1.9, 0.5dp: never flat, but less than any gap you name. Rope is flat at once, but must bend. Pick reasons for Ella, who says some was lost. COMPARE, EXPLAIN. Depth 3–4. Evidence: [a study of nine textbooks](https://files.eric.ed.gov/fulltext/EJ859751.pdf) judges both fair at about 13; weak.
4. **`draw-double`, "Twice as much, by eye".** Dough, 100dp wide. Draw a round that covers twice as much (`SketchPad`, or − and +), then four times. Both become benches. Double needs 141dp; four times, just 200. MAKE, PREDICT. Depth 1–2. Evidence: drawing [reveals the inner picture](../research/pedagogy.md), weak.
5. **`turn-paint`, "Turn the phone and it paints".** Phone upright. A long wet brush hangs from a nail in mid-sheet. Turn the phone (`rememberTilt`): the brush hangs still, the sheet turns under it. Two counters run, *edge* and *paint*. Twice the turn: both double. Twice the brush: edge doubles, paint is four times. "The short brush empties the tin in a quarter turn. The long one?" **22.5°**, not 45°. Flat, or no sensor: a dial, ±15°. HANDS, DISCOVER, PLAY. Depth 2–3. For `arc-for-slice`, `always-square`. Evidence: [fitting movement](../research/pedagogy.md) raised insight, not proof; other tasks.
6. **`what-share`, "What share is it?"** Radius 6, 60°. `60 ÷ 360 = 1/6`. Rim `12π`, so arc `2π`. Whole `36π`, so slice `6π`. Next slice: one line blank; then two; then all; then a ring. GUIDED, COMPARE. Depth 2–3. For `other-slice`, or two hints running. Evidence: [fading examples](../research/pedagogy.md), other topics.

## 6. The game: Don't Bury the Lamps

**Goal.** Onam morning in Kerala. A petal floor is [usually round, with lamps in the middle or at the edges](https://en.wikipedia.org/wiki/Pookalam). Pour every basket so each lamp stands *between* two colours.

**Rules.** A chalk circle, 6 steps from middle to rim, 26dp a step. **One measure of white petals already fills the middle, 1 step out.** Each basket is poured whole, a ring round what is there. Order the baskets (drag, or tap in turn). The last must end on the chalk. Nothing previews. *Pour*.

**Checked floor.** Lamps at 3 and 5 steps. Baskets 2, 3, 4, 5, 9, 12.

- Out to 3 steps is 3² = 9 measures. One is there: **8 = 3 + 5**.
- From 3 to 5: 25 − 9 = **16 = 4 + 12**.
- From 5 to 6: 36 − 25 = **11 = 2 + 9**.
- No other split works; order inside a group is free: 8 of 720 win.
- `double-double` gives 3 of the 6 steps *half* the petals: 5, 12, then 3, 9, then 4, 2. The sums fit (18, 30, 36); both lamps are buried.

No pi needed: every circle is counted in middle circles.

**Making floors.** Choose rim and lamps; split the measures between into baskets, all different. Keep one-answer floors. From level 3, the `double-double` plan must fit but never win. 300 floors a level: at most 549 tries each. After 5,000, use the floor above.

**Growth.** (1) One lamp, three baskets. (2) One basket to leave over. (3) As above. (4) Rim up to 7 (22dp a step), one left over. (5) Two baskets share the last ring, clockwise from a chalk ray, meeting at a lamp. At 90° in a ring of 20: 5, then 15. (6) Make a floor for a friend (untested).

**After pouring,** a buried lamp goes out: "9 measures too many before this lamp." (One measure over, at 5 steps, is only 2.6dp.) Pour again; only the first is evidence.

**Why guessing fails.** Random orders win 33% at level 1; then 4%, 1.5%, 0.2%; 5–8% at level 5. We found no game like it.

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is `look.tilt`. Difficulties are guesses.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`round-cover` (2)|r 3–20, or width 6–40, even|`.15+.15(width)+.10(no picture)+.05(r>10)`|`πr²`|`rim-for-inside`, `width-as-radius`|
|`times-bigger` (2–3)|reach or turn ×k: 1.5, 2, 2.5, 3, 4, 5; ask cover or rim|`.25+.10(k not whole)+.10(turn or rim)+.10(no picture)`|`k²` for reach and cover; else `k`|`double-double`, `always-square`|
|`slice-cover` (2–3)|r 3–24; a in twelfths, ninths or eighths of a turn, not 180°|`.30+.10(a>180)+.10(not one part)+.10(no picture)+.05tilt`|`a/360 × πr²`|`arc-for-slice`, `other-slice`|
|`bent-edge` (2–3)|same; arc, or whole edge|`.30+.15(whole)+.10(a>180)+.10(no picture)+.05tilt`|`a/360 × 2πr`; whole `+ 2r`|`arc-for-slice`, `other-slice`, `arc-only`|
|`ring-cover` (2–3)|c 1–15, b from c + 3 to 20; hole anywhere inside|`.35+.10(off middle)+.10(widths)+.10(no picture)`|`π(b² − c²)`|`width-squared`, `double-double`, `rim-for-inside`|
|`work-back` (3)|cover to r, 3–20; or slice to a|`.50+.15(find a)+.10(no picture)`|`√(A÷π)`; `360 × part ÷ whole`|`rim-for-inside` (`A ÷ 2π`), `other-slice`|
|`which-more` (1–3)|n rounds of width w against one of W; n 2–5, w 10–30, W to 60; covers 12% apart, widths misleading|`.20+.15(numbers only)+.15(prices)`|`n·w²` against `W²`|`double-double`|

The game reports `ring-cover`; level 5, `slice-cover`. Accept `25π`, or within 1.5%, so 3.14 and 22/7 pass. By script, no wrong rule above ever does. Never r = 2 (rim and cover match) or a ring 2 wide (rows 1, 5 agree).

**Fair poses.** Turn the slice and the cut. Slices past half a turn, holes off the middle, thin rings. Always to size; by eye, `gap(AREA)` apart.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|SPORT|[discus sector, 34.92°](https://cits.wa.gov.au/sport-and-recreation/sports-dimensions-guide/athletics-throwing-events)|out to 60 m: arc 36.6 m, 1,097 m²|
|FARM|[watering arm](https://en.wikipedia.org/wiki/Center-pivot_irrigation)|400 m: 50 hectares|
|PHONE|[camera opening](https://en.wikipedia.org/wiki/F-number)|1.4 times as wide, twice the light|
|NATURE|tree trunk 50 cm through*|outer 5 cm is 36% of the cut face|
|COOKING, MONEY|dosas|20–40 cm*|

**Misleading.** Wiper blades start away from the pivot: part of a ring, not a slice. A ball's skin will not lie flat. Real coils have gaps.

## 9. Hints

- **Depth 1.** "Draw a square tight round it. Is the square full?" → "Which rope is longest? Shortest?" → "Which would fill that gap?"
- **Depth 2.** "Is this asking for thread or for rope?" → "Is that number from the middle, or right across?" → "What share of a full turn is it?"
- **Depth 3–4.** "What grew: the reach, the turn, or both?" → "Which round shape could you take away?" → "Straighten it. How long is the box? How wide?"

## 10. Proof of learning

1. **The ribbon (depth 3).** "A roll of ribbon reaches 5 cm from its middle, its card core 2 cm. The ribbon is half a millimetre thick. How long is it?" A ring of 66 cm² unrolls into a strip: 66 ÷ 0.05, **about 13 m.** (`width-squared`: 5.7 m.) Reports `ring-cover`.
2. **Biscuits (depth 3).** "From a 12 cm square of dough, cut one round biscuit 12 cm wide, four of 6 cm, or nine of 4 cm. Which wastes least? Which has most crisp edge?" **All waste 31 cm². Nine: 113 cm of edge, against 75 and 38.** A known puzzle. Reports `round-cover`.

**A week later, words only.** "A 20 cm dosa costs ₹40; a 40 cm one, just as thick, ₹120. Better buy?" (**The big one: four small ones, ₹160.**) "A slice reaches twice as far, opens half as wide. More to eat? More crust?" (**Twice as much; the same crust.**)

## 11. For the app

- **Rule Book: "Lay it straight".** "Straighten a circle and it fills a box: half its rim long, one radius wide. A slice is its share of the turn. A ring is the big circle less the small one." `A = πr²`; arc `a/360 × 2πr`; slice `a/360 × πr²`; ring `πb² − πc²`. Example: their mat.
- **Opening question:** "A mosquito coil burns evenly from 10 at night to 6 in the morning, from the outside in. When is the spark half-way to the middle?" (4 in the morning.)
- **Words people type:** area of circle, pi r squared, sector, arc length, semicircle, ring, annulus, pizza slice, vritt ka kshetrafal.
- **You can** find how much any circle, slice or ring covers, and say why.
