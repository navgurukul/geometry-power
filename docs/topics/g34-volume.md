# g34 How much fits inside

"(Extract)": only an abstract or search extract read. * = our estimate. 'Filling' = volume, 'skin' = surface, 'tent' = pyramid.

## 1. What the research says

- **Skin gets mixed up with filling.** Asked for the volume, 5% of 198 US calculus students worked out a can's *skin*; for a three-sided prism, 14%. Those who got it often thought of layers, or floor × height ([Dorko and Speer](https://files.eric.ed.gov/fulltext/EJ1052960.pdf)). Moderate. Interviews with 123 children suggest a pile of cubes is first seen as loose faces ([Battista and Clements](https://eric.ed.gov/?id=EJ525136), extract).
- **"Same sheet, so same inside."** Forty pupils a grade compared two cans rolled from one sheet, tall and wide. From Grade 4, almost all said they hold the same ([Tirosh and Stavy](https://www.researchgate.net/publication/237541052_The_Role_of_Intuitive_Rules_in_Science_and_Mathematics_Education), extract). Moderate.
- **People guess a half.** In one class every group guessed half ([teacher's blog](https://www.primefactorisation.com/blog/2014/09/17/volumes-of-pyramids/)). A teacher trainer: pouring [does not show why](https://www.math.uni.wroc.pl/~swiatkow/_dydaktyka/geom-elem/zdalne/ACF08009.pdf). Weak.
- **Mix the solids.** Practising four volume rules mixed, not in blocks, scored worse at first (60% against 89%), better a week later (63% against 20%) ([Rohrer and Taylor](https://www.gwern.net/doc/psychology/spaced-repetition/2007-rohrer.pdf)). Weak: 18 college students.

We found no trial of ways to explain the third. **So:** the reason first, the seed's pouring second (way 2); skin beside filling; solids mixed early.

## 2. The big idea

**Straight up, a solid holds floor × height; drawn to a point, it holds a third of that, because space has three directions and each gets an equal share.**

**The "oh!":** on a flat sheet there are two directions, so a triangle is half. In a box there are three.

## 3. Wrong ideas

Tent: floor 6 × 6 m, 4 m high, sloping faces 5 m. Truth **48** m³.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`half-for-third`|pointed: floor × height ÷ 2|72|Bead at the lid: red is one bar of *three*.|
|`no-third`|pointed: floor × height|144|Box the tent: empty corners.|
|`slant-height`|slope for height; for skin, height for slope|60|Lean the tent: slopes grow, filling stays.|
|`skin-for-filling`|gives the whole skin, or the reverse|96|Paint it, fill it: two counters.|
|`adds-lengths`|adds the sizes|16|Lift the floor 1 cm: a whole layer comes.|
|`width-as-radius`|width across used as reach|can 6 wide, 4 tall: 144π; truth 36π|Four such cans fill that one.|
|`same-skin`|same sheet rolled, so same filling|20 × 30 cm: "same"; truth 1.5 times|Pour one into the other.|
|`taller-more`|the taller holds more|cans: reach 2, tall 9 beats reach 3, tall 4; truth: same|Pour across: brim to brim.|

Rows 1, 4, 7: section 1. Row 3: [examiners in West Africa](https://www.waeconline.org.ng/e-learning/Mathematics/maths218nq4.html). Row 5: [mistakes](../research/mistakes.md). Row 8: [seven experiments](https://econbiz.de/Record/vital-dimensions-in-volume-perception-can-the-eye-fool-the-stomach-raghubir-priya/10013030005) with shoppers (extract). Rows 2, 6: guesses.

**First question.** "How much air is in this tent?", all lengths shown. Rows 1–5 all differ. Then the rolled sheet: *tall*, *wide* or *same*? Row 8 says tall, row 7 same.

## 4. The signature interaction: One bead, six rooms

**Place.** A lamp maker's bench. In a glass box, eight stretchy threads run from the corners to one bead. Thin sheets between them make six rooms: red below and above, blue left and right (dotted), yellow front and back (striped).

**On screen (360dp).** Task line, 56dp. Scene, 328 × 268dp: a 6 cm cube, `turn 32, lift 24`, about 190 × 200dp. Under it three equal bars, 24dp high, one a colour, each split between its two rooms. Symbols and buttons, 48dp.

1. **Bet.** The bead starts at the lid. "This red tent stands on the whole floor. How many tentfuls fill the box?" Slider, 1½ to 5. The bead sinks to the middle.
2. **Turn the box.** Six rooms, all alike: `216 ÷ 6 = 36` ml each. So each colour is `36 | 36`: a third of the box.
3. **Pull sideways.** Three rails, one a direction, carry the bead. Right: the blue split runs from `36 | 36` to `60 | 12`. The red tents lean, but **the red split does not stir**: the same thin cards, only slid (*Cards*).
4. **Pull up.** Each centimetre moves 12 ml from ceiling room to floor room: `48 | 24`, `60 | 12`, `72 | 0`. Red trades only with red. At the lid, the bet's tent is *all* the red: 72 of 216. Words arrive: `floor × height ÷ 3`.
5. **Into a corner.** One room of each colour is left. Pull them apart: three equal tents, each a third of a turn on.
6. **Pull the walls.** 6 × 4 × 3: each bar 24 of 72. Still thirds.
7. **Flat.** A pane lifts off: a bead, four triangles, *two* colours, each half. "Why half here, a third there?"

First visit: 1–5.

**Without dragging:** tap a wall and the bead moves 1 cm towards it; *To the lid*; *To a corner*; wall + and −.

**Builder.** A room is `Solid.pyramid(wall, bead)`, filling wall × distance ÷ 3, exact; none at distance 0. After 8dp, take the rail nearest the finger's direction: on screen, 47° or more apart; 20, 14, 21dp a centimetre. Only the pulled colour is solid; the rest `glass`, furthest first. Depth 4 asks why a step up is fair: every card thickens by the same share. 20,000 random boxes agreed.

## 5. Ways in

1. **`one-bead`, "One bead, six rooms".** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–4. First meetings; `half-for-third`. Evidence: a guess, built on the old [cube in three equal pieces](https://www.math.brown.edu/tbanchof/Beyond3d/chapter2/section02.html).
2. **`tilt-pour`, "Tip it in".** Cone, half-ball bowl and can, all 10 cm wide and 5 cm tall. Bet; then tilt the phone (`rememberTilt`), pull the rim, or tap *Pour*. Cones into the can: three. Into the bowl: two. So 1, 2, 3. "Why three?" opens way 1. PREDICT, SEE, HANDS. Depth 1–2. For people who must see it. Evidence: the class above; weak.
3. **`pull-up`, "Draw a floor, pull it up".** Draw any closed shape (`SketchPad`), or pick one. Pull it up (or +1): each centimetre lays *one more of the same layer*. Counters: *filling*, *skin*. Pinch the top to a point: a third, whatever you drew. MAKE, HANDS, SEE. Depth 1–2. For `adds-lengths`, `skin-for-filling`. Evidence: twelve fourth graders [reasoned well with a rising floor](https://researchwith.montclair.edu/en/publications/exploring-students-dynamic-measurement-reasoning-about-right-pris/) (extract); weak.
4. **`one-sheet`, "Tall roll or wide roll?"** The screen is a 20 × 30 cm tin sheet. Phone upright, it rolls into a tall can; on its side, a wide one (or tap *Turn*). Bet; fill both with rice: 955 against 1,432 ml. "Which length counts twice?" Try real paper. COMPARE, PREDICT. Depth 1–3. For `same-skin`, `taller-more`. Evidence: section 1, for the error only.
5. **`cloth-or-air`, "Cloth or air?"** One tent. Cloth lies along the slope: `4 × 6 × 5 ÷ 2 = 60` m². Air stands upright: `36 × 4 ÷ 3 = 48` m³. Next a party hat, reach 5, tall 12, slope 13, one line blank: paper `π × 5 × 13`, room `π × 25 × 12 ÷ 3`. Then tin, box, ball, never two alike running. GUIDED, STORY, COMPARE. Depth 2–3. For `slant-height`, or two hints running. Evidence: mixing, above; [fading examples](../research/pedagogy.md), moderate.
6. **`what-is-a-ball`, "What is a ball worth?"** Left: half a ball, reach 5. Right: a can, 5 tall, with a cone scooped out, tip down. Slide a level blade (or +1) up both. At 3: a round of 16π, a ring of `25π − 9π`. At 4: 9π both. Always equal, so half a ball is can less cone: two-thirds of the can. Then cut the ball into needle tents meeting in the middle: filling = skin × reach ÷ 3, so skin = `4πr²`. EXPLAIN, SEE, DISCOVER. Depth 3–4, after g22. For people who ask why. Evidence: a guess.

## 6. The game: Ring the Noon Bell

**Goal.** An old water clock on a tower. One bucket must come down through hanging pots and tip the last onto the bell.

**Rules.** A pot tips **only when brim-full**, like a [bamboo tipper](https://en.wikipedia.org/wiki/Shishi-odoshi). Too big never fills; too small spills, and the next one starves. A pot can tip into either of the two just below. Trace a way down (or tap pots), then *Pour*. No preview. Rows of 4 and 3; each pot 80 × 72dp, drawn at 4dp a unit, sizes under it. A cone hangs either way up. Count in 'discs': 1 out from the middle, 1 tall. No π needed.

**Checked clock.** Bucket: a can, 3 out, 4 tall: `3 × 3 × 4 = 36`. (out·tall)

|Row|Pots, left to right|True filling|
|---|---|---|
|A|can 2·9, cone 3·4, **cone 3·12**, can 6·2|36, 12, **36**, 72|
|B|cone 3·8, cone 6·1, **ball 3**|24, 12, **36**|
|C|can 3·4, cone 2·9, **cone 6·3**, bowl 3|36, 12, **36**, 18|
|D|ball 3, **can 6·1**, cone 6·2|36, **36**, 24|

- Only the bold way works. A1 is right, but the one pot below holds 24.
- `no-third` takes A2, B2, C2; A2 holds 12. `half-for-third` takes A1, B1, C1, D1; B1 holds 24.

**Making clocks.** Pick an amount. Lay a true way of equal pots, so a win always exists; from level 2, a false way that suits `no-third` or `half-for-third`; near misses elsewhere. Keep it if exactly one way works and no wrong rule wins. Most tries: 775 over 300 clocks at level 3; 4,269 over 100 at level 4. After 20,000, use this one.

**Growth.** (1) Boxes, three rows. (2) Pyramids too, four rows. (3) As above. (4) Five rows; the bucket and some cones give only their slope (after g22). (5) Two buckets whose ways must meet: 12 and 24 make 36. (6) Hang a clock for a friend; the phone counts its ways (untested).

**After a miss** the stuck pot shows its water: "36 in a pot for 72." Only the first pour is evidence.

**Why guessing fails.** A random way wins 8%, 5%, 5%, 2.5% and 4% at levels 1 to 5. A simulated eye that picks pots *looking* as big wins 4% at level 3. One search found no game like it.

## 7. Problem families

A bracket is 1 if true, else 0. Difficulties are guesses. `F` floor, `h` height, `r` reach, `s` slope.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`straight-up` (1–3)|box, other prism, can; sides or r 2–12, h 2–15|`.15+.10(round)+.10(odd floor)+.10(lying down)+.05(width)`|`F × h`|`adds-lengths`, `skin-for-filling`, `width-as-radius`|
|`to-a-point` (2–3)|pyramid, cone; half-width, h, s from 3-4-5, 5-12-13, 8-15-17, doubles|`.30+.15(only s given, after g22)+.10(round)+.10(leaning, tip down)`|`F × h ÷ 3`|first five; `width-as-radius`|
|`ball-bowl` (2–3)|r 2–12|`.35+.10(half)+.10(width)`|`4πr³÷3`; half, `2πr³÷3`|`skin-for-filling`, `width-as-radius`|
|`skin` (2–3)|can, 0–2 ends; tent cloth; cone coat; ball|`.35+.10(open end)+.15(s to be found, after g22)`|`2πrh + ends`; walls; `πrs`; `4πr²`|`slant-height`, `skin-for-filling`|
|`which-holds` (1–3)|equal, or a clear gap apart; two times in three the taller does not hold more|`.20+.15(numbers only)+.15(two kinds)`|compare fillings|`taller-more`, `same-skin`, `no-third`|
|`how-deep` (3)|pour or sink A in a straight pot B; no overflow|`.50+.10(sunk)+.10(A has a point)`|A's filling `÷` B's floor|`half-for-third`, `no-third`|
|`joined` (3)|can + cone roof; can + bowl; can less cone|`.50+.10(a hole)+.10(only s given)`|add or take away|`no-third`, `slant-height`|

`Sense` has no volume: use 1½ × `gap(AREA)`*. The game reports `which-holds`. Accept `36π`, or within 1.5%, so 3.14 and 22/7 pass. Redraw when two rules land within 3% (up to one draw in nine): skin and filling match for a ball with r = 3.

**Fair poses.** Lying down, tip down, leaning, seen from below. Mark the upright height, unless finding it is the task.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|FARM|wheat heap, [about 22°](https://uknowledge.uky.edu/bae_facpub/85) steep|6 m across, 1.2 m high: 11 m³|
|NATURE|10 mm of rain on a 10 × 4 m roof ([1 mm: a litre a m²](https://thebetterindia.com/sustainability/bengaluru-rainwater-harvesting-balcony-home-guide-12215369))|400 litres|
|SPORT|football, [68–70 cm round](https://www.theifab.com/laws/chapter/22/section/32)|11 cm reach: about 5.5 litres|
|COOKING|half-ball ladle, 8 cm wide*|134 ml|
|BUILD|pillar, 30 cm wide, 3 m tall*|212 litres|

**Misleading.** Buckets and tumblers widen upwards: neither can nor cone. Outside sizes include walls.

## 9. Hints

- **Depth 1.** "Does it stay as wide all the way up?" → "Which box just fits it?" → "How much of that box is empty?"
- **Depth 2.** "Paint it, or fill it?" → "How much lies in one layer on the floor?" → "Straight up, or to a point?"
- **Depth 3–4.** "Which length stands square on the floor?" → "Which room shares its colour?" → "Could you add a piece, then take it away?"

## 10. Proof of learning

1. **The tipped box (depth 3).** "An open box, floor 30 × 20 cm, 12 cm deep, is full. Tip it over one bottom corner until the water just touches the three corners next to that one. How much is left?" A tent on half the floor, 12 high: `300 × 12 ÷ 3` = **1,200 ml**, one sixth. (`half-for-third`: 1,800; `no-third`: 3,600.) Reports `to-a-point`.
2. **Ball in a tin (depth 3).** "A ball 10 cm wide just fits a tin 10 cm tall. Which is bigger: the tin's label, once round, or the ball's skin? How much water fits round the ball?" **The same, 100π = 314 cm²; 262 ml, a third of the tin.** Reports `joined`.

**A week later, words only.** "A paper cone is as wide and tall as a straight tin. Pour one full cone in. How high is the water?" (**A third.**) "In a tin twice as wide, just as tall?" (**A twelfth.**)

## 11. For the app

- **Rule Book: "Three directions, three shares".** "Straight up: floor × height. To a point: a third of that. A ball: a third of its skin × its reach. Slope for skin, upright for filling." `V = Fh`; `V = Fh/3`; `V = 4πr³/3`. Example: their bead.
- **Opening question:** "A paper cone is as wide and as tall as a can. How many conefuls of rice fill the can?" (Three.)
- **Words people type:** volume, surface area, cylinder, cone, sphere, pyramid, prism, capacity, litres, slant height, ghanfal, aytan.
- **You can** find how much any box, can, tent, cone or ball holds, and say why a point means a third.
