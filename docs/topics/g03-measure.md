# g03 Read any angle

Checked 24 December 2026. "(Extract)" means we read only an abstract or search summary.

## 1. What the research says

- **Children have few yardsticks.** Asked to open a corner to a given number, 16 children (about 9½) missed by 36° on average, 16 adults by 10°. Only adults paused near 90° ([Vitale](https://escholarship.org/uc/item/0p44k8v1)). Moderate, small.
- **Try, then watch it sweep.** 18 pupils built 17 angles each; after each, a line swept the true size, sometimes with a ray every 30°. Drawing 115° without a tool, the average miss fell from 64° to 28° (Grade 3) and 49° to 8° (Grade 4), but stayed at 17° (Grade 5) ([Cullen](https://ijres.net/index.php/ijres/article/view/210/pdf)). Weak: no comparison group.
- **The wrong row is a common slip.** Among 183 Year 8 pupils, common wrong answers were 130 for 50 and 117 for 63; some rounded 63 to 60 or 65 ([ARB](https://arbs.nzcer.org.nz/resources/measuring-angle)). Weak: no percentages.
- **So is where the tool sits.** On one corner 14 of 34 teenagers were wrong, at least 7 with the tool's centre misplaced. On another, three counted from 10 ([Fuentes](https://dialnet.unirioja.es/descarga/articulo/8116582.pdf), Spanish). Weak.
- **Folding is unproven.** In India, teachers say [halving an angle felt strange](https://www.open.edu/openlearncreate/mod/oucontent/view.php?id=57316&section=4) and [small folds came out wrong](https://www.open.edu/openlearncreate/mod/oucontent/view.php?id=57364&section=3). Weak: stories.
- **Eyes bend towards 90°.** Adults see narrow corners as wider and wide ones as narrower, by [about 1–3° an arm](https://pmc.ncbi.nlm.nih.gov/articles/PMC25873) (extract).

**So:** guess first; sweep the truth over the guess; build the tool from equal pieces; let it lie crooked early.

We changed the seed: folding gives halves, not degrees, so it is one way in. Our paper fan is untested.

## 2. The big idea

**An angle's number is how many equal thin slices fill the corner, so it belongs to the gap between two readings, never to one line.**

Discovery: lay the tool on crooked and turn it. Both numbers run; the gap between them never moves. Oh! Zero was only a convenience.

## 3. Wrong ideas

Arms cross the right-hand row at `r1 < r2`. The truth is `t = r2−r1`.

| id | Wrong rule | Example | Experience that breaks it |
|---|---|---|---|
| `other-scale` | one reading from each row: `\|180−r1−r2\|` (`180−t` with an arm on zero) | 0 and 50 → 130 | Open the fan from the *empty* side. It fills everything except the corner. |
| `end-mark` | says `r2` | 20 and 85 → 85, not 65 | Turn the tool. Their number climbs; the corner stays. |
| `starts-at-ten` | counts from the first printed number: reads `t+10`, draws `t−10` | 37 → 47 | Shut the fan. Their rule still says 10°. |
| `counts-marks` | on a tool without numbers, counts lines, not gaps: `t+step` | 60 on 15° marks → 75 | Colour the gaps: one line too many. |
| `tool-edge` | puts the plastic edge, not the centre, on the corner (below) | 37 → 32 | The fan's slices stick out past an arm. |
| `printed-only` | nearest ten | 63 → 60 | A lid cut to 60° leaves a 3° crack of light. |
| `big-tool` | a tool `k` times as wide reads `k·t` | 40, double tool → 80 | Lay the small fan on the large one. Slices line up. |
| `always-adds` | adds any two numbers shown | whole 80, part 30 → 110, not 50 | The answer is wider than the corner holding it. |

`tool-edge`: the centre sits `d = 0.12` tool-radii inside the corner. With `s = d·sin t + √(1−d²cos²t)`, the reading is `atan2(s·sin t − d, s·cos t)`. It is right at 90°, so never test it there.

Rows 1, 3, 5 and 6 follow section 1. `end-mark` is common [with lengths](../research/mistakes.md). For angles it is our guess, like the rest.

**First probe.** A tilted 37° corner and a loose tool. Truth 37; `other-scale` 143; `starts-at-ten` 47; `printed-only` 40; `tool-edge` 32. **Then** arms at 20 and 85, tool fixed. Truth 65; `end-mark` 85; `other-scale` 75.

## 4. The signature interaction: The paper fan

**On screen (360dp).** A 328dp square with the corner's point at its centre, so any tilt fits. Arms 90–150dp, unequal. A shut paper fan, 132dp long, is pinned at the point. Its grip (24dp dot, 48dp touch) sits 18dp past the rim, so the finger hides nothing. Above, a straight number strip. Below, a task line and a line of symbols.

1. **Say it first.** "How wide is this corner?" Slide along the strip, 0 to 180. A curved strip would show the answer.
2. **Fill it.** Pull the grip from one arm to the other. Slats of 10° click out, 23dp wide at the rim, stamping 10, 20, 30, 40. The slat that reaches the arm opens into ten thin pleats; seven fit. The line writes itself: `40° + 7° = 47°`. The guess lies across it as a dashed arm.
3. **Two rows.** Pull from the right wall to the left: 18 slats, 180°, purple numbers. Pull from the left: orange numbers. The fan stiffens into a half disc. It *is* a protractor. An arm crosses purple 47 and orange 133. Pull from the arm on zero to see which is meant.
4. **Turn it.** First ask, "What will *not* change?" Turn the disc about the point. The arms cross 20 and 67, then 35 and 82, then 100 and 147. The line keeps up: `67 − 20 = 47`, `82 − 35 = 47`, `147 − 100 = 47`.
5. **Go on clicking.** A 30° corner opens beside the first. The fan passes the shared arm without stopping: `47° + 30° = 77°`.

First visit: beats 1–2. The word 'degree' comes after the first filled corner.

**Without dragging.** Tap an arm to start there, then `+10`, `+1`, `−1`. Arrows turn the disc by 5°.

The finger fills a gap with equal pieces: its start picks the row, its stop gives the number.

## 5. Ways in

1. **`paper-fan`, "Fill the corner".** Section 4. HANDS, DISCOVER. Depth 1–2. For first meetings. Evidence: Cullen.
2. **`own-eye`, "How good is your eye?"** Lay down one yardstick (a square corner, its half or its third), then say the number. The true arm sweeps in. Then reverse: hear "60°" and draw it with a finger (`SketchPad`). After eight, see your habit: "You see wide corners as narrower." PREDICT, PLAY. Depth 1–2. For a wide spread in `Gauge`. Evidence: Vitale, Cullen.
3. **`paper-corner`, "A tool from any scrap".** Real paper has a 90° corner. Fold it in half: 45°. Fold another in three: 30°. Lay it on the glass and sort eight corners. No paper? Fold a drawn sheet. MAKE, COMPARE. Depth 1–2. For makers. Evidence: weak.
4. **`two-leans`, "Your phone is the tool".** Guess how far a book's cover is lifted. Stand the phone's long edge on the table; tap. Stand the *same* edge on top of the cover; tap. Subtract the two `turn` values. On a sloping desk both readings change, the answer does not. No sensor? Slide a drawn phone. HANDS, DISCOVER. Depth 2–3. For `end-mark`. Evidence: unverified; allow ±3° (guess).
5. **`three-answers`, "Three people, one corner".** Asha says 65, Ravi 75, Meena 85, all from one tool. Make the tool give *each* answer, then choose the sentence that would help each person. COMPARE, EXPLAIN. Depth 2–3. For one wrong rule seen twice. Evidence: facing wrong ideas gives a [modest gain](../research/mistakes.md), mostly in science (extract).
6. **`snapped-tool`, "It lost its zero".** A carpenter's protractor broke; marks 35 to 120 remain. Watch her read 50 and 95, and take away. Then you take away. Then alone. Last, a corner wider than the piece: split it, read two parts, add. STORY, GUIDED. Depth 2–3. For long pauses. Evidence: [worked examples](../research/pedagogy.md), moderate.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. paper-fan: 1 estimates a corner, then fills it with a numbered fan; 2 opens a fan without numbers to a given size. own-eye: 1 lays down a yardstick and says the size; 2 draws a named size with no yardstick. paper-corner: 1 folds a page corner in half; 2 is told how many equal layers it was folded into and works out the width. two-leans: 2 estimates the cover's lift, then reads the phone twice; 3 works out the cover reading before the phone shows it, then the desk reading from the cover. three-answers: 2 makes each person's answer from the tool; 3 finds the missing number on a tool whose numbers have worn off. snapped-tool: 2 watches and helps read the broken piece; 3 draws a corner with it from a mark that is not 0.

## 6. The game: Keep the Washing Dry

**Goal.** Water every bed. Wet nothing else.

**Board.** A garden from above: a half disc, 150dp radius, with a tap in the middle of its wall. Rim marks every 5° (13dp), numbers every 10. In it: beds, washing, a sleeping cat, a path.

**Rules.** Nozzles carry only a number, such as `25°`. Put one's first edge on a mark. It will sweep that many degrees anticlockwise, but until the water comes you see only a dot. Fill beds edge to edge; water no place twice. Some nozzles are spare.

**Checked board.** Cat 0–20, **bed 20–85**, washing 85–110, **bed 110–155**, path 155–180. Nozzles 15, 25, 30, 40, 50.

- The beds are 85 − 20 = 65 and 155 − 110 = 45 wide.
- 65 = 25 + 40 and 45 = 15 + 30. Brute force finds no other split. (15 + 50 leaves nothing to make 45.)
- Put 25 at 20. It ends at 45, so 40 starts there and ends at 85. Put 15 at 110 and 30 at 125, ending at 155.
- An `end-mark` player pours 85° into the first bed. It reaches mark 105 and soaks the washing.

**Making boards.** Draw different sizes from 15, 20 … 80. Give each bed one or two; their sum is its width. Dry gaps are at least 10°. Keep a board only if one split works, no bed edge is at 90, and both wrong readings miss by 10° or more. It starts from its solution, so it is always solvable. The maker never failed in 10,000 tries.

**Growth.** (1) One bed, one nozzle of three. (2) One bed, two of four. (3) As above. (4) Numbers count from the left wall. (5) One bed; rain washed off every number but 90. Trust your eye: sizes stand `stage.gap` apart. (6) A full-turn garden. (7) Lay out a garden; the phone says whether only one answer exists.

**After a miss.** The sweeps stay, over wet washing or dry soil. Move any nozzle; run again.

**Why guessing fails.** On level 3, random nozzles starting at each bed's visible edge won 0.02% of plays. Matching widths by eye, as well as section 1's adults, won 7%, even with every join given free.

## 7. Problem families

A bracket is 1 if true. `tilt` runs 0 to 1. Whole degrees only.

| Family (depth) | Limits | Difficulty | Answer | Reveals |
|---|---|---|---|---|
| `say-it` (1) | t 10–170, no tool; `e` = distance to nearest of 0, 45, 90, 135, 180 | `.05+.3e/22.5+.1(t>90)+.15tilt+.1(unequal arms)` | t, within `stage.slack` | eye bias |
| `read-tool` (2) | t 15–165, not 80–100, one arm on zero; or bare 15° marks | `.15+.15(left zero)+.15(not a ten)+.1(not a five)+.1(t>90)` | t | `other-scale`, `starts-at-ten`, `printed-only`, `counts-marks` |
| `lay-tool` (2) | loose tool; t from 23, 25–27, 33, 35–37, 45–47, 55–57, 65–67, 113, 114, 123, 124, 133, 134, 143, 144, 147, 153, 154, 157 | `.3+.15tilt+.15(not a ten)+.1(t>90)+.1(short arms)` | t ± 1 | first three above, `tool-edge` |
| `gap-read` (3) | r1 10–140, r2 to 170, t ≥ 20; predictions 8 apart | `.45+.1(not fives)+.1(t>90)+.2(two parts)` | `r2−r1` | `end-mark`, `other-scale` |
| `draw-it` (2) | t 20–160, not 80–100; tool or finger | `.25+.15(by eye)+.15(arm not level)+.1(t>90)+.1(opens left)` | t ± 2, or `stage.slack` | first three above |
| `share-corner` (2) | 2–4 parts ≥ 15, total ≤ 175 | `.2+.1(parts−2)+.2(missing part)+.1(no figure)` | sum, or whole − rest | `always-adds` |
| `overlap` (3) | a and b overlap inside w ≤ 180; pieces ≥ 15 | `.65+.15(no figure)+.1(ask w)` | `a+b−w` | `always-adds` |
| `two-tools` (2) | t 20–80, k 1.5 or 2 | `.3+.1(k=2)` | t | `big-tool` |

`lay-tool` sizes keep all five predictions 3° apart. A reading within 1° of a wrong rule's number is reported as that number, for `Diagnose`.

**Fair poses.** Any tilt, opening left or right, unequal arms of 56dp or more; a ruler extends short ones. `crowded` only from `share-corner` on. Always drawn true.

**Eye note.** `Gauge` starts angles at spread 0.25 (Vitale's data suggests about 0.2 for adults, 0.75 for nine-year-olds) and learns `bias` and `bend` (the pull towards 90°) together; `note()` says "small" and "wide" apart.

## 8. Contexts

From `stage.thing(Form.CORNER)`, in degrees: COOKING tongs 5–40; SPORT knee bend 60–170; MONEY laptop lid 70–135; MUSIC dancer's step 30–120; FARM gate 10–120, [sprinkler heads](https://www.hunterirrigation.com/support/pgp-sprinkler-adjustment-instructions) 40–360 (extract); GAMES pinball flipper 20–60; TRAVEL car door 20–70; BUILD step ladder 25–45; PHONE stand 45–80; NATURE beak 5–50; ART easel 15–35. Leave scissors to g04.

**Misleading.** Oven 'degrees' are heat. A 10% road slope is 5.7°. A bigger pizza has no wider slices. Corners photographed from the side look wrong. Compass bearings count clockwise from north: later.

## 9. Hints

- **Depth 1:** "Narrower or wider than a page's corner?" → "Picture half a page's corner. More, or less?" → "Would two of these fill a page's corner?"
- **Depth 2:** "Is the tool's centre on the point?" → "Which arm is on zero? Follow the row that starts there." → "Was your guess under or over 90? Which row agrees?"
- **Depth 3:** "What does each arm read, on one row?" → "If the tool turned a little, what would change?" → "Which slices lie inside? Are any counted twice?"

## 10. Proof of learning

No fan, no tool, no garden.

1. **The crane's log (no figure).** "Arm at mark 35. Swings to 160. Comes back 50. How much did it turn altogether? How wide is the corner between start and stop?" **175° and 75°** (125 + 50; it stops at 110, and 110 − 35). Saying 110 means `end-mark`.
2. **Two plastic triangles.** Corners 30°, 60°, 90° and 45°, 45°, 90°. "Side by side or overlapping, which can you make: 15°, 75°, 100°, 105°?" **15 (45 − 30), 75 (45 + 30), 105 (60 + 45). Not 100:** every sum or difference here is a multiple of 15.

**A week later.** "A protractor lies crooked. On one row the arms cross 75 and 128. How wide is the corner? What does the other row say?" **53°; 105 and 52, still 53 apart.** Then: "Draw 53° with your finger."

## 11. The page and the words

**Rule Book: "It's the gap that counts."** Guess first. Put the centre on the point. Read both arms on one row; take away. Corners side by side add.
`∠AOB = 82° − 35° = 47°`. Example: the learner's last corner.

**Opening question:** "This tool snapped and lost its zero. Can it still tell the truth?"

**Words people type:** angle, degrees, protractor, D, measure angle, draw angle, geometry box, set square, how wide, 45, 90, two scales, kon, chanda.

**"You can** size up any corner by eye, check it with any protractor, even a broken one, and draw one to order."
