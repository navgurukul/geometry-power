# g20 Around and inside

"Extract": only an abstract or search extract was read. 'Edge' is perimeter; 'inside' is area.

## 1. What the research says

- **Cut a piece out, and people shorten the edge.** In Haryana 53.5% of class 5 did; 15.1% were right ([state study](https://cdnbbsr.s3waas.gov.in/s323d2e1578544b172cca332ff74bddf5f/uploads/2020/10/2020102019.pdf)). Strong.
- **The order of questions matters.** 107 students saw a rectangle with a corner cut away. Asked about the inside first, 90–91% then said the edge shrank too. Asked about the edge first and pushed to check, 84–85% saw it had not ([D'Amore](https://site.unibo.it/rsddm-dm/it/pubblicazioni/590-20area-20and-20perimeter-1.pdf/@@download/file/590%20Area%20and%20Perimeter[1].pdf)). Moderate: interviews.
- **Edges made of sticks are easier to compare,** and help with smooth ones later ([Babai](https://eric.ed.gov/?id=EJ1101321), extract). Moderate.
- **Drawing all rows and columns beat copying one tile along.** 54 children, random groups, about a week ([Cullen](https://par.nsf.gov/servlets/purl/10122861)). Moderate. Sweeping a length [helped one class see area grow](https://par.nsf.gov/servlets/purl/10311974). Weak.
- **Working backwards is hard.** A 20 cm wire makes a rectangle 4 cm wide. How long? 35.5% chose 5 (Haryana). Strong.

We found no good trial of "one rope, many fields".

**So:** ask about the edge first in teaching, the inside first in testing. Leave every row drawn. We changed the seed's soft rope to rods, which anyone can count.

## 2. The big idea

**The edge is a length you walk, the inside is rows you fill, and knowing one does not tell you the other.**

**The "oh!":** it got smaller, and its edge got longer.

## 3. Wrong ideas

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`grow-together`|edge changes as the inside does (same sign)|2 × 1 cut from a side of 6 × 4: "shorter"; truth 20 → 22|Push a side in. It needs two more rods.|
|`same-same`|equal edges, equal insides|5 × 4 and 7 × 2: "same"; truth 20, 14|Stretch the loop. Count rows.|
|`swapped`|`l × w` for edge, `2(l + w)` for inside|3 × 3 inside: 12; truth 9|Walk it, then rake it.|
|`written-only`|edge = sum of the numbers shown|6 × 4: 10; truth 20|The duck is not home yet.|
|`corner-once`|edge = squares on the rim: `2(l + w) − 4`|6 × 5: 18; truth 22|A corner square has two crusts.|
|`side-into-edge`|missing side = edge ÷ side|edge 20, side 4: 5; truth 6|Lay 4, 5, 4, 5. Two rods left over.|
|`join-adds`|joined edge = both edges added|5 × 3 beside 4 × 3: 30; truth 24|Two walls went inside.|
|`once-not-twice`|tiles = area × how many fit along 1 m|3 × 2 m, 20 cm tiles: 30; truth 150|Fill 1 m²: 5 rows of 5.|

Rows 1, 3, 6: Haryana (row 3: 42.2%). Row 2: 8 of 15 pupils ([Zainal](https://www.ejmste.com/download/profiling-cognitive-biases-in-primary-school-childrens-plane-geometry-a-dual-process-study-of-19565.pdf)). Row 5: [a classroom task](https://www.geogebra.org/m/wfhqfgje) (extract). Row 8: [a science guide](https://stem.org.uk/system/files/elibrary-resources/2022/03/How_I_teach_maths_in_Science_-_Clegg__Collins.pdf) (extract). Rows 4, 7: guesses.

**First question.** "A mat is 6 m by 4 m. A piece 2 m by 1 m is cut out of one corner. Its inside now? Its edge now?" In that order. 'Shorter' is `grow-together`; **the same, 20 m,** is true. Then: "18 rods make a 5 × 4 loop. Lay them again as 7 × 2. Does it hold as much?" 'The same' is `same-same`.

## 4. The signature interaction: Fold a corner in

**Place.** A sunny canal. Bamboo rods, 1 m each, float in a loop full of duckweed, a fish feed. ([Real farms](http://www.fao.org/4/i1141e/i1141e03.pdf) do this.)

**On screen (360dp).** Task line, 56dp. Water, 328 × 280dp, 40dp a metre. A 72dp shelf shows two *kinds* of amount: rods end to end in a line (10dp each); green squares in rows of five (12dp each). 48dp buttons.

1. **Edge first.** A 5 × 4 loop. "Push one corner in. Fewer rods, more, or the same?" Bet. The finger pushes the corner across its square. Two rods turn over like an envelope's flap, keeping their length. That square's green drifts off. Line: still **18**. Squares: 20 → **19**.
2. **How small can it get?** Keep folding. Twelve folds leave **8**, the least. (A few orders stick at 9 or 10: undo.) The line never moved.
3. **Push a side.** Back to 5 × 4. Push the *middle* of a side in. The loop tears; two rods fly in from the bank. Line **20**, squares **19**. "Smaller inside. Longer edge!"
4. **Stretch it.** Pull a short end out. The loop thins: 5 × 4, 6 × 3, 7 × 2, 8 × 1 hold **20, 18, 14, 8**.
5. **Walk it, rake it.** Trace the edge; a duck follows, dropping `5 + 4 + 5 + 4 = 18 m`. Pull a rake as wide as the loop: each metre leaves a drawn row, 5, 10, 15, 20. `4 × 5 = 20 m²`. Now the names arrive: 'perimeter', 'area'.
6. **Why (depth 3–4).** "Why does a fold keep the edge?" Each new rod faces an old one. "Why does 5 × 4 beat 6 × 3?" Stand one row of five at the end: three fit, two are left over.

First visit: 1, 2, 3, 5.

**Without dragging:** tap a corner or side, then "Fold in"; "Stretch"; "Walk"; "Rake".

**For the builder.** Keep a set of squares; rods lie wherever a square meets water. Fold only a square with exactly two rods, side by side, whose far corner touches no other rod. Push only a square with one rod, if neither far corner touches one. (28,828 cases tested.) Touch takes the nearest corner within 24dp.

## 5. Ways in

1. **`fold-corner`, "Fold a corner in".** Section 4. HANDS, DISCOVER, PREDICT. Depth 1–2. First meetings; `grow-together`. Evidence: D'Amore, Babai; moderate.
2. **`rake-rows`, "Five at a pull".** Rake a loop. Next, marks on two sides only: draw the missing lines, or tap the marks. Then two bare numbers. Last, half a pull: 5 × 2.5 = 12.5. One square metre takes 10 rows of ten 10 cm tiles. GUIDED, SEE, HANDS. Depth 1–2. For `swapped`, `once-not-twice`. Evidence: Cullen, moderate.
3. **`soft-sides`, "Twelve buns".** Set 12 buns on 6 × 4 spaces, 48dp each. Touching sides stay soft; open sides go brown. Bet before each: touching one bun adds 2 brown sides; two, none; three, −2. Fewest: **14**, in 3 rows of 4. Most, in one slab: **26**. All loose: 48. PLAY, COMPARE, PREDICT. Depth 2–3. For `join-adds`. Evidence: a guess.
4. **`one-line`, "All the ink you have".** The pen holds 600dp of ink. Draw a closed loop that holds the most (`SketchPad`); then the least. Bet first (`estimated(AREA)`). In 15dp squares, a 270 × 30 strip holds 36, a square 100, a circle 127. Or pull four posts on a band of that length. MAKE, HANDS, PREDICT. Depth 1–3. For people who draw. Evidence: drawing [reveals the inner picture](../research/pedagogy.md), weak.
5. **`one-question`, "Ask her one thing".** "My rectangular frame took 22 rods." Lay out the five it could be, 10 × 1 to 6 × 5. Ask one question. "Squares inside?" "24." Only **8 × 3**. In reverse, 24 squares could need 50, 28, 22 or 20 rods. EXPLAIN, DISCOVER, COMPARE. Depth 3. For quick workers. Evidence: a guess.
6. **`wrong-bill`, "Who wrote this bill?"** A 6 × 4 m roof needs lights round it and mats all over. One of two clerks made *your* likeliest slip. Say what he did, mend it (20 m, 24 m²), predict his next. STORY, EXPLAIN, COMPARE. Depth 2. For one wrong rule seen twice. Evidence: right beside wrong (see g13), moderate, other topic.

## 6. The game: Crust and Crumb

**Goal.** Cut one flat loaf, crisp at the rim and soft inside, so three people get exactly what they ordered.

**Rules.** 6 × 5 squares, 48dp each. Every order gives a length of crust and a number of squares. Draw two cuts along the lines, rim to rim or rim to the other cut; or tap dot after dot. Tap a bend to fold it over one square. Each plate gets one joined piece. **No counts show until you press *Serve*.**

**Checked loaf.** Kabir: crust 10, squares 9. Nani, who has few teeth: crust 2, squares 12. Mina: crust 10, squares 9.

```
KKNNMM
KKNNMM
KNNNNM
KNNNNM
KKKMMM
```

Kabir: crust 2 + 5 + 3 = 10; squares 2+2+1+1+3 = 9. Mina mirrors him. Nani: 2; 2+2+4+4 = 12. Straight cuts cannot do it.

**The thinking.** *Where a cut meets the rim* sets the crust. *How it bends inside* sets the squares. A fold away from the rim moves one square and no crust. So: crust first, then fold. The loaf has 22 crusts but 18 rim squares, so `corner-once` can never fill all three orders.

**Making loaves.** Split the rim into three runs, never inside a corner square. Grow each inwards until the loaf is full; read off the orders. So an answer always exists; *any* cut that fits wins. Keep it if whoever wants most squares wants least crust, everyone has at least 2 crusts and 4 squares, and straight cuts fail. 200 loaves (about 70 different) took at most 598 tries each; after 2,000, use this one.

**Growth.** (1) One cut, one order, 5 × 4. (2) Two orders. (3) As above. (4) Tins with a corner missing (22 crusts, 29 squares) or a notch (24, 29). (5) Fair shares, 6 × 6: crust 8, squares 12 each. Some orders are impossible, like crust 10, squares 7 (all shapes tried): say so. (6) Write orders for a friend; fill them first.

**After serving.** Each crust lies straight beside its order; squares stack. "Nani's plate: 4 crusts. She asked for 2." Fold, serve again. Only the first serving is evidence.

**Why guessing fails.** Of 60,000 random pairs of cuts, 0.02% filled a given set of orders. When luck got the squares right, the crusts matched 2% of the time. Sharing cake and icing *equally* is [an old puzzle](https://research.ibm.com/haifa/ponderthis/solutions/November1998.html) (extract); unequal orders seem new (a guess).

## 7. Problem families

A bracket is 1 if true; `tilt` is 0 to 1. Skip a wrong rule where it gives the truth; skip 4 × 4 and 6 × 3 (edge = inside).

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`bite` (1–2)|L 5–12, W 4–9; piece `a × b`, each 1–2, from a corner, a side (`b` deep), a hole (count its edge too), or a whole end (`a` wide)|`.15+.10(side)+.15(hole)+.15(how much?)+.05tilt`|edge: same; `+2b`; `+2(a+b)`; `−2a`|`grow-together`, not on ends|
|`rows` (1–2)|l 3–12, w 2–9|`.10+.10(marks only)+.20(no marks)+.20(a half metre)+.05tilt`|`l × w`|`swapped`|
|`walk` (1–2)|same; or a corner cut away, two sides unmarked|`.10+.10(squares drawn)+.25(unmarked)+.05tilt`|`2(l + w)`|`swapped`, `written-only`; `corner-once` if squares drawn|
|`holds-more` (2–3)|two rectangles, sides 1–20: same edge; longer edge, less inside; both more|`.30+.10(edge misleads)+.10(how much?)+.10(no figure)`|bigger `l × w`|`same-same`, `grow-together`|
|`missing-side` (2–3)|edge P 10–80, even, or area A; side a|`.30+.10(from edge)+.15(then the other amount)+.10(no figure)`|`P÷2 − a`; `A÷a`|`side-into-edge`, `written-only` (`P − a`)|
|`both-numbers` (3)|P and A; sides 2–15|`.50+.10(sides within 2)+.10(a side over 10)`|the one pair that fits|—|
|`joined` (2–3)|`a × s` beside `b × s`, 2–9; or n squares, t touching sides|`.35+.15(squares)+.10(no figure)+.05tilt`|`P₁+P₂−2s`; `4n − 2t`|`join-adds`|
|`tiles` (2–3)|floor 1–8 m; tile 10, 20, 25, 50 cm; or m² to cm²|`.40+.10(tile not 50)+.15(to cm²)`|`l × w × (100÷tile)²`|`once-not-twice`|

The game reports `both-numbers`, with `corner-once` when rim squares match the order. Difficulties are guesses. Formulas passed 20,000 random cases.

**Fair poses.** Any turn, any dent, up to eight times as long as wide, always to size. Drawn squares turn too. In `holds-more`, insides differ by `stage.gap(AREA)` unless sides are written.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|FARM|floating bamboo grid|about 5 × 5 m: 20 m, 25 m²; about 2.5 kg of duckweed a day (FAO: 100 g per m²)|
|SPORT|[kabaddi court, men](https://www.gktoday.in/kabaddi-basics-and-competitions/)|13 × 10 m: 46 m of line, 130 m² of mat|
|COOKING|flat loaf|30 × 25 cm (guess)|
|BUILD|lights against tiles|rooms 3–6 m|

**Misleading.** Fences with a gate or three strands. A "6.5-inch" phone is measured corner to corner.

## 9. Hints

- **Depth 1.** "Put a finger on the edge. Go all the way home." → "Did any rod leave?" → "How many fill one row?"
- **Depth 2.** "Is this asking you to walk or to fill?" → "Which sides have no number yet?" → "How many rows like that one?"
- **Depth 3–4.** "Could another shape have that edge?" → "Try a long thin one and a fat one." → "What went inside when they joined?"

## 10. Proof of learning

1. **Two forests (depth 3).** "At the same pace, it takes 4 hours to walk round Sal Forest and 5 round Teak Forest. Which is bigger?" **You can't tell.** "Draw two rectangles, 40 km and 50 km round, with Sal bigger." Any that fit: 10 × 10 (100 km²); 24 × 1 (24). Report `holds-more`. ([Old historians](https://fgh.perseids.org/read/latinLit/phi1002/phi001/perseus-eng2/1.10.40-1.10.41) got this wrong.)
2. **The folded page (depth 2).** "Fold a 30 by 20 cm sheet once, to 15 by 20. Its inside is half. Is its edge?" **No: 100 cm became 70, not 50.** Report `walk`.

**A week later, words only.** "Ravi swaps his 30 m by 30 m field for one 50 m by 10 m. 'Same fence, so it's fair.' Is it?" **No: 120 m both, but 900 m² became 500.**

## 11. For the app

- **Rule Book: "Walk it, or fill it".** "Perimeter is how far it is all round, in metres. Area is how much is inside, in square metres. One can grow while the other shrinks." `P = 2(l + w)`; `A = l × w`; `1 m² = 10,000 cm²`.
- **Opening question:** "You bite a biscuit. Now there is less of it. Is its edge shorter?" (Longer: 8 cm wide, round bite of radius 1.5 at the rim, 25.1 → 26.3 cm.)
- **Words people type:** perimeter, area, boundary, border, fence, square metre, sq ft, length into breadth, flooring, tiles, parimaap, kshetrafal.
- **You can** tell how far it is round a shape from how much it holds, and find both.
