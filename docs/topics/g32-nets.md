# g32 Fold it up

"Extract": only an abstract or search extract was read. * = our estimate. Numbers checked by script. A **mat** is a net; a **pinch** joins two of its outer sides.

## 1. What the research says

- **Half can match solids to nets.** Of 174 New Zealand Year 8 pupils, 48.3% got all five right. Common slips: right family, wrong solid ([ARB](https://arbs.nzcer.org.nz/node/4905)). Moderate.
- **Long folding chains cost most.** 99 adults judged whether two marked sides of six flat squares would meet. Three folds took 3.2 s, four 4.8, five 7.2, and errors rose too ([study](https://www.mdpi.com/2624-8611/5/1/2)). Moderate; adults.
- **Good predictors join pictures to facts.** They pick an easy base and know which panels make a corner. The author doubts that folding alone builds strong reasoning ([Wright](https://merga.net.au/wp-content/uploads/DOCS/common/Uploaded%20files/Annual%20Conference%20Proceedings/2016%20Annual%20Conference%20Proceedings/Wright.pdf)). Weak: six pupils.
- **Solids get lost when they lie down.** Of 35 second graders, 80% knew a standing square pyramid, 40% a lying one ([Sarfaty](https://pythagoras.org.za/index.php/pythagoras/article/view/212/325)). Weak.
- **Views stay separate.** Pupils first see a block of cubes as unconnected faces ([Battista and Clements](https://researchconnect.suny.edu/en/publications/students-understanding-of-three-dimensional-rectangular-arrays-of/), extract).
- **Training is hardly tested.** A 2023 review says studies that train mental folding are [lacking](https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2023.1137003/full). We found none on shortest walks over a box.

**So:** bet before every fold; teach one fact that shortens long chains; show solids in every pose. We turned the seed round: learners *cut* first, so every mat is their own.

## 2. The big idea

**A box is a flat sheet whose outer sides have met in pairs, so what is hard to see on the box is plain on the sheet.**

**The "oh!":** everyone's mat looks different, yet every one took exactly seven cuts.

## 3. Wrong ideas

`w, d, h`: box width, depth, height. Letters: the sheet in section 6.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`any-six`|six joined squares always close|2 × 3 block: yes (no)|Fold it: two panels land on one place|
|`needs-four-row`|closes exactly when four stand in a row|staircase, 2-2-2: no (yes)|Fold the staircase|
|`nearest-side`|an outer side meets the nearest outer side of another panel|B's left: F's left (E's right)|Pinch from the inner corners, one at a time|
|`only-seen`|counts what the picture shows|box: 7 corners, 9 edges (8, 12)|Turn it; tap the dashed ones|
|`twice-counted`|adds up every face's sides|cube: 24 edges (12)|One cut makes *two* red sides|
|`front-is-all`|crates = squares in the front photo|2 × 2 × 2 pile: 4 (8)|Walk round the pile|
|`face-then-edge`|best walk made of one face's diagonal, then an edge|brick 19, 9, 9: 30.0 (26.2)|Pull the thread tight|
|`one-opening`|lays out two walls, never compares: `√((w+d)²+h²)`|same brick, lying: 29.4 (26.2)|Open it another way|

`only-seen`: [20% of 12-year-olds](../research/mistakes.md), extract. The rest: guesses.

**First question.** "Which of these close into a box?" Four cards, all turned: the cross, the staircase, a row of four with both flaps on *one* side, the 2 × 3 block. Truth: the first two. `any-six` takes all four; `needs-four-row` the first and third. Then a drawn box: "How many corners?" 8, 7 or 24.

## 4. The signature interaction: Make it lie flat

**Place.** A vegetable market before dawn. An empty carton, taped along every edge. Asha needs a mat for her tomatoes: one piece, one layer.

**On screen (360dp).** Task line, 56dp. Scene, 328 × 300dp: a cube-shaped carton, 150dp edges, `turn 28, lift 24`, hidden edges dashed. Under it, `cut 0`, `still joined 12`, then buttons, 48dp.

1. **Bet.** "How many edges must you cut?" Slider, 1 to 12.
2. **Slit.** Run a finger along an edge. The tape opens behind it, and one black edge becomes **two red lips**. `cut 1, still joined 11`. Lift before 60% and it heals. Start more than 24dp from any edge and the carton turns instead.
3. **It loosens.** A face with three cut edges lifts 20° on its last one. 'Fold' is written there.
4. **Too much.** Cut the fourth and the lid drops off. "Two pieces." That tape goes back.
5. **Too little.** *Press flat* buckles the box. Faces still joined in a ring glow.
6. **Flat.** At the seventh cut, slide a finger down: the mat opens under it (`fold(net, t)`, t from 1 to 0) and the eye climbs above. `7 cuts + 5 folds = 12 edges`.
7. **Pairs.** The mat has 14 red outer sides. Touch one. "Which side was it cut from?" Tap a guess, then slide up: the two lips close. `14 sides = 2 × 7`.
8. **Again, differently.** Another mat, beside the first. Seven again. "Could anyone do it in six?"

First visit: 1–6.

**Without dragging:** tap an edge, then *Cut*; *Turn* ← → ↑ ↓; *Press flat*; *Close*.

**Builder.** Uncut edges link the faces. Two parts: undo. A loop left: a ring. A tree of five: flat. All 384 such trees of a cube lie flat, as 11 shapes. `Solid.unfold(tree)` is private: add a public `opened(folds)`.

**Offer once:** "Got an empty tea box? Open it along its edges, with a grown-up." Real boxes have extra glue flaps.

## 5. Ways in

1. **`cut-flat`, "Make it lie flat".** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–3. First meetings; `twice-counted`. Evidence: [plain objects, clear tasks](../research/pedagogy.md), good; this version, a guess.
2. **`pinch-corner`, "Three make a corner".** On the mat, find an inner corner, where **three panels already meet**. Pinch its two free sides together with two fingers, or tap both. If three panels now meet at the next corner along, pinch again; if not, use another inner corner. This closes all 11 mats. Watch one, finish one, do one. GUIDED, SEE. Depth 2–3. For `nearest-side`. Evidence: one of Wright's pupils learned to trust such threes; weak.
3. **`new-mat`, "One nobody has made".** Draw a finger through six squares of a 48dp grid, or tap them. Bet *close* or *clash*; fold. Clashing panels are hatched. Keep what closes; a turned copy is recognised. Of 35 shapes, 11 close. MAKE, PLAY, PREDICT. Depth 1–2. For `any-six`, `needs-four-row`. Evidence: [ARB](https://arbs.nzcer.org.nz/node/4904) advice only.
4. **`look-full`, "Make it look full".** Lay the phone flat: you look straight down on a crate pile. Stand it up: you see the front (`rememberTilt`, `lift = 90 − pitch`; or a slider). *Walk round* shows the side. Take three photos, then remove crates until one would change. From 2 × 2 × 2, two can go; from 3 × 3 × 3, **twelve** of 27. Tall stacks stay on a diagonal. HANDS, COMPARE, PLAY. Depth 1–3. For `front-is-all`. Evidence: a guess.
5. **`ant-thread`, "Pull it tight".** A thread runs from an ant at a brick's bottom corner to sugar at the far top one. Slide the bead where it crosses the edge; the length prints. Best: 26.2 cm. Bet its shape when both faces lie flat. **Straight!** Open the two walls instead: straight again, but 29.4. "Straight is not enough. Which opening?" STORY, PREDICT, COMPARE. Depth 2–3. For `face-then-edge`, `one-opening`. Evidence: a guess. No g22 needed: the thread measures.
6. **`every-corner`, "Why never six?"** Order four reasons. An uncut corner stays pointed: 3 × 90° is 270°, not 360°. So cuts reach all eight. A closed loop of cuts drops a piece. Cuts in two separate parts leave a ring of faces between, so all are joined. The first cut reaches two corners, each later one just one more: **7**. Six faces need 5 folds. So `edges = (corners − 1) + (faces − 1)`. Square pyramid: 8 = 4 + 4. EXPLAIN, DISCOVER. Depth 3–4. Evidence: [ask "why?" after "always"](../research/pedagogy.md).

## 6. The game: One Gold Line

**Goal.** The evening before Diwali. Paper [sky lanterns](https://en.wikipedia.org/wiki/Kandeel) come on flat sheets (our invention), one piece of gold line on each panel. Folded, the line must run through every panel and back to its start, or the light stops.

**Rules.** Panels cannot move; tap one for a quarter turn, or twist it. Nothing folds while you plan. *Fold it*: light runs along the line. At a break it stops, and both sides glow. Unfold, mend, fold again; only the first fold is evidence.

**Checked sheet.** Every panel has a bend.

```
.  A  .  .
B  C  D  E
F  .  .  .
```

|A|B|C|D|E|F|
|---|---|---|---|---|---|
|up, right|down, left|right, down|up, left|up, right|up, right|

- C–D and B–F touch on paper. A's right meets D's top, C's bottom F's right: first pinches.
- **E's top meets A's top** (second pinch). **B's left meets E's right** (third).
- One line: A, D, C, F, B, E, A.

The trap: turn B to right and down, C to down and left, D to up and right, E to up and left. Every end still meets, but in two small rings: A-D-E and B-C-F. Half the lantern stays dark.

**Making sheets.** Draw a closed line through the faces of the *folded* cube, open it, then turn every panel at random (not onto a win). So a win always exists. Count wins by trying all turnings, at most 4,096.

**Growth.** (1) Line through three or four panels, the rest plain; mats with a row of four: 138 sheets. (2) Five panels: 144. (3) All six: 96. (4) Any mat, keeping the 112 sheets where matching touching sides and first pinches wins half the time or less. (5) One panel too many: tear it off first. 24 seven-square sheets have just one right tear (untested). (6) Print one for a friend. Turn and flip every sheet: eight poses.

**Why guessing fails.** Random turning wins about 2% at level 1, then 0.4%, 0.3%, 0.3%. On the sheet above, 4 of 4,096 win. Matching only sides that touch on paper leaves 1 chance in 32; adding first pinches, 1 in 4. One search found no game like it.

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is `look.tilt`. Difficulties are guesses. `step`: pinches from an inner corner, 1–4.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`closes-up` (1–2)|35 six-square shapes|`.20+.25(closes without a row of four)+.30(fails, yet no 2×2 block or row of five)+.10tilt`|`Solid.isNet(cells)`|`any-six`, `needs-four-row`|
|`who-meets` (2–3)|11 mats, one red side; or "which panel lands opposite?"|`.20+.15(step−1)+.10tilt`; opposite: `.15+.25(not in one row)`|`roll(cells)`: same two faces; opposite faces|`nearest-side` (step 2 or more)|
|`count-parts` (1–2)|prism or pyramid, n 3–8; faces, edges or corners|`.10+.03(n−3)+.10(edges)+.10(no picture)+.10tilt`|prism `n+2, 3n, 2n`; pyramid `n+1, 2n, n+1`|`only-seen`, `twice-counted`|
|`cuts-folds` (3)|same solids; cuts, folds, or outer sides of the mat|`.40+.03(n−3)+.10(outer sides)+.10(no picture)`|`corners−1`; `faces−1`; `2(corners−1)`|`only-seen`|
|`pile-photos` (1–3)|2–3 by 2–3 stacks, 0–3 high; pick a photo, or fewest or most crates for three photos|`.15+.10(side)+.30(fewest or most)+.10(empty place)`|tallest in each line; most: sum of `min(front, side)`; fewest: search, at most 19,683|`front-is-all`|
|`tight-walk` (3)|corner to far corner, `a ≤ b ≤ c`, 2–12; or any two points|`.45+.10(numbers only)+.20(not corners)`|`√((a+b)²+c²)`; else `shortestWalk`|`face-then-edge`, `one-opening`|

The game reports `who-meets`. In `tight-walk`, keep boxes where `face-then-edge` is at least 5% longer: 262 of 286. If `h` is longest, `one-opening` is right by luck: never evidence. Before g22, compare drawn threads. Tidy boxes: 2, 4, 8 → 10; 4, 5, 12 → 15. `nearest-side` is right for 68 of the 154 outer sides, always at step 1.

**Fair poses.** Turn and flip every mat. Lay prisms on a side; stand pyramids on their tips. Dash hidden edges.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|BUILD|[Indian standard brick](https://law.resource.org/pub/in/bis/S03/is.1077.1992.pdf) (extract)|19 × 9 × 9 cm|
|GAMES|[die](https://en.wikipedia.org/wiki/Dice): opposite faces add to 7|16 mm|
|SHOP|carton|40–60 × 25–40 × 30–40 cm*|
|ART|cube lantern|20–30 cm*|

**Misleading.** Real cartons have overlapping flaps and squash flat in *two* layers. Real photos shrink far things; ours do not. A ball's skin never lies flat.

## 9. Hints

- **Depth 1.** "Which panel would you stand it on?" → "Fold up only its neighbours. Which place is still empty?" → "Do two panels want the same place?"
- **Depth 2.** "Find a corner where three panels already meet." → "Which two sides are free there?" → "They have met. What is next to them now?"
- **Depth 3–4.** "Which faces does the walk cross? Lay just those flat." → "Is there another pair of faces?" → "How many corners has your cut reached so far?"

## 10. Proof of learning

1. **The tray (depth 3).** "A cube box with *no lid* is taped along its other edges. How many cuts make it one flat piece?" Five panels need 4 folds. Eight taped edges, less 4: **4 cuts.** "Always seven" fails. Reports `cuts-folds`.
2. **The ribbon (depth 3).** "A post is 24 cm round. A ribbon goes round once while climbing 32 cm. Draw it on the post's cover, laid flat. How long, at least?" **A straight slanted line, 40 cm.** No length before g22. Reports `tight-walk`.

**A week later, words only.** "Ravi cut seven edges of a closed box, but it fell into two pieces. How?" (**His cuts closed a loop.** Say four took the lid off; three went round the floor, and the walls still stand in a ring.) "Can two crate piles match in all three photos, yet hold different numbers?" (**Yes.**)

## 11. For the app

- **Rule Book: "Open it out".** "Cut a box along its edges and it lies flat: a 'net'. Each cut edge becomes two outer sides, and they meet again when you fold. Where three square panels meet, the corner is ready to close. The shortest walk is a straight line on the right net: compare openings." `edges = cuts + folds`; `cuts = corners − 1`; `folds = faces − 1`.
- **Opening question:** "An ant sits at the bottom corner of a brick. Sugar lies at the far top corner. Which way is shortest?" Three threads to choose from.
- **Words people type:** net of cube, cuboid, box, faces edges vertices, 3D shapes, prism, pyramid, front view, top view, side view, unfold, dice, ghan, ghanabh, shortest path on box.
- **You can** say what a flat sheet folds into, and find the shortest way over a box.
