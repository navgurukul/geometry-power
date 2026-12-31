# g28 The same view from everywhere

"Extract": only a search extract was read. * = our estimate. 'Middle corner' = angle at the centre; 'rim corner' = angle at the edge.

## 1. What the research says

- **Moving figures helped here.** Two classes in Ghana, 58 students, one teacher, three weeks. The one that moved the figures scored clearly higher ([r = 0.61](https://www.frontiersin.org/journals/education/articles/10.3389/feduc.2026.1930147/full)). Weak to moderate: one school, whole classes, no later test.
- **People take the small middle corner when the big one is meant.** Three future teachers did. One mended it by dragging the point past the arc's end, one when asked which arc both corners share ([Liang](https://openjournals.libs.uga.edu/tme/article/download/2093/2599/5529)). Weak: three people.
- **The half is remembered, not understood.** England's teacher guide lists slips: doubling the wrong way, calling both equal, making them add to 90, 180 or 360. It grows every rule from [one root](https://www.ncetm.org.uk/media/itff4a0y/ncetm_ks4_cc_11_2.pdf). Weak: advice, no counts.
- **People assume.** South Africa's 2024 markers saw opposite corners called equal, and a chord assumed to be a diameter ([Q9](https://www.education.gov.za/Portals/0/Documents/Reports/2024/2024%20NSC%20Diagnostics%20Book%201.pdf)). Moderate: national, uncounted.
- **Short arcs look flatter than they are** ([study](https://doi.org/10.1016/j.visres.2015.12.003), extract). So never judge a sketched curve.

We found no study of learning this by walking or with sticks. **So:** one root; ask *which arc*; drag past the ends.

**We replaced the seed.** g01 has a walker and a map; g18's game frames a photo. Better: [two sticks fixed together, sliding on two nails, draw an arc](https://woodgears.ca/shop-tricks/large_arc.html).

## 2. The big idea

**A corner on the rim is half the piece of rim it looks at, so from every place on one side the view is the same.**

**The "oh!":** two straight sticks drew a round line.

## 3. Wrong ideas

`c` = middle corner, `e` = rim corner.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`other-way-double`|rim = `2c`; middle = `e ÷ 2`|c 80 → 160 (40)|Fill the middle with rim corners: two fit.|
|`same-as-middle`|rim = `c`|80 → 80 (40)|Slide the corner in from the rim: half stays empty.|
|`makes-180`|rim = `90−c` under 90, `180−c` up to 180, else `360−c`|80 → 10 (40)|Open the sticks: both corners grow.|
|`small-middle`|always half the *small* middle corner|c 100, short side → 50 (130)|Paint what it looks at.|
|`nearer-is-wider`|nearer the nails, wider view, even on the rim|"wider" (same)|The sticks are screwed tight.|
|`opposite-same`|opposite corners in a ring are equal|70 → 70 (110)|Lay both frames side by side.|
|`looks-through-middle`|a long chord goes through the middle|90 (can't tell)|Tilt the chord a little.|
|`any-four`|some ring fits any four corners|70, 110, 70, 110: yes (no)|Swell a hoop; it misses.|

Rows 1–4, 6, 7: section 1. `any-four`: [exam notes](https://lpgs.fireflycloud.net/resource.aspx?id=173150), weak. `nearer-is-wider`: a guess.

**First question.** A ring, middle marked, its corner 80°. "How big is the corner on the rim?" Truth 40; rows 1–3 say 160, 80, 10. Then middle 100°, rim corner on the short side: truth 130; `small-middle` says 50, `same-as-middle` 100.

## 4. The signature interaction: Two nails, two sticks

**Place.** A carpenter's yard; a board for a door top.

**On screen (360dp).** Task line, 56dp. Board, 328 × 300dp, turned by `stage.pose()`. Two nails, 160dp apart. A frame: two sticks, 14 × 230dp, screwed at 60°, a pencil through the tip. A 48dp knob sits 40dp beyond the tip, so no finger hides the line.

1. **Bet.** "Both sticks must always touch a nail. What will the pencil draw?" Sketch it (`SketchPad`), or tap *roof*, *flat*, *round*. The guess stays, pale.
2. **Slide.** Pull the knob. The frame swings by itself, both nails glowing. The pencil leaves a round line, nail to nail. The screw always reads `60°`. Tap three spots; pale frames stay: `∠APB = ∠AQB = ∠ARB = 60°`.
3. **Off the line.** Loosen the screw. Pull the tip 30dp inside: **73°**. 30dp outside: **51°**. On this side, it is 60 only on the line.
4. **The middle.** "How big is the corner from the ring's middle?" Bet. Drag in wooden 60° corners. One: half empty. Two: full. `∠AOB = 2 × 60° = 120°`.
5. **Turn the screw.** 50°: a bigger ring. 75°: smaller. "Stop when the middle lands on the string between the nails." **90°**: a half circle.
6. **The missing piece.** Back at 60, the ring is open below the nails. "Which frame finishes it?" 60, 90, 120 or 150. **120** joins exactly. Side by side, the 60 and the 120 make one straight edge, 180°. The middle's *big* corner is 240 = 2 × 120.

Last come the words 'arc', 'angle at the centre', 'angle at the edge'. First visit: 1–4.

**Without dragging:** ‹ › slides the tip 10° round; − + turns the screw 5°; tap a corner to send it.

**Builder.** Nails A(−80, 0), B(80, 0), corner t: ring radius `80 ÷ sin t`, middle `80 ÷ tan t` above the nails (below for t over 90). At 60: 92.4 and 46.2dp. Tip = `on(circle, t)`, following the finger's direction from the middle, stopping 8° from each nail. Screw: 50–150°; re-centre the view as the ring changes. One magnet: 90, within 1°.

## 5. Ways in

1. **`two-nails`, "What will the pencil draw?"** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–3. First meetings. Evidence: the Ghana trial; the frame is our guess.
2. **`turn-to-see`, "How far must you turn?"** Hold the phone upright. A round field with two poles hangs still in the room; you are at mid-glass; a line on the glass points up. Turn the phone (`Tilt.turn`) to sweep the line from pole to pole: 40°. Hop along the rim; the view swings so the poles are above you. "More turning, less, the same?" 40. In the middle: 80. Or drag the line. HANDS, SEE, PREDICT. Depth 1–2. For `nearer-is-wider`, restless people. Evidence: Liang's sweep idea, weak.
3. **`paint-the-rim`, "What is it looking at?"** Paint, with a finger, the piece of rim a corner looks at. The paint fills a slice at the middle, 100; the corner prints half, 50. Watch one, finish one, do one. Then pull the corner past a nail: the paint drains, the *other* piece fills, 260, and the corner jumps to 130. Or tap a piece. GUIDED, SEE. Depth 2–3. For `small-middle`, long pauses. Evidence: Liang; [fading](../research/pedagogy.md), moderate.
4. **`fair-cut`, "Exactly half, no measuring".** Cut a round cake by eye: 47 to 53, perhaps. Now slide a paper sheet's corner along the rim; twist with ↺ ↻. Its edges cross the rim at two dots. Cut there: 50 to 50. Two fair cuts cross in the middle. "Would a 60° corner do?" Try a real plate. MAKE, STORY, COMPARE. Depth 2–3. For practical people. A guess.
5. **`swell-hoop`, "Can one hoop touch all four?"** A rectangle, a leaning box, a kite with two square corners, a trapezium with matching slants. Bet. A hoop held by corners A and B swells as you pull, or tap +, until it takes C. Is D on it? Only the box misses. Then just numbers: opposite corners must add to 180; the box has 70 + 70. PLAY, COMPARE, PREDICT. Depth 2–3. For `any-four`, `opposite-same`. A guess.
6. **`why-two`, "Why exactly twice?"** Draw a line from the rim corner through the middle. Spokes make two triangles with two sides the same (g10). Tiles: `a, a` and `b, b`; outside corners `2a`, `2b`; so `2a + 2b = 2(a + b)`. Pull until the line falls outside: now take away, `2b − 2a`. Two rules come free: a straight middle, 180, gives 90; opposite corners look at all 360, so they make 180. EXPLAIN, GUIDED. Depth 3–4. For people who ask why. Builder: drop `CENTRE`, `SAME_ARC`, `HALF_CIRCLE`, `CYCLIC` from the `Reasoner`'s rules. Evidence: the guide's one root, weak.

## 6. The game: Light It Once

**Goal.** A round hall at night. Light every picture once. Never light the old cloths. Light fades cloths, and twice-lit pictures.

**Rules.** The wall has 18 panels, each 20° seen from the middle (radius 140dp: 49dp a panel). Hooks are on the rim, between panels, and perhaps in the middle. Each lamp's beam is stamped on it. Hang one on every hook; some are spare. Drag or tap where its light *starts*; it runs clockwise. **No light shows while you plan.** Then *Switch on*. A lamp cannot light the wall it hangs on; the middle takes only lamps that fill whole panels.

So a 60° lamp lights 6 panels from the rim, 3 from the middle.

**Checked board.** Pictures on 1–6 and 14–17. Hooks: the middle, and the rim between 15 and 16. Lamps 40, 60, 80, 120.

- The rim hook hangs inside 14–17, so it must light 1–6: six panels, **60°**.
- The middle must light 14–17: 4 × 20 = **80°**.
- Someone with `same-as-middle` hangs 120 on the rim. It floods 1–12.
- Of 2,052 plans, only this one works.
- **Next night** the hook is between 3 and 4. Same pictures: **40** on the rim, **120** in the middle.

**Making boards.** Hang random lamps; what they light are the pictures; add spares. Search all plans; keep boards with exactly one answer, not found by the wrong rule. Slowest of 1,200: 260 tries. Stop at 600 and use the board above.

**Growth.** (1) One rim hook, four lamps. (2) Two rim hooks, three lamps. (3) As above. (4) Two rim hooks and the middle. (5) "Light the whole wall": two rim hooks; 50, 70, 90, 120, 130. Only 50 and 130 make 180. (6) Set a hall for Ella (untested).

**After a miss** the beams stay lit and a cloth pales. "How much wall does it light from there?" Change any lamp. Only first plans count as evidence.

**Why guessing fails.** Random lamps, each started at the edge of some pictures, win 25%, 8%, 3% and 0.3% of rounds 1–4 (300 boards each); aimed anywhere, 3% or less. We know of no such game (not searched widely).

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is 0 to 1.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`rim-or-middle`|c even, 20–170; not 56–64, 116–124|`0.10+0.15(ask middle)+0.15(middle outside the corner)+0.10tilt`|`c/2`; `2e`|`other-way-double`, `same-as-middle`, `makes-180`|
|`two-places`|e 20–160, not 86–94|`0.15+0.25(across)+0.15(close to a nail)+0.10tilt`|`e`; across, `180−e`|`nearer-is-wider`, `opposite-same`|
|`short-side`|c even, 20–170; not 68–76, 114–126|`0.40+0.15(backwards)+0.10tilt`|`180−c/2`; backwards, `2e`|`small-middle`, `same-as-middle`|
|`through-middle`|corner a 10–80, not 42–48; one in four hides whether AB passes the middle|`0.25+0.20(hidden)+0.10tilt`|`90−a`; hidden: can't tell|`looks-through-middle`|
|`four-fit`|four corners adding to 360; half fit; or find the fourth corner|`0.35+0.15(neat shape that fails)+0.10tilt`|fits exactly when opposites add to 180|`any-four`, `opposite-same`|
|`from-spoke`|corner between chord and spoke, a 10–80; not 28–32, 42–48, 58–62|`0.50+0.15(asked backwards)+0.10tilt`|rim corner on the long side `90−a`|`other-way-double`, `same-as-middle`|
|`equal-marks`|n marks, 9, 10, 12, 18 or 20; the corner looks at g gaps, 1 to n−2|`0.25+0.20(g>n/2)+0.15(ask the gaps)`|`180g/n`|`same-as-middle`; `small-middle` if g>n/2|

By script, with these gaps no listed wrong rule comes within 4° of the truth.

**Fair poses.** Any turn, flip and size; rim corner near a nail; middle inside, on or outside the corner. Never squash a ring. A chord misses the middle by `gap(LENGTH)`; `four-fit` near misses differ by `gap(ANGLE)`.

## 8. Parts of life

- **BUILD:** a door top 120 cm wide and 20 cm high. The frame: 143°. The ring's middle is 80 cm *below* the nails, in thin air.
- **TRAVEL:** steer so the corner between two landmarks stays steady, and a ship follows a ["circle of equal angle"](https://thenauticalalmanac.com/2017_Bowditch-_American_Practical_Navigator/Volume-_1/04-%20Part%202-%20Piloting/Chapter%2011-%20Use%20Of%20A%20Sextant%20In%20Piloting.pdf).
- **SPORT:** a football goal is 7.32 m wide. From the penalty spot, 11 m out, it opens 37°; also from 4.9 m out, 6.1 m to the side.
- **ART:** a stage 10 m wide just fills a 60° lens* from 8.7 m back, and all along that ring.

**Misleading.** Cake slices and clock hands: corners at the middle. Cinema seats rise, so one flat ring won't do. Only the *width* of view stays; from the side a screen looks squashed.

## 9. Hints

- **Depth 1.** "Did the screw move?" → "Which two nails does it look at?" → "Slide it in your mind to an easier place."
- **Depth 2.** "Does it stand on the rim or in the middle?" → "Paint the rim it looks at." → "What else looks at that piece?"
- **Depth 3–4.** "Are you *told* it passes through the middle?" → "Draw a spoke. Which sides match?" → "What do both opposite corners look at, together?"

## 10. Proof of learning

Checked by script.

1. **Clear of the rocks.** A ring through two shore lights goes round some rocks; from anywhere on it, at sea, the lights look 50° apart. Your boat reads 42°. Clear? Another reads 58°. Clear? **Yes, outside. No, inside.** Reports `two-places`.
2. **The lopsided star.** Five points on a ring, joined into a star. Four tips are 30°, 40°, 50°, 25°. The fifth? **35°**: the five tips look at the whole rim once, half of 360. Reports `equal-marks`.

**A week later, words only.** "Two poles look 35° apart, and stay so all along your walk. What path is it? From its middle, how far apart?" (**Part of a ring through both; 70°.**) "Opposite corners are 80° and 95°. Can one ring touch all four corners?" (**No: 175.**)

## 11. For the app

- **Rule Book:** "A corner on the rim is half the arc it looks at; the corner at the centre is all of it. So: same arc, same corner. Half a circle: 90°. Four points on a circle: opposite corners make 180°, and backwards too." `∠AOB = 2∠APB`; `∠APB = ∠AQB`; `∠A + ∠C = 180°`.
- **Opening question:** "Can two straight sticks draw a perfectly round line?"
- **Search words:** circle theorems, angle at the centre, central angle, inscribed angle, semicircle, same segment, subtended, cyclic quadrilateral, concyclic, Thales, chakriya chaturbhuj.
- **You can** tell how wide something looks from anywhere on a ring, and halve a circle with a sheet of paper.
