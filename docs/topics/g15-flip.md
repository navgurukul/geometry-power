# g15 Flip it over

A 'twin' is a mirror image. One 'step' in the room is 30 cm.

## 1. What the research says

- **Slant is the trouble.** Of 147 Turkish Grade 8 pupils, 91% drew the twin across an upright mirror beside the figure, 75% across a level one, 57–63% across slanted ones ([Köse](https://dergipark.org.tr/en/download/article-file/87283)). Moderate.
- **People keep "same distance" and lose "square-on".** With a slanted mirror, 28 of 39 German ten-year-olds minded distance; 5 used the shortest one. Nearly all who succeeded had turned the sheet ([Götz and Gasteiger](https://link.springer.com/article/10.1007/s10649-022-10145-5)). Moderate for the errors, weak for the cure.
- **Squared paper can feed the mistake,** as people count along its lines. Without it, four of six pairs of French pupils drew an upright stick's twin upright too. One pair folded a stick that crossed the mirror and disbelieved the result ([Grenier](https://irem.univ-grenoble-alpes.fr/medias/fichier/7x3_1570693174470-pdf)). Weak: twelve pupils.
- **Addresses do not rescue it.** Of 235 South African Grade 11 learners, none tried the flip in y = x ([study](https://www.scielo.org.za/j/saje/a/5FzXqpstj8GXGqGZSMjLPqj/?lang=en)). Moderate: one task.
- **Real mirrors have not taught us.** Walking beside a covered "mirror", 48 students expected to see themselves 71 cm too early, on average ([Croucher](https://experimental.psychologie.uni-mainz.de/files/2024/06/2002croucher-berta-hecht.pdf)). Moderate.

**So:** slant early, no tiles at first, sticks as well as dots, and a reason to care where the twin *is*. Folding stays in g07; aiming is the heart here.

## 2. The big idea

**A point's twin lies straight through the mirror, square to it, just as far behind; so every place on the mirror is equally far from both.**

**The "oh!":** to hit something off a mirror, aim at its twin, which isn't there. The bent path is exactly as long as the straight one.

## 3. Wrong ideas

`r(p)` = `Move.flip(a, b).apply(p)`; `F` = the foot of p on the mirror; `n` = a unit arrow square to it; `d` = distance along n.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`page-across`|goes along the page: sideways if the mirror is steeper than 45°, else up or down (at 45°, either); then the same again|mirror M through (0, 0), (1, 2): (4, 3) → (−1, 3); truth (0, 5)|Swing the room: the print lands elsewhere.|
|`stays-parallel`|slides the figure over unflipped, keeping the gap: `p − (dmin + dmax)·n`|y = x; stick (4, 1)–(4, −1) → (0, 5)–(0, 3); truth (1, 4)–(−1, 4)|The key's teeth point the wrong way.|
|`one-side-only`|corners on the smaller side stay put|up-down road; stick (−1, 2)–(3, 1): leaves (−1, 2); truth (1, 2)|Two boats cross over, both ways.|
|`on-the-glass`|the twin is on the mirror: `F`|M: (4, 3) → (2, 4)|Aim there. The beam misses.|
|`wrong-number`|changes the number named by the mirror's road|across road: (3, 2) → (−3, 2); truth (3, −2)|Pull the thread; watch which number moves.|
|`always-from-home`|treats x = k as x = 0|x = 3: (5, 2) → (−5, 2); truth (1, 2)|Lengths read 2 and 8.|
|`middle-spot`|the bounce is halfway: `L/2`|2 and 3 off, 10 apart: 5; truth 4|It lights a shoe one step short.|
|`step-back-more`|you see more of yourself from farther off: `2m × new ÷ old distance`|6 cm of glass, 20 → 40 cm: 24 cm; truth 12|The phone's own black screen.|

Rows 1–3: section 1 (row 3 is our reading). Rows 4 and 8: about 30% of university students before teaching, 70% after it ([talk slide](https://physics.umd.edu/perg/papers/redish/talks/Light/s0029.htm); study not read): weak. Rows 5–7: our guesses.

**First question.** No tiles, no numbers. Mirror M, a dot at (4, 3). "Put its twin." Truth (0, 5); `page-across` (−1, 3); `on-the-glass` (2, 4). All lie over 2 steps apart. Next, a stick beside a 45° mirror shows `stays-parallel`.

## 4. The signature interaction: Aim at what isn't there

**Place.** A power cut. A room from above: tall mirror, torch, lost keys, a cupboard in the way.

**On screen.** Task line, 56dp. Scene, 328 × 300dp, 24dp a step. The torch is 2 steps from the mirror, the keys 3, and 10 apart along it. At any turn from `stage.pose()` this fits in 280dp. The cupboard covers 4.5–6.5 along, 1.6–3.2 out. Behind the mirror: black.

1. **Bet.** "Bounce the light onto the keys. Where should it hit the mirror?" Slide a chalk mark along the mirror; fire. Halfway lights a shoe.
2. **Pull the twin out.** "Where do the keys *seem* to be?" Drag from the keys through the glass. A thread follows; a bead sits where it crosses. No magnet. Let go: a pale key hangs there, and only now numbers appear: `3 | 2`, `70°`.
3. **Swing.** Hold the button. The room lifts over the mirror like a page (`Move.part`) and the key prints its true twin. If they differ, the broken promise glows: *same distance* or *square-on*. Mend it: `3 | 3`, square mark. The teeth now point the other way: flipped, not slid.
4. **Aim.** Drag a line from the torch straight to the twin, through the glass. It crosses at 4. Let go: the part behind folds back, and the keys shine. Straight or bent: 11.2 steps. Slide the mark: its threads to key and twin stay equal.
5. **Hinge.** Drag the mirror's edge (48dp). It opens 10°; the twin goes 20° round the hinge, never nearer or farther. Stop at a slant; pull the twin out again, square to the *glass*.
6. **Tiles.** Floor tiles fade in. Mirror upright: `(4, 1) → (−4, 1)`. At 45°: `(4, 1) → (1, 4)`. "What happened to the numbers?" Words last: 'reflection', 'image', 'mirror line'.

First visit: 1–4. **Without dragging:** tap a place. Arrows nudge half a step along the *page* (along the mirror would give it away). Buttons turn the mirror 10°. Judge with `slack(LENGTH)`.

## 5. Ways in

1. **`aim-at-nobody` "Aim at what isn't there"**: HANDS, DISCOVER. Depth 1–3. Section 4. For people who learn by trying. Our guess, built on Götz.
2. **`stand-it-up` "Turn the phone, not your head"**: SEE, GUIDED. Depth 1–2. Place a twin by eye across a slanted mirror. Turn the phone itself until the mirror stands up; place it again. Both misses show as gaps. Third time, no turning. Other way: a ↻ button; no sensor needed. Real paper is offered: fold on a slant, push a pencil tip through. For `page-across`. Evidence: Götz.
3. **`drive-twin` "Drive the other boat"**: PLAY, HANDS. Depth 1–2. A slanted buoy line splits a harbour. You drag your boat over clear water; its *twin* must thread a 48dp channel between rocks. At 45°, right becomes up. "Bring the boats together": only on the line. Other way: four arrows, one tile each. For restless hands. Our guess.
4. **`secret-mirror` "One question is enough"**: COMPARE, EXPLAIN. Depth 2–3. No picture. Ella hides a mirror. Send any address; she returns its twin. Where is her mirror? (Halfway between, square-on.) (An unchanged address gives only one place on it.) Then build the rule from tiles: `(a, b) → (b, a)`. For people who like codes. Our guess.
5. **`black-glass` "How much mirror do you need?"**: STORY, PREDICT. Depth 1–3. The screen goes black with two thin marks 6 cm apart (about: sized from the display). How much of your face fits between? "Hold it twice as far off. More, less or the same?" The same: 12 cm. No camera. Other way: a side view with a person to slide. For people who trust their eyes. Evidence: the slide.
6. **`one-bucket` "The shortest walk to water"**: EXPLAIN, GUIDED. Depth 3–4. House 5 from a river, garden 1, 6 apart along it. Halfway: 8.99. Best: 8.49, at 5. "Why can nothing beat it?" Order the reasons: a flip changes no length → any bent walk equals a walk to the garden's twin → straight is shortest. For people who ask why. Unverified.

## 6. The game: The guest with no reflection

**Goal.** A palace hall at night, one wall a mirror so clean nobody sees it. Some figures are guests, some are twins. One is a ghost, who has no twin. Find the glass *and* the ghost.

**Rules.** Hall 328 × 328dp, 11 × 11 tiles, figures at least 2 tiles apart. Tie threads between figures to think; they reveal nothing. Set the glass by two 48dp knobs that stop on half tiles, or two taps. Tap the ghost. **Lights up.** Your glass makes its twins; figures it cannot match stand alone. A night is three halls, all set before any light. Mend them after; first tries are the evidence. Clue: a guest waves, and so does its twin.

**Checked hall.** Figures: (3, −3), (−5, 1), (2, 0), (−2, 2), (0, −4), (−4, −2), (4, −1), (−4, 3), (3, 4).

- A level glass at height ½ looks good: it pairs (3, 4)–(3, −3) and (−4, 3)–(−4, −2). Five are left.
- Join (2, 0) to (−2, 2): halfway is (0, 1). Three more threads run the same way: (3, −3)–(−5, 1), (0, −4)–(−4, −2), (4, −1)–(−4, 3). Halfway points: (−1, −1), (−2, −3), (0, 1).
- **Glass:** through (0, 1) and (−1, −1), so y = 2x + 1. **Ghost: (3, 4).** Nobody stands at (0.6, 5.2).
- "Which side is the real hall?" The ghost's.

**Making halls.** Pick a glass; flip random guests; keep twins that land on tiles; add a ghost. Accept only if no other glass pairs as many. From level 3, an upright or level glass must pair at least two couples. Slowest of 1,600 halls: 94 tries. After 300, use the hall above.

**Growth.** (1) Two couples, upright or level glass. (2) Three, 45°. (3) Four, any slant. (4) Five. (5) No tiles. (6) Perhaps no ghost, or two. (7) Set a hall for Ella. Levels 5–7 are untested.

**Why guessing fails.** Calling two random figures twins finds the glass in 22%, 13%, 12% and 8% of halls at levels 1–4: at level 3, one night in 600. Trusting only upright and level glass wins none from level 2.

## 7. Problem families

A bracket is 1 if true, else 0; `slant` = neither upright nor level.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`find-twin`|point at least 1 step off; mirror along (0,1), (1,0), (1,±1), (1,±2), (2,±1)|`0.10+0.20(45°)+0.35(other slant)+0.15(no tiles)+0.15tilt`|`r(p)`|`page-across`, `on-the-glass`|
|`hang-mirror`|a point and its twin|`0.25+0.15(45°)+0.30(other slant)+0.15(no tiles)`|line through the halfway point, square-on|`page-across` (hung upright or level)|
|`flip-stick`|2–4 corners|`0.20+0.05corners+0.25slant+0.15(crosses the mirror)`|`r` of each|`stays-parallel`, `one-side-only`, `page-across`|
|`mirror-address`|a, b in −5…5, k in −4…4, `\|a\| ≠ \|b\|`, neither 0, point off the mirror|`0.15+0.15(k≠0)+0.25slant+0.10(a minus)+0.15(name the mirror)`|x = k: (2k − a, b). y = k: (a, 2k − b). y = x + k: (b − k, a + k). y = −x + k: (k − b, k − a)|`wrong-number`, `always-from-home`|
|`one-bounce`|p ≠ q in 1–6 from the mirror, L = 4–12 apart, spot whole, at least 1 from halfway|`0.35+0.15slant+0.20(no tiles)`|`L·p ÷ (p + q)`|`middle-spot`, `on-the-glass`|
|`how-much`|height h, eye e, or glass m; two distances|`0.30+0.15(distance changes)+0.20(where to hang it)`|glass `h/2`, from `e/2` to `(e + h)/2`; seen `2m`|`step-back-more`|
|`twin-truths`|a claim: always, sometimes, never|`0.50+0.20(sometimes)`|`fig.verdict`|`stays-parallel`, `one-side-only`|

Claims: "A stick and its twin point the same way" (sometimes).

**Fair poses:** any turn, any size, never squashed. At least half the mirrors slant, or `page-across` hides. In 1,812 slanted cases that rule never came within a step of the truth.

## 8. Parts of life

- **SHOP:** a person 160 cm tall, eyes at 150, sees all of themselves in 80 cm of glass, hung from 75 to 155 cm.
- **FARM:** two fields 800 m and 200 m from a canal, 1 km apart along it. Least pipe: 1,414 m, with the pump 800 m along from the farther field. Halfway costs 68 m more.
- **GAMES:** carrom, on a board [about 74 cm square](https://en.wikipedia.org/wiki/Carrom).
- **TRAVEL:** AMBULANCE written backwards for the driver in front. **ART:** henna on two palms.

**Misleading.** Real balls and strikers lose speed, so say "nearly". Lake photos are not exact flips: the camera is above the water. Spoons curve. A mirror swaps front and back, not left and right.

## 9. Hints

- **Depth 1.** "Turn the phone until the mirror stands up." → "How far is the glass on this side?" → "Swing the room in your head."
- **Depth 2.** "Is your thread square to the *mirror*, or to the page?" → "Flip each end, then join." → "Which places does this mirror leave alone?"
- **Depth 3–4.** "What is halfway between a point and its twin?" → "Which other length equals this one?" → "If the mirror were a window, which way?"

## 10. Proof of learning

1. **The corner.** Two mirrors stand on the two roads. Torch (6, 4), lamp (4, 1), a cupboard between. "Use *both* mirrors. Where does the light touch?" **(0, 1), then (2, 0).** Aim at the twin's twin, (−4, −1). The other order fails.
2. **The barber's clock.** No numbers on its face. In the mirror it seems to say 3:40. "What time is it?" **8:20.** "When do both look the same?" **12:00 and 6:00.**

**A week later, no picture.** "You stand 2 m from a mirror and step 50 cm closer. How far away is your twin?" (**3 m.**) "A dot at (1, 5) has its twin at (7, 3). Is (3, 1) on the mirror?" (**Yes: it is √20 from both.**)

## 11. For the app

- **Rule Book:** "Go to the mirror square-on, then as far again. To bounce, aim at the twin." Symbols: `AA′ ⟂ mirror`; `(a, b) → (−a, b)`, `(a, −b)`, `(b, a)`.
- **Opening question:** "A cupboard is in the way. How can light still reach the keys?"
- **Search words:** reflection, mirror image, mirror line, flip, y = x, bounce, carrom, light ray, shortest path, pratibimb, paravartan.
- **You can** find anything's twin in any mirror, find the mirror from one pair, and aim a bounce.
- **Before this:** g04 (square corners), g14 (addresses), g01 (straight is shortest).
