# g38 When the rules bend

"Extract": we read only an abstract or search summary. Our numbers were checked by script.

## 1. What the research says

- **People can judge straight on a ball, until the screen looks straighter.** On pictured balls, 48 children (6–8) chose the shorter path 70% of the time when both looked bent, 22% when the longer looked straight. Adults: 96%, 76% ([Huey](https://hollyhuey.github.io/assets/studies/HueyJordan_etal_2023.pdf)). Moderate.
- **Flat habits leak.** Amazonian adults without geometry lessons got 93% on flat questions, 72% on ball ones ([Izard](https://pmc.ncbi.nlm.nih.gov/articles/PMC3116380), extract). Moderate, small.
- **Learners find the big fact themselves.** Three classes (75 pupils, about 16) worked out that straight paths on a ball always cross. But they kept map and globe apart, and disliked two right answers ([Van den Brink](https://flm-journal.org/Articles/711369616226CF83096E16826F384F.pdf)). Weak: no comparison.
- **Clashes are the hard part.** 28 third graders averaged 77% after seven lessons on plane and ball. Clashing items went worse; "What makes a circle a circle?" was hardest ([Bagota](https://ojs.elte.hu/gyermekneveles/article/download/9031/7672/21945)). Weak: no comparison.
- **In street cities, people take the zigzag for the line.** It only *measures* the distance ([Damcke](https://sites.science.oregonstate.edu/~tevian/OMLI/Using.pdf)). Weak: a course report.
- **Comparing cases helps:** 57 experiments, d = 0.60, most when the principle comes *after* ([Alfieri](https://files.eric.ed.gov/fulltext/ED528947.pdf)). Strong (conference report); other topics.

We found no trial on a phone.

**So:** walk it, never judge a still picture; do the same thing on two grounds; name the rule last. The seed's globe became a small moon.

## 2. The big idea

**A fact stands only while the rule under it stands: a ball changes what 'straight' does, a city changes 'how far', and some facts fall while others never notice.**

The "oh!": two people start side by side. Nobody turns. They bump.

## 3. Wrong ideas

The small moon is 400 m round: 100 m is a quarter. `a`, `b`: blocks across, up. `g`: gap.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`always-180`|total → 180; third → 180 − the other two|three 100 m sides: 180 (270)|Pull it: three corners, home|
|`stay-apart`|gap after any walk → `g`|100 m apart, 100 m on: 100 (0)|They bump|
|`flat-walk`|walk on the ball → its distance on paper|100, square right, 100: 141 from home (100)|Pull both grounds at once|
|`row-is-straight`|straight on from a row at height `h` → stays at `h`|facing east at 60° up, 100 m: still 60° (0°)|Pull straight: she leaves the row|
|`size-free`|total → same at any size|sides 50, not 100: 270 (197)|Shrink it|
|`crow-flies`|`a + b → √(a² + b²)`|3 and 4: 5 (7)|Walk it|
|`round-ring`|"r away" → crossings whose straight distance rounds to r|r = 5: takes (3, 4), refuses (2, 3)|Count the streets|
|`all-falls`|any fact, new ground → falls|"a detour is never shorter": falls (stands)|Try to break it|

Rows 1–4 and 7 lean on section 1. The rest are guesses.

**First questions.** "On this moon, Asha and Dev stand 100 m apart on a straight road. Both walk off square to it, same side, same speed, never turning. How far apart 100 m later?" Truth 0; `stay-apart` 100. "The corners of their triangle?" 270; `always-180` 180. "City: 3 across, 4 up?" 7; `crow-flies` 5. "On the moon, can a detour be shorter?" No; `all-falls` yes.

## 4. The signature interaction: Pull the ground under her

**On screen (360 × 600dp).** Task line, 56dp. Night sky, 328 × 264dp; a cratered moon, 224dp wide. A rover, 48dp, stays at its middle. Below: a flat practice yard, 328 × 152dp; buttons, 48dp.

**The finger.** Drag, and the ground follows 1:1, like a map. The rover leaves wet paint. A quarter of the moon is 176dp. The first 12dp set her heading, to 15°; then only distance along it counts, so she cannot drift. A new direction is a corner; its mark prints. A straight pull *is* a straight line.

1. **Yard first.** It fills the sky. "100 m, square corner right, 100, square right, 100." Bet: how far from home? Pull down, left, up. Three sides of a square: 100 m. The yard shrinks below.
2. **Same three pulls, on the moon.** Bet. Pull. Her own flag rolls up under her. `90° + 90° + 90° = 270°`. "You never turned on a side."
3. **Why?** Two rovers on one road, 50 m apart. Pull once: neither turns. Yard: 50, 50, 50. Moon: 50, 35 (half-way), **bump**. The gap became the top corner: 50 m is 45° round. `90° + 90° + 45°`. Slide them: "Make the total 216°." (40 m.)
4. **Shrink it.** Equal sides of 100, 50, 25, 10 m: 270°, 197°, 184°, 180.6°. "So paper rules work on floors."
5. **Name it (depth 3–4).** Extra = the triangle's share of the ball × 720°. On flat ground, straight paths square to one road never meet; g08's 180° stands on that. Here they always meet.

First visit: 1–3. **Without dragging:** `Forward 10`, `Forward 100`, `Turn 15°`, `Square`.

**Builder.** Use unit vectors; roll with `spin(V3…)`. Distance `atan2(|a×b|, a·b)`. `Figure` and `Reasoner` know only flat ground: never ask them. Dash far-side paint. Magnet: 6dp at quarters. `stage.pose()` turns yard and streets; turn the moon at random.

## 5. Ways in

1. **`pull-ground`, "Pull the ground under her".** Section 4. HANDS, PREDICT, DISCOVER. Depth 1–3. Evidence: Huey, Van den Brink; the rolling, a guess.
2. **`four-streets`, "Everywhere four streets away".** A town, blocks of 32dp. *Draw* the shape you expect (`SketchPad`). Then trace four-block walks from the well (or arrow keys); each end plants a flag. The 16 flags make a square on its corner. "Is it a circle?" By g25's words, yes. MAKE, DISCOVER. Depth 1–2. For `round-ring`, `crow-flies`. Only 'how far' changes here. Evidence: Bagota's hardest question.
3. **`arm-swing`, "You never twisted your wrist".** Your hand moves on a ball round your shoulder. Read first, hold tight, stand clear. Right arm down, phone in the palm, screen to the front. Bet where it will face. Raise the arm sideways to level, swing it to the front, lower it. The screen now faces your leg: turned 90°, by a path with three square corners. The turn depends only on the [share of the ball enclosed](https://shoulderarthritis.blogspot.com/2012/11/on-hypotheses-that-determine.html) (extract). The gravity sensor cannot feel a level swing, so *ask* which way it faces. Or drag a drawn figure's arm. HANDS, PREDICT, SEE. Depth 1–3. As teaching: unverified.
4. **`thread-map`, "Why does the plane start north?"** Delhi to San Francisco. Draw the shortest way on a flat map. Pull a thread tight on the globe. Swap them. Map-straight 15,000 km; thread 12,400, starting 16° from north. STORY, COMPARE. Depth 1–2. For `row-is-straight`. Evidence: Van den Brink's pupils met this clash; "shortest" stayed weak.
5. **`pack-rules`, "Which pages can you take?"** Take a page from your own Rule Book. Does it stand on the moon? In town? Try to break it with one drawing. What do the fallen pages *share*? COMPARE, PLAY. Depth 2–3. For `all-falls`. Evidence: Alfieri (seeking what is shared worked best).
6. **`one-brick`, "One brick pulled out".** g08's proof as a wall. Bottom brick: "through the top, draw a straight line that never meets the base". On the moon every try crosses it, twice. Pull that brick: 'alternate corners' and '180°' drop; 'opposite corners equal' stays. With Euclid's other rules, 180° and the parallel rule [say the same thing](https://en.wikipedia.org/wiki/Sum_of_angles_of_a_triangle). EXPLAIN, GUIDED. Depth 3–4. A ball breaks other rules too (its lines come back). Where *only* this one changes, corners total under 180°. Effect: a guess.

## 6. The game: One Order, Two Rovers

**Goal.** One rover is in a city, one on the small moon. One radio order must bring *both* to their crates.

**Rules.** The battery holds 2–6 moves. Each move is *forward*, *right then forward*, or *left then forward*, one block of 100 m. City: 156 × 200dp, from above, zoomed to fit. Moon, the same: a glass ball with six posts, a quarter apart. Both begin facing up. Set the tiles, then *Send*. No preview.

**Checked board.** Five moves. City crate: three streets right. Moon crate: under her own start post.

- Nine orders bring the city rover there. On the moon those nine end at all six posts. Only one ends at home: **forward; right, forward; forward; forward; right, forward.**
- City: (0,1), (1,1), (2,1), (3,1), (3,0). Moon: top, right, bottom, left, home. Three quarters on is one quarter back.
- Trap: *forward, right, right* gets the moon rover home, but the city one only one street over.

**Making boards.** Run a random order; put the crates where the rovers stop, so every board can be won. Keep it if no shorter order works and at most two of this length do: at most 33 tries in 400 boards a level. Boards for 3, 4, 5, 6 moves: 25, 61, 101, 83. Spare: the one above.

**Growth.** (1) Moon only, 2–3 moves. (2) Both, three moves. (3) Four. (4) As above. (5) The battery is blank: load the *smallest* that serves both. (6) Hide two crates for Ella; the phone finds the shortest order, or none within seven.

**After a miss.** Both trails stay; each rover says how far her crate is, on her ground. Change a tile; send again. Only the first send is evidence (`walk-home`).

**Why guessing fails.** Random orders win 4% at three moves, 0.7% at five, 0.2% at six. Solving only the city wins 29% at five.

## 7. Problem families

A bracket is 1 if true. Difficulties: guesses.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`walk-home` (2)|1–4 legs of 100 m, square turns; moon, streets or yard (whole answers)|`.15+.1(legs−1)+.15(moon)`|moon 0, 100 or 200 by vectors; streets `a+b`; yard `√(a²+b²)`|`flat-walk`, `crow-flies`|
|`apart-later` (2)|gap g 20–150; s 25–300, by 25|`.2+.15(s not 100s)+.1(s>100)`|s = 100, 300: 0; 200: g; else "less"|`stay-apart`|
|`peel-total` (2–3)|two square corners on a road; gap 10°–150° of a ball L m round, L 360 or 720; ask total, top, or gap|`.25+.15(back)+.1(L=720)`|`180 + 360g/L`|`always-180`|
|`cover-ball` (3)|n equal three-cornered patches: 4, 8, 12, 20, 24, 48, 120; ask total or n|`.45+.15(ask n)`|`180 + 720/n`; `720/(total−180)`|`always-180`, `size-free`|
|`leave-row` (2–3)|row 30, 45 or 60° up, facing east; straight on 100, 200 or 400 m|`.35+.15(200)`|0°, −h, h|`row-is-straight`|
|`street-far` (1–2)|a, b 1–9; blocks w, h of 50–200 m, or 1|`.1+.15(w≠h)+.15(find b)`|`aw + bh`|`crow-flies`|
|`street-ring` (2)|r 2–6; five crossings with a near-round trap; or how many|`.2+.05(r−2)+.15(count)`|across + up = r; `4r`|`round-ring`|
|`stands-or-falls` (3)|9 facts × moon or streets|`.4+.1(streets)+.1(words only)`|table below|`all-falls`, `always-180`|

|Flat fact|Ball|Streets|
|---|---|---|
|corners total 180°|falls: always more|stands|
|two lines square to one road never meet|falls|stands|
|a detour is never shorter|stands|stands|
|two equal sides give two equal corners|stands|falls: (0,0), (4,0), (2,2), all 4 apart|
|opposite corners at a crossing are equal|stands|stands|
|`a² + b² = c²` at a square corner|falls|falls|
|only one shortest way|falls, for exactly opposite spots|falls|
|places equally far from two spots make one line|stands|falls: (0,0), (2,2) gives whole patches|
|same corners, any size|falls|stands|

Nine stand, nine fall. Totals and detours checked on 100,000 ball triangles.

**Fair poses.** Streets and yard at any tilt: tilted 45°, the ring looks like a level square. Moon triangles from any side, free to roll. Never call a street zigzag 'the line'.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|TRAVEL|Delhi–San Francisco|[12,351 km](https://www.airmilescalculator.com/distance/del-to-sfo/) (extract)|
|BUILD|a Chandigarh sector, [800 × 1,200 m](https://iol.co.za/travel/2011-11-03-indias-modernist-marvel/) (extract)|corner to corner: 2.0 km by road, 1.44 by air|
|COOKING|an orange, three square cuts through its middle|8 peels, all corners square|
|PHONE|TV remote, letters in rows of six|A to P: 3 across, 2 down, 5 presses|
|FARM|field with three 1 km sides|0.0000006° over 180: paper is safe|

**Misleading.** Map rows are called 'parallels': they never meet, but are not straight. Real flights bend for wind. A can looks bent, yet unrolls flat: paper rules hold on it.

## 9. Hints

- **Depth 1.** "Which way is she facing now?" → "Pull once. Where is she?" → "How much of the way round was that?"
- **Depth 2.** "Which ground is this?" → "What does 'far' mean here?" → "How many quarters has she walked?"
- **Depth 3–4.** "What does this fact rest on?" → "Can you do that step on this ground?" → "Try one very big case."

## 10. Proof of learning

No rolling, no trails.

1. **A third ground (depth 3; empty squares).** "Here one step goes to any of the eight squares round you. How many steps to a square 3 across, 4 up? Mark every square exactly 2 steps away. Can a detour be shorter?" **4.** **16 squares, the edge of a 5 × 5 block. No.** Reports `street-ring`.
2. **The blown-up box (depth 3; words).** "A rubber cube is blown up into a ball. Its six faces become six equal patches. What is each corner of a patch? All four? Cut a patch corner to corner: a half's three?" **120°** (three fill 360); **480°**, not 360; **240°** (60 + 60 + 120). Reports `cover-ball`.

**A week later, words only.** "Two ships cross the equator 1,000 km apart, both going due north. How far apart at the Pole? Can their triangle's corners make 180°?" **0; no** (about 189°). "In a street city, a shop is 3 across, 4 up. How far?" **7.**

## 11. For the app

- **Rule Book: "Know the ground."** "On a ball, straight paths square to one road meet, so three corners pass 180°. In a street city, far is across plus up, so a circle has corners. A detour is never shorter." `ball: total = 180° + 720° × share`; `streets: far = across + up`.
- **Opening question:** "Two friends start side by side and walk straight ahead. Neither ever turns. How could they bump into each other?"
- **Words people type:** non-Euclidean, sphere, globe, great circle, spherical triangle, more than 180, shortest route, latitude, taxicab, city block, parallel postulate, gola, prithvi, akshansh.
- **You can** say which facts still hold when the ground changes, and test one yourself.
