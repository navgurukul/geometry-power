# g17 How little do you need?

"Extract": only an abstract or search extract was read. * = our estimate.

## 1. What the research says

- **Matching the parts is hard.** Told that two triangles were congruent, only 35% of eighth graders across countries found a missing number ([TIMSS, reported here](https://sedl.org/scimath/compass/v03n03/tmath.html)). Strong, but it does not say why.
- **Using the match is harder.** Of 1,936 students, 28 got full marks on a proof about matching parts ([Sears](https://digitalcommons.usf.edu/tal_facpub/216), extract). Strong.
- **"Same sides, same shape" spreads.** 81 of 150 strong pupils did not reject it for four-sided shapes; 24 gave a correct counterexample ([Zaslavsky](https://files.eric.ed.gov/fulltext/ED427972.pdf)). Moderate.
- **Small words get skipped.** Teachers' notes say many miss 'included' and 'corresponding' ([AAMT](https://topdrawer.aamt.edu.au/Geometric-reasoning/Good-teaching/Exploring-congruence/Developing-the-congruence-tests)). Weak. Perucca would ask about *one* triangle: can only one be made? ([essay](https://flm-journal.org/Articles/F94B2B6AA2C0373439D5048A48512.pdf)). Opinion.
- **Cutting and covering may help.** After six hours of such work, 15 of 30 struggling tenth graders said "one covers the other exactly", up from 2 ([study](https://www.mdpi.com/2076-3417/10/14/4950)). Weak: no comparison group.

We found no trial of the interactions below.

**So:** ask about one frame; let loose parts move; turn and flip twins; names last. We changed the seed: g06, g11 and g14 already have someone obeying exact words. Here, telling becomes *tightening*. A [wobble test](https://www.cuemath.com/real-world-math/the-wobble-test/) exists (extract); rebuilding from the tight parts is ours.

## 2. The big idea

**A triangle has six parts, but three well-placed ones settle the other three.**

The "oh!": you tighten three clamps, and three parts you never touched can't move. Then a stiff frame comes back a different shape.

## 3. Wrong ideas

Frame: AB 8, BC 7, CA 5; corners A 60°, B 38°, C 82°. "How many triangles fit?" `one`, `two` or `endless`.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`any-three`|3 or more parts → one|A, B, C → one (endless)|Pull: it swells, corners unchanged.|
|`loose-angle`|two poles + any corner → one|AB, BC, A → one (two)|It returns with CA = 3.|
|`three-angles`|three corners → one; else true|A, B, C → one (endless)|As row 1.|
|`all-six`|one only if all 6|AB, CA, A → endless (one)|Three are tight. Shake the others.|
|`same-place`|a part equals the one in the same place on the page|twin turned over: x read from the wrong side|Fly it home by its letters.|
|`count-matches`|three equal numbers anywhere → same|8, 12, 18 and 12, 18, 27 (different)|Lay one on the other.|
|`mirror-differs`|a flipped twin is not the same|a flipped 5, 7, 8 (same)|Turn it over. It covers.|
|`four-sides-too`|n tight poles fix an n-sided frame|4 poles → 0 more (1 more)|Push it. It leans.|

Rows 2, 5, 6, 8: section 1. Row 3: 4 of the 30 first *defined* congruent as "equal angles". Row 4: [a lesson](https://learn.k20center.ou.edu/lesson/300/pdf) expects it. Rows 1, 7: guesses.

**First question.** "Which of these bring the same frame back?" (a) three poles; (b) AB, CA, corner A; (c) AB, BC, corner A; (d) three corners. Truth: a and b. `any-three` all; `loose-angle` a, b, c; `three-angles` a, b, d; `all-six` none. **Then** a twin turned half round, for `same-place`.

## 4. The signature interaction: Will it come back the same?

**Place.** A travelling fair. An awning frame goes by bus. Far away, people put it up from the *tight* parts alone. Its cloth is already cut.

**On screen (360dp).** Task line 56dp. Field 328 × 328dp, 26dp a unit. Three poles that lengthen, three hinges, a clamp on each. Loose: striped, no number. Tight: solid, knob, number. The cloth lies underneath. Below, six 48dp clamp buttons, and *Send*.

1. **Shake.** "Pull a corner." All of it gives. "Tighten as few as you can, so it comes back to fit the cloth." Bet how many.
2. **One road left.** Tap pole AB: `AB = 8`. Tap corner A: `∠A = 60°`. Pull C: it leaves one straight chalk line. (Two poles tight: a ring.)
3. **Thud.** Tighten CA. C stops. Pull again: the *whole frame* comes along. Three parts nobody touched write themselves: `BC = 7, ∠B = 38°, ∠C = 82°`.
4. **Send.** The poles fall apart and return, turned, often flipped. Drag the frame onto the cloth: it covers.
5. **Other threes.** Loosen; try again. Each three goes on a wall as a small picture. Of all 20, here 16 come home. With only corners tight, the frame swells.
6. **Stiff, but wrong.** Tighten AB, BC and corner A. Shake: stiff! Send: it returns with `CA = 3`, and the cloth hangs over. Swing BC from B: its ring meets the chalk line **twice**, at 3 and at 5.
7. **Names.** Sort the wall: what lies *between*, what *faces* it? SSS, SAS, ASA arrive, then `△ABC ≅ △PQR`.

First visit: 1–4. **Without dragging:** the buttons, and *Shake*.

**For the builder.** If a wrong frame obeys the tight parts, *Send* returns it. Poles run 2–14 units; at a limit show a rubber stop, never the thud. The rule (matches a solver on 20,000 whole-number triangles):

- No pole, or `poles + min(corners, 2) < 3` → endless.
- Three poles, or a pole and two corners → one.
- Two poles and the corner between → one. Corner facing pole p, with q the other pole: one if `p ≥ q` or `p = q·sin(corner)`; else two.

Any four parts settle it (4,000 tried). When two corners are tight, the third writes itself (g08). A flipped frame is the same (g15).

## 5. Ways in

1. **`by-bus`, "Will it come back the same?"** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–3. First meetings. [Live figures](../research/pedagogy.md): strong; this one, a guess.
2. **`two-clicks`, "The pole that fits twice".** Hold the phone upright. Pole AB (15 units, 15dp each) is fixed to the glass, a rail leaves A at 53°, and a second pole hangs from B. Turn the phone (`Tilt.turn`): the pole swings, and clicks when its tip meets the rail. Bet the clicks: 11 none, 12 one (square to the rail), 13 two (4 and 14 from A), 16 one. Now set corner A square: any pole long enough clicks **once**. That is RHS. No sensor? Drag the tip. HANDS, SEE, PREDICT. Depth 2–3. For `loose-angle`, restless hands. A guess.
3. **`land-it`, "The letters say how to land".** `△ABC ≅ △▢▢▢`. A plate lies turned or flipped. Tap its corners in order: the first flies to A, the second towards B. Only the right order lies flush. Watch one, fill one letter, do all. Last, no picture: `△ABC ≅ △RPQ`, so BC = ? (PQ.) GUIDED, COMPARE. Depth 2–3. For `same-place`, `mirror-differs`. TIMSS shows the need; [fading](../research/pedagogy.md): moderate.
4. **`brim`, "Measure it without crossing".** Stand at one edge of a mat. From your eye, look down the phone's long edge at the far side; tap to hold that tilt (`pitch`). Turn round. When it chimes, the edge points at a spot just as far away. "Why?" Your height, the square corner at your feet, the same tilt: ASA. Stay under 3 m: there one degree is 14 cm; at 6 m, 48. Never at a road, roof or water. Or a girl on screen does it with her cap. STORY, HANDS, EXPLAIN. Depth 1–3. For "what is it for?". An [old tale](https://vaia.com/en-us/textbooks/math/geometry-student-edition/congruent-triangles/q16-napoleon-on-a-river-bank-wanted-to-know-the-width-of-the) (extract); as teaching, a guess.
5. **`five-same`, "Five the same. Still different."** Two steel plates: 8, 12, 18 and 12, 18, 27. Slide one over the other and hunt equal parts: three corners, two sides. Yet one plate is bigger! What does each 12 face? Then make your own: a slider sets r for 1, r, r². (Past 1.618 it won't close: g09.) COMPARE, DISCOVER, MAKE. Depth 2–4. For quick, sure people; `count-matches`. Evidence: Perucca's example.
6. **`why-lands`, "Where does it break?"** Lay one triangle on another, with reasons: A on A′; AB along A′B′; same length, so B lands; same corner, so AC runs along A′C′; same length, so C lands; so BC fits. Now the tight parts are AB, BC and corner A. Which step has no reason? (C is on the line, but where?) Check with `Reasoner`. GUIDED, EXPLAIN. Depth 3–4. For "but why?". Evidence: showing the searching, moderate.

## 6. The game: The Long Roof

**Goal.** A roof of triangles that share poles goes by bus. Some clamps are tight; you have a few more.

**Rules.** Tap a triangle: its six parts open large in a 150dp tray. Place your clamps, then *Send*. Each settled triangle turns solid and passes its poles to its neighbours. If another roof obeys, that one returns, laid over your cloth.

**Checked board** (30dp a unit). Three triangles, each with sides 5, 7, 8. ABC: AB 8, BC 7, CA 5. BCD: BD 5, CD 8. CDE: CE 5, DE 7. Tight: CA, corner B of ABC, BD, CE, corner D of CDE. **Two left.**

- ABC has a pole and the corner facing it. Another pole leaves two ways. Corner A or C settles it and passes on BC.
- Tempting: clamp the middle. CD becomes 8, but in CDE the pole facing D is 5, shorter than 8. Two ways: DE is 7 or 5.6.
- So settle CDE by itself: corner C or E.
- **The middle now has 7, 5 and 8, without your help.**

Four pairs win, of 55.

**Making boards.** Grow a strip of triangles: sides 3.6–9.5 units, at least 12% apart; corners 25–125°, none within 6° of square unless square. Settle them in random order, choosing parts that leave `one`. For k triangles this takes `2k + 1`. Loosen N of them: so it is always solvable. Keep it if at most one in five of the choices `any-three` likes will win (one in three at levels 2–3), and none wins by luck. At level 4, 119 boards took at most 2,908 tries each; stop at 5,000 and use the board above. Strips grow slowly: ship 60 of each size.

**Growth.** (1) One triangle, one clamp left. (2) Two triangles, one. (3) Two, two. (4) As above. (5) Four, two. (6) Four bare poles, all tight: what now? (A corner, or a cross pole.) (7) Build your own; the phone hunts for a second roof.

**After a miss** the wrong roof stays, every tight part ticked. Only first sends are evidence.

**Why guessing fails.** At level 4 a random pair wins 10%; choosing by `any-three`, 16%.

## 7. Problem families

A bracket is 1 if true. Sides 4–12, shaped as above.

|Family (depth)|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`how-many` (2–3)|2–4 parts; choose one, two or endless first|`.15+.2(corner not between)+.1(facing pole longer)+.1(only corners)+.15(words only)`|rule in section 4|`any-three`, `loose-angle`, `three-angles`, `all-six`|
|`third-part` (2–3)|two tight; tap all that would settle it|`.25+.1(pole and facing corner)+.15(two poles)+.15(words only)`|same rule, each part|same four|
|`what-matches` (2)|twins, two or three numbers shown, one asked|`.15+.2(turned over 90°)+.15(flipped)+.1(crowded)+.15(names only)`|by order of letters|`same-place`|
|`same-or-not` (2–3)|two full triangles: turned, flipped, five equal numbers, or the two-way pair|`.25+.15(flipped)+.2(numbers in wrong places)+.1(five equal)`|`carry(…, anyOrder = true) != null`|`count-matches`, `mirror-differs`, `loose-angle`|
|`other-one` (3)|corner 60°; q, p from (8, 7), (15, 13), (16, 14), (21, 19); one third side x|`.55+.15(no figure)`|`q − x`; in general `2q·cos A − x`|`any-three` ("no other")|
|`fewest` (3)|k joined triangles, 1–6, or an n-sided frame, 4–6; t tight, none wasted|`.3+.05k+.15(bare frame)+.1(t>0)`|`2k+1−t`; bare `2n−3−t`|`four-sides-too`, `all-six`|
|`what-finishes` (3–4)|`Riddles` with sss, sas, asa, aas, rhs; one given hidden; four facts offered|`.5+.1(steps−1, at most 3)+.1(flipped)`|every fact after which `Reasoner.follows(goal)`|`loose-angle`, `same-place`|

**Checked.** With AB and BC tight: CA, corner B or corner C settles it; A does not.

**Fair poses.** Any tilt, upside down, small. Never squash. Turn or flip a twin at least three times in four, and report `turned`. Accept ASA for AAS (`Reasoner` does), and SAS or RHS when both hold.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|SHOP|awning frame|2.0, 1.75, 1.25 m*|
|BUILD|shelf bracket: two arms, corner between|20, 25 cm, 90°*|
|SCIENCE|survey of India: [one measured line, 1802](https://en.wikipedia.org/wiki/Great_Trigonometrical_Survey), then mostly angles|12.1 km|
|TRAVEL|width of a room, by sighting|up to 3 m|
|ART|patchwork triangles from one card|5–15 cm*|

**Misleading.** Rope, elastic, four-bar gates, zoomed photos. Three-legged stools: steady for another reason.

## 9. Hints

||Depth 1|Depth 2|Depth 3–4|
|---|---|---|---|
|1|"Pull it. What moves?"|"Where can the loose corner go?"|"Which part is between? Which faces?"|
|2|"What would stop that?"|"Does any tight part fix the size?"|"Swing the facing pole. How often does it meet?"|
|3|"Shake it once more."|"Could a bigger frame keep all of these?"|"What does the next triangle get free?"|

For matching: "Which corner is widest in each?" → "Which side faces it?" → "Read both names in the same order."

## 10. Proof of learning

1. **The glass shop.** "How few lengths must you say?" Round: **1**. Square: **1**. Rectangle: **2**. "A rectangle whose two corner-to-corner lines are 50 cm. Enough?" **No:** 30 by 40 and 14 by 48 both fit. Reports `fewest`.
2. **One side, no place.** "Corners 40°, 60°, 80°. One side is 10 cm. How many different triangles?" **Three:** longest sides 10, 11.4 and 15.3. "What must you add?" **Which corner the 10 faces.** Reports `same-or-not`.

**A week later, words only.** "PQ is 8, QR is 7, corner P is 60°. Is PR settled?" **No: 3 or 5.** "Make QR 9. Now?" **Yes** (about 9.7). "△ABC ≅ △RPQ. Which side equals AC?" **RQ.**

## 11. The page and the words

**Rule Book: "Three, in the right places."** Three sides. Two sides and the corner between. Two corners and a side, if you say which. A square corner, the longest side and one more. Corners alone never fix the size.
Symbols: `△ABC ≅ △PQR`, so `AB = PQ`, `∠C = ∠R`. Example: their own wall.

**Opening question:** "This frame has six screws. Which three will stop it coming back wrong?"

**Words people type:** congruent, congruence, same triangle, identical, SSS, SAS, ASA, AAS, RHS, SSA, corresponding parts, CPCT, sarvangsam.

**"You can** tell which few measurements settle a triangle, and what follows without measuring."
