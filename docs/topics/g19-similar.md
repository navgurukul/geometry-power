# g19 Same shape, different size

"Extract": only a search extract was read. * = our estimate.

## 1. What the research says

- **People add when they build, yet see the fault once it is built.** Of 109 US students, 42 added on enlargement tasks before a unit, 10 after, software or not. Extending two sides of a triangle, 8 of 11 pairs in one class added equal pieces; others felt too sure to measure ([Chazan](https://files.eric.ed.gov/fulltext/ED295822.pdf)). Moderate. A 1976 English survey it reprints: 25–51% added, ages 13–15. Strong, but old.
- **Turning and flipping hides the match.** There, 70% noticed similar triangles facing the same way, 49% when turned and flipped. Right matching fell from 68% to 44% if a flip was needed. Moderate: 108 students.
- **Adults expect the far corner to grow with the triangle.** When the other two move apart, 407 US adults did no better than guessing, leaning to "bigger" ([Hart](https://www.nature.com/articles/s41598-018-30314-y)). Strong for the error; it tests no teaching.
- **The rule is learned; using it is not.** One South African province scored 42% on the bookwork, 17–19% on its use ([markers, 2025](https://ecexams.co.za/2025_Assessment_Instructions/ChiefMarkersReps/Maths%20Paper%202.pdf)). Nationally, some never showed the lines parallel, or chose a side outside the triangle ([2024, Q10](https://ecexams.co.za/2025_Assessment_Instructions/Diagnostic%20Reports/2024%20NSC%20Diagnostics%20Book%201.pdf)). Moderate.
- **Two fingers can find a ratio.** 38 Dutch children kept two bars at 1 to 2, a finger on each. They moved to better rules more often than back, 106 times to 48 ([Duijzer](https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2017.00144/pdf)). Weak: no comparison group.

We found no trial of shadow or outdoor measuring. **So:** build, then show the finished shape; turn and flip early; check "same way" before sums.

## 2. The big idea

**Match two corners and the shape is settled; then one number, how many times bigger, does every side.**

**The "oh!":** I only kept each thread facing the same way, and the ring closed.

## 3. Wrong ideas

Web: inner knots 10 and 16 out from O, thread 14. The outer thread faces the same way and starts 15 out.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`add-same`|`x + (a′ − a)`|16 → 21 (24)|Add again and again: a lopsided web goes round.|
|`gap-for-whole`|`thread × gap ÷ inner`|14·5/10 = 7 (21)|The outer thread would be the shorter.|
|`page-pairs`|pairs sides by place on the page, lowest first|4-6-8 lies on its 8, 6-9-12 on its 6; "8 ↔ 6", so 6 → 4½ (9)|Lay one corner on the other.|
|`one-corner`|one equal corner is enough|3-4-5 and 5-12-13: same (no)|Hold one corner; swing the third side.|
|`bigger-corners`|`corner × times`|38° grown ×2 → 76° (38°)|Drop the small corner into the big one.|
|`must-face-same`|turned over 45°, or flipped: not the same|no (yes)|Pick it up and turn it.|
|`line-is-enough`|any line across shares both sides alike|24, though nobody said "same way" (can't tell)|Tilt the thread: 15 stays, 24 goes.|

Rows 1, 3, 5–7: section 1 (3 and 6 in our wording). The rest: guesses.

**First question.** Show the web's first sector. "How long is the outer thread?" Truth 21; row 1 says 19, row 2 says 7, times upside down 9⅓. Then "Same shape?" for two turned pairs: 50°, 60° with 60°, 70° (yes); 50°, 60° with 60°, 80° (no). `one-corner` says yes twice, `must-face-same` never.

## 4. The signature interaction: Will the ring close?

**Place.** A web between branches at dawn. The spinner is a 20dp dot with a lamp; some people fear spiders.

**On screen (360dp).** Task line, 56dp. Web 328 × 328dp, 6.5dp a unit, turned by `stage.pose()`. Five spokes, 60°, 75°, 70°, 85°, 70° apart, with inner knots at 10, 16, 12, 8, 14. Plates and buttons, 48dp.

1. **Tie.** The new thread is tied at 15 on spoke 1. "Carry it to the next spoke. Make it face the same way as the one inside." Drag anywhere; its end runs along spoke 2 in whole units. No magnet. Let go: the inner thread slides out to the first knot. At 21 a wedge opens (5.7°). Within one unit, it settles. Plates print `10 → 15`, `16 → 24`. "5 more, but 8 more. What is the same?" `× 1½`, `× 1½`.
2. **Two thumbs.** A thumb on each end of a loose thread. Walk it from hub to rim without letting it turn. It is solid while true, dashed when not. One thumb goes 8 for the other's 5.
3. **Go round.** "Tie the rest the same way. Where will you arrive: inside the first knot, outside, or on it?" Bet. Knots land at 18, 12, 21, then 15. **The ring closes.** Every plate reads `× 1½`: each triangle hands its number to the next through the spoke they share. (Adding also closes a ring; beat 4 shows what it spoils.)
4. **The other spinner** adds 5 on every spoke. "After four rings?" Bet on a picture; tap *Again*; the view draws back. Longest spoke over shortest: 2, 1.6, 1.4, 1.35, 1.3. Yours keeps its shape.
5. **Lift one out.** Pull the small triangle off. Its corner fits at the hub; slid along the spoke, the next one fits too. "How many corners did we make sure of?" Two. The third had no choice. Words land: 'similar', `~`. "Inner thread 14. Outer?" 21.

First visit: 1–3. **Without dragging:** ‹ › move an end one unit; beat 2 has +1 for each end.

**Build.** Beat 2 needs two pointers: `awaitEachGesture`, not `finger`. New webs: distances 8–16, times 1¼–2, whole knots, the adder's first thread off by 5° or more. Accept under half that tilt.

## 5. Ways in

1. **`spin-ring` "Will the ring close?"**: HANDS, DISCOVER, PREDICT. Depth 1–3. Section 4. For learning by doing; `add-same`. Evidence: Chazan, Duijzer.
2. **`phone-hides` "Your phone can hide a house"**: HANDS, STORY, MAKE. Depth 1–3. Lay the phone along your arm, eye to hand: about 4 phones*. Stand still somewhere safe, one eye shut. Line the phone's bottom up with a door's foot; slide a bright line to its top. Phone down; count steps to the door. A full phone at 12 steps: 3 steps tall, 2.1 m*. "Twice as far: how much phone?" Half. A side view draws both triangles, your eye the shared corner. Shares of a phone, never cm. Other way: a drawn street with a slider. For restless people. Our guess.
3. **`paper-knows` "The paper that knows the river"**: MAKE, PREDICT. Depth 2–3. A rope must reach a tree across a river. Two pegs, 40 m apart on your bank, see it at 53° and 67°. Draw any base line with a finger; swing a line from each end to those corners. Your base is the ruler: one side is 1.06 bases, so 42.5 m. Draw again, any size and tilt: the same. Grown, every tip hits the tree. One degree off gives 41.4–43.7: use `slack`. Or tap two ends, then ↺ ↻. For makers; `bigger-corners`. Our guess, built on Chazan.
4. **`one-cut` "One cut, three alike"**: SEE, COMPARE, GUIDED. Depth 2–3. A right-angled sheet, 15, 20, 25. Cut from the square corner straight to the long side: 12. Turn and flip the pieces (two fingers, or ⟲ ⇄) until all sit in one corner. A table fills: 9-12-15, 12-16-20, 15-20-25. The cut is the *middle* side of one, the *short* side of another. For `page-pairs`, `must-face-same`. Evidence: only one of Chazan's groups found every link, so the first piece is done for you.
5. **`no-choice` "It had no choice"**: EXPLAIN, GUIDED. Depth 3–4. Why are two corners enough? Order the cards: grow the small one until one side matches → growing keeps corners (g18) → both ends' lines point the same ways → two lines cross once. Then break it with one corner only. For people who ask why. Evidence: flow maps [helped show a proof's structure](https://ore.exeter.ac.uk/repository/handle/10871/18186) (extract).

## 6. The game: One Shape of Steel

**Goal.** A bridge beam must drop into two stone slots. Your only beam is the wrong length.

**Rules.** The press cuts steel triangles of **one shape, any size**, but it has no ruler. Lay *any* side on *any* beam you own; it cuts to fit, and the other two sides become new beams. You get just enough triangles. Plan them all; new beams read "?". Then **Cut**. The beam drops in, falls short or sticks out.

**Checked board.** Beam 16 m. Gap 25 m. Shape 4-5-6. Two triangles.

- Lay the 4 on the 16: new beams 20 and 24.
- Lay the 4 on the 20: new beams 25 and 30. **25 drops in.**
- Of 27 plans, only this one works.
- The thinking: 25/16 = 5/4 × 5/4. The 20 is a 5 in one triangle, a 4 in the next. An adder expects 17 and 18: no way across.

**Making boards.** Pick a shape (2-3-4, 3-4-6, 4-5-6, 3-4-5, 4-6-9, 5-6-8, 6-9-10, 4-5-8), a beam, 6–60, and random sides. Keep it if every beam on the way is whole and 6–99, neither fewer triangles nor adding can reach it, and the gap is at least ×1¼ or at most ×⅘. Built from its answer, it is always solvable. Slowest of 1,500: 1,254 tries; stop at 2,000 and use the board above.

**Growth.** (1) One triangle. (2) Two; the shape arrives turned or flipped: name sides by the corner they face. (3) Two shapes, two triangles. (4) One shape, three triangles; some overshoot (3-4-6: 32, 48, 72, 54). (5) Labels worn: two corners readable. (6) Set a gap for Ella. (5–6 untested.)

**After a miss** the steel stays. "How many times bigger must the nearest beam be?" Only first plans are evidence.

**Why guessing fails.** Random plans win 38% at level 1, a warm-up; then 6%, 3%, 0.6% (300 boards each). A quick search found none like it.

## 7. Problem families

A bracket is 1 if true, else 0. `k` = times: 1¼, 1⅓, 1½, 1⅔, 2, 2½, 3, ⅔, ¾; `hard`: k not whole.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`tie-next`|spokes p, q in 4–24, at least 3 apart; k|`0.10+0.20hard+0.15(k<1)+0.15(no picture)+0.15tilt`|`q·k`|`add-same`|
|`long-thread`|inner a 3–20, gap b 2–30, thread t 3–24, 2 or more from a; one in five hides "same way"|`0.25+0.20hard+0.15(ask the inner)+0.15(way hidden)+0.10tilt`|`t(a + b)/a`; hidden: can't tell|`gap-for-whole`, `add-same`, `line-is-enough`|
|`same-shape`|two corners of each, k may be 1; or "grown ×k: this corner now?"|`0.20+0.25(find a third corner)+0.15(flipped)+0.15(near miss)+0.10tilt`|equal sorted corners; or the same corner|`one-corner`, `must-face-same`, `bigger-corners`|
|`which-side`|sides 4–15, 2 apart; big one turned, half flipped; one side given, one asked|`0.30+0.15hard+0.15(flipped)+0.15(corners not coloured)+0.15tilt`|`side·k`|`page-pairs`, `add-same`|
|`far-thing`|stick s, shadow u, far shadow U; or n phones to an arm, D steps|`0.20+0.15hard+0.20(no picture)+0.15(ask the shadow)+0.10(mixed units)`|`s·U/u`; `D/n`|`add-same`|
|`true-line`|knots p, p′ and q, q′; half true, some with equal gaps|`0.35+0.20(equal gaps)+0.20hard+0.10tilt`|same way only if `p′q = pq′`|`add-same`|

By script, no `add-same` or `gap-for-whole` answer is ever true in the first two. In `which-side`, 8 of 2,484 wrong pairings are: drop those.

**Fair poses.** Any turn, flip and size; never squashed. Shadows need level ground: mirror them, never tilt. Near misses differ by `gap(ANGLE)`. Accept every true matching (`lineUp`).

## 8. Parts of life

- **NATURE:** you are 150 cm with a 2 m shadow; the tree's is 12 m, so 9 m tall. An hour later, new shadows, same answer.
- **SCIENCE:** the Moon is [about 400 times smaller than the Sun, and 400 times closer](https://spaceplace.nasa.gov/total-solar-eclipse/en/), so it can just hide it.
- **TRAVEL:** India's great survey began in 1802 from [one measured line, 12.1 km](https://en.wikipedia.org/wiki/Great_Trigonometrical_Survey).
- **BUILD:** a stepladder, legs 2.4 m, feet 1.2 m apart*; a tie 80 cm down is 40 cm long.

**Misleading.** Lamp shadows: rays spread (g18). Shadows on a slope. Big animals are not small ones grown (g35). Real webs: threads sit [wider apart near the edge](https://repository.si.edu/items/8c025cc0-8acb-4fa6-893f-f7982b42278e) (extract).

## 9. Hints

- **Depth 1.** "Does your thread lean more than the inner one?" → "Slide the inner one out in your mind." → "How many times as far out is it?"
- **Depth 2.** "Which corner is the same in both?" → "What does this side face? Find its twin." → "Measure from the shared corner, not the first knot."
- **Depth 3–4.** "Are you *told* the lines are parallel?" → "Which two corners can you be sure of?" → "One length, two triangles: what is its job in each?"

## 10. Proof of learning

Checked by hand and script.

1. **The folding table.** Two straight 90 cm legs cross 36 cm from their tops. Table level, feet 75 cm apart. How far apart are the tops? **50 cm** (36 ÷ 54 = ⅔). Adding says 57; part over whole, 30. Keep crossed figures out of practice. Reports `which-side`.
2. **No ruler.** A ruled page, lines 24dp apart, and a paper strip, 200dp. "Cut it into five equal parts." **Lean it until its ends touch lines five apart (37°); cut where lines cross it.** Drag, or arrows. Reports `true-line`.

**A week later, words only.** "A 1 m stick has a 40 cm shadow. A tower's is 12 m now. How tall?" (**30 m.**) "One triangle has corners 50° and 60°. Is one with 60° and 70° the same shape? With 60° and 80°?" (**Yes; no.**)

## 11. For the app

- **Rule Book:** "Two equal corners make the same shape, turned or flipped or not. Pair sides that face equal corners; one number does them all. A line across, facing the same way as a side, cuts off a small copy." Symbols: `△ABC ~ △DEF`; `AB/DE = BC/EF = CA/FD`; `PQ ∥ BC, so AP/AB = AQ/AC = PQ/BC`. Halfway along, half as long (g12).
- **Opening question:** "Your phone just hides a house. Can that tell you how tall the house is?"
- **Search words:** similar triangles, similarity, AA, AAA, ratio, proportion, scale factor, BPT, Thales, height of a tree, shadow, samroop tribhuj.
- **You can** tell when two triangles are the same shape, and measure what you can't reach.
