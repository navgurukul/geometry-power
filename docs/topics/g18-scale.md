# g18 Bigger, same shape

"Extract": only a search extract was read. * = our estimate. Addresses come from g14. Area growth belongs to g35.

## 1. What the research says

- **Hard numbers wake up adding.** About 150 pupils aged 11–14 enlarged an L. With ×4, 75% were right; with ×2⅝, 36%, and 22% simply added ([Küchemann](https://bsrlm.org.uk/wp-content/uploads/2019/02/BSRLM-CP-38-3-09.pdf)). Moderate. He notes that an L with the same amount added *still looks like an L*.
- **Pieces that stop fitting expose it** (same paper). Weak; a [trial in 109 schools](https://educationendowmentfoundation.org.uk/projects-and-evaluation/projects/increasing-competence-and-confidence-in-algebra-and-multiplicative-structur) of those lessons found no overall gain (extract).
- **Eyes notice spoiled shapes.** In [21 interviews](https://scholarworks.wmich.edu/dissertations/760), pupils used distortion to check their own numbers (abstract). Weak.
- **Hands can find "times".** [Eight children](https://escholarship.org/uc/item/2hk6z9qs) moved two bars, one to stay half as tall. One said that the gap grows as you go up. Weak.
- **The centre gets lost.** People [count from the shape](https://www.thenational.academy/teachers/programmes/maths-secondary-ks4-higher/units/further-transformations/lessons/checking-and-securing-understanding-of-enlargement-with-positive-integer-scale-factors), and exam candidates [leave the centre out](https://www.cambridgeassessment.org.uk/Images/466316-common-errors-in-mathematics.pdf). Weak.
- **Map scales:** [66% of eighth graders](https://elvis1.bc.edu/timss1995i/TIMSSPDF/BMathCh3.pdf) read one correctly in 1995. Strong, but old.

No trial of teaching with zoom found. **So:** ×1½ early; added copies must *look* wrong; ask which spot stayed.

**Seed replaced.** A lamp's centre hides behind the cloth, and g19 owns shadows. Rubber-band tracing is [a known class activity](https://connectedmath.msu.edu/teacher-guide/stretching-and-shrinking.aspx) (extract).

## 2. The big idea

**One spot stays still; every other spot goes the same number of *times* as far from it.**

**The "oh!":** the lamp went from 3 to 6. The horn was at 5, so it goes to 8? It runs past 8, to 10. *Force* it to 8, and the straight pole bends.

## 3. Wrong ideas

Nail C (1, 1), spot P (3, 2), ×3: truth (7, 4). Lengths: 4 becomes 6, so 10 becomes 15.

|id|Wrong rule|Its answer (truth)|What breaks it|
|---|---|---|---|
|`add-same`|`b + (a′ − a)`|12 (15)|Force it: poles bend|
|`one-way-only`|`(C.x + k(P.x − C.x), P.y)`|(7, 2)|The face goes wide|
|`count-from-shape`|`P + k(P − C)`; lengths `a + ka`|(9, 5)|×1 should change nothing; this moves it|
|`home-is-nail`|`kP`, wherever C is|(9, 6)|Try it on the nail: the nail moves|
|`press-is-middle`|pressed spot jumps mid-screen: `M + k(P − C)`|with M (6, 6): (12, 9)|Press near an edge. It stays there|
|`corners-grow`|`k × angle`|35° gives 105° (35°)|Slide the small corner into the big one|
|`scale-backwards`|`b ÷ k`|12 ×½ gives 24 (6)|The "smaller" copy won't fit its box|
|`zooms-add`|`k₁ + k₂`|×2 then ×3 gives ×5 (×6)|Do both; count marks|

Rows 1, 3: section 1. Row 4: a [lesson site](https://www.albert.io/blog/dilations-lesson-plan-geometry/). Row 6: a [test bank](https://arbs.nzcer.org.nz/resources/transformation-properties), no count given. The rest: unverified guesses.

**First question:** "Nail at (1, 1). Everything goes 3 times as far. Where does the spot at (3, 2) land?" Truth and rows 2–4 give four places. Then: "4 became 6. What does 10 become?" 15; adding, 12; backwards, 6⅔.

## 4. The signature interaction: Which spot never moved?

**On screen (360 × 600dp).** Task line 56dp. A photo of a painted truck, 328 × 328dp: lamp, horn, bird, straight pole, square window. Plate 48dp. Buttons 48dp. One mark is 16dp. The nail sits 104dp from the left, 128dp from the bottom. The lamp is 3 marks below it; the horn 5, up and right. Both fit at ×2. `stage.pose()` tilts only the truck.

1. **Open it.** "Open the photo with two fingers." It grows. "Which spot never moved?" Tap one. Every spot trails a thread; all run back to one place. A nail drops in.
2. **Chalk first.** The photo shrinks back. "The lamp will go from 3 to 6. Chalk where the horn will go." Slide it along the thread.
3. **Pull the lamp.** One finger carries the lamp outward; the whole picture follows. Marks count up on both threads. The horn passes the chalk at 8, stops at 10. The plate fills: `6÷3=2`, `10÷5=2`, `×2`. "How many *times* as far?" is all the ratio needed.
4. **Force it.** *Add 3 to every spot.* A hole opens round the nail. The pole, 2 marks away and 8 long, bulges 27dp. Only lines through the nail stay straight. (If they chalked 10: "Ravi chalked 8.")
5. **Come back.** Pull the lamp in, 6 to 3: `3÷6=½`. To 4: `4÷6=⅔`. 'Scale factor' arrives.
6. **Move the nail.** A pale ×2 copy stays. Move the nail, pull ×2 again: the two fit. "The number says how big. The nail says where." Tap a corner and its twin: the same.

**Without dragging:** tap a spot and *Open*; − and + move the lamp or chalk one mark.

**Build.** `Move.grow(C, k)`. Two fingers: k = gap now ÷ gap at first; nail midway between the first touches; ignore sliding and turning. The lamp runs from mark 1 to 7, a magnet at each. For *Add*, cut sides into 24 pieces; move each point 3 marks straight away from the nail.

## 5. Ways in

1. **`still-spot` "Which spot never moved?"** HANDS, PREDICT, DISCOVER. Depth 1–3. Section 4. For `add-same`, and people who try first. Evidence: the eight children, weak.
2. **`four-tailors` "Four tailors, one quilt"** MAKE, COMPARE. Depth 2. A 10 by 10 block: a strip 4×10 beside pieces 6×2, 6×3, 6×5. "The side of 4 must become 6." See one piece at a time; set its new sides. Then sew. Adding 2 gives 12 on the left, `4+5+7=16` on the right: the cloth puckers. ×1½ gives 15 and `3+4½+7½=15`. For `add-same` seen twice. Evidence: Küchemann, weak.
3. **`thread-road` "The road didn't grow"** STORY, HANDS, GUIDED. Depth 2–3. Trace a winding road (or tap its bends); a thread follows. Pull it straight beside the map's 5 km bar: 4 bars, 20 km. A ruler *on the glass* says 4 marks; a note says "1 mark is 5 km". Zoom ×1½. Now 6 marks, 30 km? The bar grew too: still 4 bars. Mend the note: 3⅓ km. Ella measures one road, you finish one, then go alone. For `scale-backwards`. Unverified.
4. **`lean-back` "Make her face look right"** SEE, PLAY. Depth 1–2. A face is drawn 1½ times too tall. Lean the top of the phone away until she looks right. Tap upright, tap leaned; subtract the two `pitch` values. Leaning 37°, 48° or 60° hides ×1¼, ×1½ or ×2. Then mend the *drawing*: height ×⅔, width ×1½ (both true), or width + 2 cm (no). No sensor: a slider leans a drawn phone. Road letters [are painted long](https://topslab.wisc.edu/research/tse/elongated-pavement-markings) too. For quick eyes; `one-way-only`. Evidence: the 21 interviews; leaning is a guess. Allow wide slack.
5. **`nine-tiles` "Why don't the sides bend?"** EXPLAIN, GUIDED. Depth 3–4, after g05. Nail C and side AB make a triangle. For ×2, four copies fill the big one. For ×3, lay nine: rows of 1, 3 and 5. The far side is three copies of AB in a straight row, so `A′B′=3AB`. Its corners match, so `A′B′∥AB`. Ella lays one row, you the rest; then do ×4 alone. "And ×1½?" Use half-size tiles: 2 along AB, 3 along A′B′. Evidence: [fading fitted to the learner](https://link.springer.com/doi/10.1007/s11251-009-9107-8) (extract).

## 6. The game: Only Us in the Picture

**Goal.** Send Nani a fair photo with all the family and no strangers. The crop tool is broken: you can only zoom, then save.

**Rules.** The photo is a 324dp square before a dotted cloth, dots 27dp apart: 12 × 12 steps, corner (0, 0). Heads are 22dp. Family wear a striped scarf; strangers wear hats. Choose **one zoom card** (×1½, ×2, ×3) and **one dot to press**. Arrows nudge the pin. No preview. Family heads must be whole; no part of a stranger may show.

**Checked board.** Family (7, 8), (11, 3), (10, 8), (7, 5). Strangers (5, 5), (6, 10), (9, 9), (11, 1), (8, 10), (9, 2).

- What stays is a square of the old photo, `12÷k` wide: 8, 6 or 4.
- The family stands from 3 to 8 up, so 4 is too short. Strangers at (9, 2) and (9, 9) are just below and above, so 8 is too tall. **×2.**
- The square must run from 2½ to 8½ up. Pressing at height h makes it start at `h÷2`, so press **5** up.
- Across, it must start between 5.4 and 6: press **11 or 12**.
- Check (12, 5): family land on (2, 11), (10, 1), (8, 11), (2, 5). The nearest strangers land on (6, 13), (6, −1) and (−2, 5): out.
- Of 507 choices, only these two work. Pressing the family's middle, (9, 6), pushes one of them off the edge and leaves half a stranger at the top.

**Making boards.** Pick a card and a dot. Put 4 family heads inside its square, 6 strangers just outside. Keep it if one card alone works, from at most 4 dots, and pressing the family's middle fails. Built from its answer, it is always solvable. The slowest of 1,200 took 1,460 picks; stop at 3,000 and use this board.

**Growth.** (1) The card is given; pressing a head shows its thread. (2) Choose the card. (3) No threads. (4) Draw the square to keep, then find the dot: threads through matching corners meet there. (5) The ×3 card is lost: press twice, ×1½ and ×2. (6) An aunt stands past the edge: zoom out ×½ first.

**After a miss** the photo shrinks back; threads stay. "Who left, and which way?"

**Why guessing fails.** A random card and dot win under 1% of the time. Pressing the middle of the *right* square won none of the 1,200: the dot must sit in the small square just where it sits in the big one. A quick search found none like it; [one puzzle](https://olli-games.itch.io/setcenter) walks by scaling.

## 7. Problem families

A bracket is 1 if true, else 0. `tilt` is `look.tilt`.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`grow-spot`|C, P in 0…12, different both ways; k from ½, 1½, 2, 3|`0.15+0.20(C not home)+0.20(k not whole)+0.10(no grid)`|`C + k(P − C)`|`count-from-shape`, `home-is-nail`, `one-way-only`|
|`other-side`|a≠b, 2–12; k from ½, ⅔, ¾, 1½, 2, 2½, 3; a′, b′ whole or half|`0.15+0.25(k not whole)+0.15(k<1)+0.15(copy turned)`|`b·a′ ÷ a`|`add-same`, `scale-backwards`, `one-way-only` (says b)|
|`name-number`|a, a′ as above|`0.15+0.20(k not whole)+0.25(k<1)+0.10(copy turned)`|`a′ ÷ a`|`add-same` (a′ − a), `count-from-shape` (k − 1), `scale-backwards`|
|`find-nail`|both drawn, not turned|`0.35+0.15(k<1)+0.15(nail off both)+0.15(overlap)`|`carry(…).centre`|`home-is-nail`, `press-is-middle` (says the middle)|
|`same-or-spoilt`|true, one way, border added, or one corner moved|`0.20+0.25(border)+0.15(small change)+0.15tilt`|`carry(…, mayGrow = true)` finds a move|`add-same`, `one-way-only`|
|`map-way`|1 cm is 1, 2, 5, 10 or 25 km; thread 2–12 cm; either way|`0.20+0.20(from km to cm)+0.20(written 1:n)+0.15(zoomed)`|`cm × s` or `km ÷ s`|`scale-backwards`|
|`two-zooms`|k₁, k₂ from ½, 1½, 2, 3; or "undo it"|`0.30+0.20(one below 1)+0.15(not whole)+0.10(undo)`|`k₁k₂`, or `1 ÷ k`|`zooms-add`|
|`what-keeps`|a claim, k ≠ 1|`0.30+0.20(sometimes)+0.15(no picture)`|below|`corners-grow`|

`what-keeps`: corners stay, always. Each side is parallel to its twin or in line with it, always. Exactly one spot stays still, always. Lengths stay, never. The still spot is inside the shape, sometimes.

**Fair poses.** Any tilt and size; squash only spoilt copies. A border round a **square** is a true copy, so let `carry` decide. Compare numbers with `Exact.same`. Eye-placed spots use `slack(LENGTH)`; spoilt copies differ by over `gap(LENGTH)`.

## 8. Parts of life

**BUILD:** plan at 1:100, 4 m room is 4 cm*. **TRAVEL:** [Survey of India sheet](https://surveyofindia.gov.in/documents/soichapter-vi.pdf), 1:50,000, 2 cm is 1 km. **PHONE:** photo, ×1 to ×5*. **SHOP:** A4 to A3 copy, about 141%. **GAMES:** toy car, 1:64, 4.5 m becomes 7 cm*. **ART:** 20 cm sketch to 3 m wall, ×15*. **SCIENCE:** onion cell, 0.25 mm at ×40, 10 mm*.

**Misleading.** MONEY: [₹100, ₹200 and ₹500 notes](https://en.wikipedia.org/wiki/Mahatma_Gandhi_New_Series) are 142, 146 and 150 mm long but all 66 mm tall. NATURE: a baby is not a small adult*. COOKING: a pan twice as wide holds far more than twice. Say "twice as long".

## 9. Hints

- **Depth 1.** "Which spot stayed still?" → "Follow one thread. How far was it, and how far now?" → "Is this one longer all over, or only one way?"
- **Depth 2.** "Look at the pair you know. How many *times* as long?" → "Do the same to the next side." → "Would the copy still fit together?"
- **Depth 3–4.** "Start counting at the nail, not at the shape." → "How far across and how far up is it from the nail?" → "What must be true of the threads through two pairs of twins?"

## 10. Proof of learning

No threads. Checked by script.

1. **The copier.** Set to 80%, it made a poster too small. "Only the small one is left. What setting brings back full size?" **125%**: `0.8×1.25=1`. Reports `two-zooms`.
2. **A map on the map.** A big map is 12 squares wide. A small copy, one third the size, lies on it, sides lined up, bottom left corner at (3, 2). "Does any place lie exactly on itself? Tap it." **Yes, one: (4½, 3).** On the small map it is 1½ across, 1 up. Reports `find-nail`.

**A week later:** "A photo is 10 by 15 cm. A wooden border, 2 cm wide, goes all round. Is the outside the same shape as the photo?" (**No.** 14 by 19; ×1.4 would need 14 by 21.) "For which photos would it be yes?" (**Squares only.**)

## 11. For the app

- **Rule Book:** "Choose a spot that stays still and a number. Every other spot goes that many times as far from it, along the same line. Lengths are multiplied; corners stay. Below 1 makes it smaller." Symbols: `k=new÷old`, `CP′=k×CP`. Picture: the learner's own threads.
- **Opening question:** "You open a photo with two fingers. Which spot in it hasn't moved?"
- **Search words:** zoom, enlarge, enlargement, bigger, smaller, shrink, resize, stretch, scale factor, dilation, ratio, proportion, map scale, plan, blueprint, model, photocopy.
- **You can** make any drawing bigger or smaller without spoiling its shape, and read true distances from a map.
