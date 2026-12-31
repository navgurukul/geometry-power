# g10 Two sides the same

Checked 24 December 2026; numbers by script. A "guess" is our own.

## 1. What the research says

- **People know the "roof", not the idea.** Of nine such triangles, [105 Italian eight-year-olds](https://mathinfo.unistra.fr/websites/math-info/irem/Publications/Annales_didactique/vol_12/adsc12-2007_001.pdf) found the four with an upright or level fold line very easy (75% or more right). All five slanted ones fell below 50%. Moderate. *So: turn it early.*
- **Equal sides hide a mix-up.** Asked for a height, trainee teachers drew the line to the middle in [27% of 159 tests](https://www.uv.es/angel.gutierrez/archivos1/textospdf/GutJai99.pdf). With two equal sides both lines are one and the slip is hidden. Moderate. *So: start unequal, then close the lines into one.*
- **The rule spreads too far.** Of [231 Israeli pupils](https://files.eric.ed.gov/fulltext/ED427972.pdf), 65–96% by class knew that three equal sides give three equal corners. In ordinary classes 68–79% wrongly said the same of four. Moderate. *So: test it on a four-sided frame.*
- **Two slips in exams.** Given a top corner, many took it from 180 and [forgot to share](https://qualifications.pearson.com/content/dam/pdf/International-GCSE/Mathematics-A/2024/Exam-materials/4wm1f-01-pef-20250821.pdf). Others used it twice. Weak: no counts.
- **The shortest proof is hard to picture.** Pappus matched the triangle with itself, turned over: [conceptually harder](https://mathcs.clarku.edu/~djoyce/elements/bookI/propI5.html), says one editor. Weak. *So: let the learner walk behind it.*

We found no trial of hanging, tilting or dragging for this topic. **We changed the seed:** a cut-out triangle cannot change its sides; a bar on two ropes can.

## 2. The big idea

**When two sides match, the triangle looks the same from behind, so the corners facing them match; and matching corners bring back matching sides.**

The "oh!": you only made two ropes equal. Corners, level and middle came right by themselves.

## 3. Wrong ideas

Ticked sides AB, AC meet at A.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`bottom-two`|the matching corners are the two lowest on screen|P (0, 0), Q (100, 0), R (77, 64), ticks on PQ, PR: P = Q. Truth: Q = R|Turn the triangle. The marks ride along.|
|`meets-pair`|A is one of the pair: `B = A`|A 40: 40, 100. Truth: 70, 70|Shorten one rope. Which two corners part?|
|`no-sharing`|`B = 180 − A`|A 40: 140|Two 140s will not fit.|
|`one-answer`|a known corner is always A|40: only 70, 70. Truth: also 40, 100|Hang the 40 at the hook, then at the bar's end.|
|`roof-only`|sides match only if the third is within 10° of level, below A|same triangle turned 35°: "no"|Swing a thread from side to side.|
|`three-not-two`|exactly two sides must be equal|5, 5, 5: "no". Truth: yes|Cover one side. Are two still equal?|
|`height-middle`|the height always lands at `BC ÷ 2`|sides 13, 15 on 14: 7. Truth: 5 from the 13 end|Open the fan (section 4).|
|`carry-over`|n equal sides give n corners of `180(n − 2) ÷ n`|leaning frame, one corner 60: 90. Truth: 60, 120, 60, 120|Push a four-bar frame.|

Rows 1, 4 and 6 are guesses; the rest follow section 1.

**First questions.** (1) That PQR, drawn true: "P is 40°. The other two?" Truth 70, 70; `no-sharing` 140; `bottom-two` and `meets-pair` both 40, 100. (2) The same with P on top: now `bottom-two` is right. (3) No figure: "Two sides match. One corner is 40°. What could the others be?" `one-answer` stops at 70s.

## 4. The signature interaction: Hang it level

**On screen (360dp).** A town fair at dawn. Task line, 56dp. Scene 328 × 330dp: *one* hook, A, 30dp from the top. A rope runs through its clip to both ends of a sign bar, BC, 200 × 12dp, with a white dot at its middle. 1dp is 1 cm; ropes show their length. Below, 48dp buttons.

1. **Bet.** Ropes 214 and 134; the bar slants 28°. "Drop a weighted string from the hook. Where will it cross the bar?" Tap. It falls through the white dot, at every slant: an even bar settles with its middle under the hook.
2. **Match.** Drag either rope through the clip. What one side gains, the other loses. The bar swings; corners B and C count live: 38 and 77, 46 and 65… At 174 and 174 it clicks (magnet 4 cm), level. A tick jumps onto each rope: `AB = AC`. Both corners read 55, wear the same arc, and write `∠B = ∠C`. "You matched two ropes. What else matched?"
3. **The fan.** Three strings now run from the hook to the bar: to its *middle*, *square-on* to it, and *halving* the top corner. At 194 and 154 they land 100, 135 and 112 cm from B. "Close the fan." Only equal ropes do. Now the names: 'median', 'height', 'fold line'.
4. **Backwards.** Sleeves hide the ropes. Slide until two *corners* match. Sleeves off: 174, 174.
5. **All three.** Ropes of 200 on the 200 bar: 60, 60, 60. Hang it by B. Still level.
6. **Take it down.** The triangle lies on a bench, turned by `stage.pose()`. "Which two corners match?" Tap. The word 'isosceles' comes now.

First visit: 1, 2, 6.

**Without dragging:** "◀ 5" and "5 ▶", 1 cm near the match.

**For the builder.** The finger does one thing: it makes two sides the same. The middle M is straight below A; `AM² = (2AB² + 2AC² − BC²) ÷ 4`. Keep ropes 124–224, so the square-on string meets the bar. Round two corners; the third takes the rest.

## 5. Ways in

1. **`two-ropes`, "Hang it level".** Section 4. HANDS, DISCOVER. Depth 1–3. First meetings. Evidence: [live figures](../research/pedagogy.md), strong; this one, unverified.
2. **`behind`, "Go round the back".** Trace the bar and ropes on glass. Walk behind (drag sideways, or tap): left and right change places. Lay the tracing on the new view. Only with equal ropes does every line fit. Build the reason from tiles: `AB = AC`, "same top corner", "one picture, two views", so `∠B = ∠C`. After g17 the `Reasoner` also takes `sss`, `sas`, `rhs`. SEE, EXPLAIN. Depth 3–4. For people who ask why. Evidence: a guess.
3. **`farm-level`, "Is this ground level?"** Farmers use [a frame of two equal legs, a cross-bar and a weighted string](https://www.fao.org/fishery/static/FAO_Training/FAO_Training/General/x6707e/x6707e06.htm). Stand the phone's bottom edge on a table; the drawn string obeys the room (`Tilt.turn`), moving 3dp a degree. But this frame is badly made. Mark the string, "swap the feet" (the frame flips), mark again. True level is *half way between*: marks 22dp and 2dp off centre give 12. No sensor? Tilt by finger. STORY, PREDICT. Depth 2–3. For makers. Evidence: unverified.
4. **`across`, "Throw it straight across".** On a slanted triangle, throw a tick off its side: it lands as an arc in the facing corner. Then numbers: watch one, finish the next, do the third alone. Later, throw arcs back. Or tap side, then corner. GUIDED. Depth 2. For `bottom-two`, `meets-pair`, long pauses. Evidence: [help that fades](../research/pedagogy.md), moderate.
5. **`draw-odd`, "Not that one again".** Draw (`SketchPad`) "two sides the same". Again, with the odd side not at the bottom; with a square corner; with one wider. How many were roofs? Judge with `stage.slack(LENGTH)`. Or pull corners (`Board`). MAKE. Depth 1–3. For `roof-only`. Evidence: the height study used drawing to test; that it teaches, a guess.
6. **`no-match`, "Nobody makes a match".** Sixteen pegs, 4 × 4, 72dp apart. Ella and you claim them in turn, until someone completes a triangle with two equal sides. In doubt, swing a thread. Of 148 such triangles only 24 have a level odd side. Six pegs can be safe, never seven. PLAY, COMPARE. Depth 1–2. For quick eyes. Evidence: a guess.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. two-ropes: 1 guess where the weighted string crosses the bar; 2 ropes hidden, match the two corners; 3 which of three unlabelled strings halves the corner, then which is square-on. behind: 3 trace the sign on glass and carry it round; 4 ropes covered, make the sign look the same from behind (the reverse question). farm-level: 2 mark where the string crosses; 3 level is told, predict the crossing after the feet swap. draw-odd: 1 and 2 both open by drawing any triangle with two sides the same (2 adds a square-corner order later); 3 one leaning side is given, place the third corner in two different kinds of place. no-match: 1 play Ella; 2 find the one safe peg of four, then play. across: has only one depth (2), so its opening is unchanged.

## 6. The game: Parcel from the Train

**Goal.** A train runs dead straight at dusk. Your drone must land by a far lamp, at a hill clinic. It flies along your line of sight, but only one distance: **what the train has run since you tapped *Mark*.**

**Rules.** A dial shows the corner between the track ahead and the lamp. Before leaving, set *Mark at* and *Launch at*. Tunnels hide the lamp; you can do neither there. At launch, that stretch of track swings like a rope onto the line of sight, and reaches the lamp or does not.

**The thinking.** The launch corner is an outside corner (g08): mark corner plus lamp corner. The two sides match when those two match: launch at **double**.

**Checked round.** The lamp shows at 18–23, 31–35, 50–57 and 68–80. Doubles of 18–23 and of 31–33 fall in tunnels; doubles of 50 and up come too late. Only **34 → 68** and **35 → 70** work. On 34 → 68 the train runs 6.0 km and the lamp is 6.0 km off. On 33 → 68 it runs 6.3: too far.

**Making rounds.** Pick 2–4 clear stretches, 4–8° wide, with tunnels of 8–18°. Keep rounds with one to three visible pairs (m, 2m). In 12,000 rounds the worst took 46 tries; after 200, use this one. The lamp's distance, 3–12 km, stays hidden.

**Growth.** (1) Mark given, no tunnels, chart open. (2) Choose both, one tunnel. (3) More tunnels. (4) The drone waits *where you marked*; you radio the distance. The equal sides meet there, so launch at 90 + half the mark. (5) The lamp is out; one pair of six old readings tells a distance. (6) Place tunnels that leave Ella one plan.

**After a miss** the two corners overlap: "33 against 35". Change a number and run again; only the first run is evidence.

**Why guessing fails.** Random numbers win 1.7% at level 1, about 1–3% later. Doubling without a plan for tunnels wins 10–19%.

Sailors [double the angle](https://www.sailingissues.com/navcourse5.html), and a [school worksheet](https://online.math.uh.edu/MiddleSchool/Modules/Module_4_Geometry_Spatial/Activities/Land_Ho/LandHoActivityPage.pdf) does it with a boat. We found no game like ours.

## 7. Problem families

A bracket is 1 if true; `tilt` is 0 to 1. Whole degrees. Redraw if a wrong rule fits.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`match-pair` (1–2)|A 20–140, not 56–64; ticks shown, tap corners; or arcs, tap sides|`.05+.30tilt+.15(arcs)+.10(A>90)`|the two facing the marks|`bottom-two`, `meets-pair`|
|`fill-corner` (2)|A even 10–160, or B 10–85|`.15+.15(A given)+.10(not fives)+.15tilt`|`(180−A)/2`; `180−2B`|`meets-pair`, `no-sharing`|
|`both-cases` (3)|x even 10–138, not 60; or sides p ≠ q, 4–20, 2 × smaller > larger|`.40+.15(x≥90)+.10(sides)+.10(not fives)`|`(180−x)/2` twice; if x<90 also x, `180−2x`. All round: `2p+q`, `p+2q`|`one-answer`|
|`is-it` (2–3)|two corners: equal, hidden pair (q = 180−2p), none (4° apart or more), or 60, 60|`.25+.15(hidden)+.10(none)+.15(all three)+.10tilt`|which sides match|`three-not-two`, `roof-only`|
|`from-top` (2–3)|sides 6–30, B and C 20–85; line to the middle, square-on or halving|`.25+.15(unequal)+.10(halving)+.15(number)+.10tilt`|middle line: middle. Others: middle if equal, else nearer the shorter side. Number: `BC/2`, 90, `A/2`|`height-middle`|
|`two-in-one` (3)|D on BC, `AD = BD = AC`, B = x 10–44|`.50+.10(DAC)+.15(BAC)+.10(not fives)+.10tilt`|ADC `2x`; DAC `180−4x`; BAC `180−3x`|`meets-pair` (`180−x`)|
|`mark-launch` (3)|m 12–42; drone waiting: m even 12–80|`.45+.15(waiting)+.10(no chart)+.10(not fives)`|`2m`; `90+m/2`|`meets-pair` (`180−m`)|
|`how-often` (3–4)|claims below|`.40+.15(sometimes)+.15(four sides)`|`Figure.verdict`|`carry-over`, `three-not-two`, `height-middle`|

Claims. *Always:* two corners match, so two sides do; all three sides match, so two do. *Never:* a matching corner is 90° or over. *Sometimes:* two sides match, so one corner is over 90°; the height lands in the middle; four equal sides, so four equal corners.

Script: 20,000 draws of each of the first seven. The game reports `mark-launch`.

**Fair poses.** Any turn; the odd side level at most one time in four (guess). Ticks, arcs or numbers say what matches: never ask people to *see* it. Unmarked sides differ by `stage.gap(LENGTH)`. After mending `height-middle`, include equal sides.

## 8. Parts of life

|Life|Thing|Sizes|
|---|---|---|
|SHOP|sign bar on two chains, one hook|bar 90 cm, chains 75, drop 60|
|BUILD|roof end|8 m wide, slopes 4.6 m, 2.3 m high|
|FARM|A-frame level|legs 2.8 m, feet 4 m apart (FAO)|
|TRAVEL|give-way sign|sides 60–90 cm*|
|SPORT|pennant|25 cm wide, 50 long|
|COOKING|square toast, cut corner to corner|10 cm sides: 45, 45, 90|

\* From `Life.kt`, not checked. **Misleading.** A swing has two hooks, so its ropes make no triangle. A pizza slice has a round edge. A picture can slip crooked on a smooth nail; our hook has a clip.

## 9. Hints

|Depth 1|Depth 2|Depth 3–4|
|---|---|---|
|"Which two sides wear the same mark?"|"Where do the marked sides meet? That corner is the odd one."|"Is the corner you know the odd one, or one of the pair?"|
|"Look straight across from each."|"What is left of 180, and how many share it?"|"Trace one triangle. Which corner belongs to another too?"|
|"Would it look the same from behind?"|"Put your answers in. Do they fit?"|"Which corners must match to make *that* side the same?"|

## 10. Proof of learning

1. **The tree (words only; depth 2).** "Asha and Ravi each stand 7 m from a tree. Asha turns 35° from the tree to face Ravi. How far must Ravi turn from the tree to face Asha? And a bird in the tree, from one to the other?" **35°; 110°** (180 − 70). Report as `fill-corner`.
2. **The zigzag (depth 3).** Two straight wires meet at 20°. From a mark one stick out along a wire, Dev zigzags equal sticks between the wires, always outward. "What corner does the *fourth* stick make with the wire where it lands? Does a fifth fit further out?" **80°** (20, 40, 60, 80). **No:** it would need two corners of 100°. Report as `two-in-one`.

**A week later.** A new triangle, marked "not to size". "Two corners are 52° and 76°. Which sides match? From where they meet, a line runs to the middle of the facing side. What corner does it make there? How does it cut the 76°?" **The two sides meeting at the 76°** (the third corner is 52)**; 90°; 38 and 38.**

## 11. For the app

- **Rule Book: "Match two, get the rest free."** "Two sides the same: the corners facing them are the same. It works backwards too. From the odd corner, height, middle line and fold line are one." `AB = AC`, so `∠B = ∠C`, and back. Example: their own bar.
- **Opening question:** "A bar hangs crooked from one hook on two ropes. With no level and no tape, how do you put it right?"
- **Words people type:** isosceles, equilateral, equal sides, same sides, base angles, height, altitude, median, fold line, samdvibahu tribhuj, sambahu tribhuj.
- **You can** tell which corners match when two sides do, and use matching corners to find a length you cannot reach.
