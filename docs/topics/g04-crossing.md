# g04 When lines cross

Opened 24 December 2026. "(Extract)" means we read only an abstract or search summary.

## 1. What the research says

- **Choosing a reason beats more practice.** In an angle-rules tutor, one group also picked a reason for each step. In equal time they did half as many problems, yet matched the others on ordinary ones (60%, 59%) and beat them at "can this be known?" (59%, 41%) ([Koedinger](https://www.unh.edu/teaching-learning-resource-hub/sites/default/files/media/2023-05/itow-different-goals-imply-different-methods-koedinger-rau-mclaughlin.pdf)). Good; group sizes not given. Typing reasons was [no better than tapping them](https://chrisharrison.net/amyogan/files/AlevenFormativeClassroom.pdf) (46 students).
- **Tracing helps.** 72 pupils aged 11–13 studied solved examples. Finger-tracers got 3.0 of 4 new problems, the others 2.3 ([Yeo](https://www.ejmste.com/download/tracing-effect-in-the-worked-examples-based-learning-an-exploration-of-individual-differences-in-7717.pdf)). Moderate; one session.
- **People believe the drawing.** After a proof course, 56% of 389 students believed things that only looked true ([Cirillo](https://cadrek12.org/sites/default/files/Cirillo%20%26%20Hummer_2019.pdf)). Moderate; not a crossing. Trust straightness, the authors say, not sizes.
- **Two visible lines make it easy.** In Grade 6, 100% could match an angle to a road junction, 92% to scissors, 65% to a door ([White](https://merga.net.au/wp-content/uploads/DOCS/common/Uploaded%20files/Annual%20Conference%20Proceedings/1997%20Annual%20Conference%20Proceedings/RP_White_Mitchelmore_1997.pdf)). Moderate; 48 children each.
- **"On a line, so 180" is overused**, even at [two different points](https://www.thenational.academy/teachers/programmes/maths-secondary-ks3/units/geometrical-properties-polygons/lessons/securing-understanding-of-angles-from-ks2) or [across a gap](https://mrbartonmaths.com/are-these-angles-on-a-straight-line/). Weak: teachers' notes, no counts.

We found no trial of turning one line, and no counts of opposite-angle mistakes.

**So:** full lines first; a tapped reason for each number; many "not enough to know" cases. We dropped the scissors: White notes that their edges do not meet at the pivot.

## 2. The big idea

**A straight line gives every corner and its neighbour the same 180° to share, so where lines meet, a few corners decide all the rest.**

Discovery: you pull one end of a rope. At the far end, which you never touched, a lamp changes sides at the same instant. Oh! The corner across *has* to match.

## 3. Wrong ideas

| id | Wrong rule | Example | Experience that breaks it |
|---|---|---|---|
| `neighbour-equal` | neighbour of `a` is `a` | 50 → 50, not 130 | 5 and 5 lamps. That side has 18. |
| `across-adds` | across is `180 − a` | 50 → 130, not 50 | Pull: both corners grow together. |
| `line-anywhere` | two corners on a line always make 180: `180 − p` | one side holds 50, x, 70 → 110, not 60 | 5 + 11 + 7 is 23 lamps, not 18. |
| `bent-is-straight` | across is `a`, even if a rope stops at the post | in order 50, 130, x, 110 → 50, not 70 | Pull a cut rope. The twin stays behind. |
| `total-swapped` | 360 on one side, 180 all round | 80, 60, x all round → 40, not 220 | 18 lamps belong to nobody. |
| `reads-the-picture` | the drawn size, to the nearest 5 | 50 drawn as 70: neighbour → 110, not 130 | "Draw it true" redraws it. |
| `longer-arms` | of two corners across, longer arms means bigger | "bigger", not "same" | Stretch a rope. No lamp changes. |
| `shares-evenly` | splits what is left equally | one side holds 60, x, y → 60 each; truly unknown | The middle rope swings; all still fits. |

Rows 3 and 6 follow section 1, row 7 [g02's notes](../research/mistakes.md). The rest are guesses.

**First question.** A tilted crossing marked "not to size": one corner says 50 but is drawn 70. Ask the neighbour, then across. Truth 130, 50. `neighbour-equal` 50, 50; `reads-the-picture` 110, 70; `across-adds` 130 across; `total-swapped` 310 beside. **Then** row 4, drawn true, only 50 and 110 marked. Truth 70; `bent-is-straight` 50.

## 4. The signature interaction: Two lamps jump

**On screen (360dp).** A round pond at dusk, a 16dp post in the middle. 36 lamps of 10dp float on a ring of radius 124dp, 21dp apart, at 5°, 15°, 25°… So a rope on a ten hides none, and **lamps × 10 is the corner's size**. Rope ends are 24dp dots (48dp touch), 148dp out. Task line above; four 72 × 48dp number tiles below. Each corner's lamps have their own colour *and* shape.

1. **One rope.** Swing it. A lamp leaves one side as another joins at the far end. Always `180° | 180°`. "Can you give one side 19 lamps?"
2. **Two ropes.** Pull one end of the second. At each 10° *two* lamps jump together, one under your finger and one straight across. The first corner and the one across go 3, 4, 5; the others 15, 14, 13. "Which corners always agree?" Tap them.
3. **In the dark.** Three corners' lamps go out. One shows 40. Drag its tile to a neighbour: `180° − 40° = 140°`. Drag that *same* 140 to the next corner: `180° − 140° = 40°`. Light the lamps: they agree.
4. **Cut it.** Snip the second rope at the post and pull one half. Only one lamp jumps; the twins part, 40 and 70. "What is still true?" 180° on each side of the uncut rope, 360° all round. Swing the half back; it clicks when straight.
5. **Only lines.** Pond and lamps fade. Lines of unequal length stay, tilted by `stage.pose()`. Words arrive: 'linear pair' for neighbours on a straight line, 'vertically opposite' for corners across ('vertically' is about the vertex, the meeting point, not up and down).

Beats 1–3 make a first visit. **Without dragging:** `−10°` and `+10°` beside the chosen end; tap a tile, then a corner. Changes are spoken.

**Why only this idea.** A straight thing has two ends. The finger moves one; the other proves the rule.

## 5. Ways in

1. **`pond`, "Two lamps jump".** Section 4. HANDS, SEE, DISCOVER. Depth 1–2. First meetings. Evidence: [dragging](../research/pedagogy.md); this version, unverified.
2. **`level-wings`, "Bank the plane".** A wing line is fixed on the glass; the horizon stays level with your room (`rememberTilt`). Predict: "Left wing 20° under the horizon. The right one?" Then roll to 20. Later both wings bend up 5° and read 15 under, 25 over. PREDICT, HANDS. Depth 1–2. For movers. Rolls 5–25° ([route designers' limit](https://www.faa.gov/sites/faa.gov/files/about/office_org/headquarters_offices/avs/Hist_13-02-314.pdf)). Use `Tilt.turn` with the phone upright; without a sensor, a dial. Evidence: [matching movement](../research/pedagogy.md), mixed.
3. **`draw-to-order`, "Just one square corner".** Draw two straight lines (`SketchPad`) to fill an order: one corner about 60; then *exactly one* square corner; then 60, 60, 120, 120 in that order. The last two are impossible, and trying shows why: make one corner square and all four light up. Or turn a line by buttons. MAKE, DISCOVER. Depth 1–3. For doubters. Evidence: guess.
4. **`finger-trail`, "Follow the straight one".** Three roads meet. Trace a whole road; its half turn writes 180°. Trace the known corners; they are taken away. Next time the last line is yours; then all but the first; then alone. Tap a reason for each. Or tap both ends. GUIDED. Depth 2–3. For long pauses, many hints. Evidence: Yeo, Koedinger.
5. **`one-is-lying`, "One of these four is wrong".** A surveyor's note on a crossing says 65, 115, 65, 125. Lay any two neighbours on a straight bar: they fit or stick out. The bad one, 125, is in both misfits. Then three roads: 40, 75, 65, 40, 70, 65 (the 70). STORY, COMPARE. Depth 2–3. For quick solvers. Evidence: explaining right and wrong work helped [in algebra](https://par.nsf.gov/servlets/purl/10424283).
6. **`nobody-measured`, "Noticed, then proved".** Thales is said to have noticed it (extract); [Euclid proved it](https://mathcs.clarku.edu/~djoyce/elements/bookI/propI15.html). What settles a crossing nobody has measured: 500 measured ones, or a shared neighbour? Build it from tiles: `a + b = 180°`, `b + c = 180°`, so `a = c`. "Which tile breaks if a line bends?" The `Reasoner` accepts any true route. EXPLAIN, STORY. Depth 3–4. For right answers without reasons. Evidence: [an argument](https://sites.unipa.it/grim/21_project/21_charlotte_deVilliersPaperEdit.pdf) that proof should explain.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. pond: 1 swing one rope; 2 pull two ropes until one corner is twice its neighbour, then aim with only one corner lit. level-wings: 1 set a flag for the other wing; 2 open a fan over the top to it. draw-to-order: 1 draw 60° by eye; 2 try for exactly one square corner; 3 judge if four given sizes can be made. finger-trail: 2 follow a glowing road; 3 nothing glows, first carry a known corner to its twin. one-is-lying: 2 test neighbours on the bar; 3 find the two across that differ, then settle it with one go on the bar. nobody-measured: 3 do 500 matches settle the next; 4 which of two proofs goes round in a circle.

## 6. The game: Cut Before You See

**Goal.** It is dark. Every corner of the pond needs a winter cover, cut to its exact number before the lamps come on.

**Rules.** The plan shows the true order but **not the size**, and says so. Some ropes run right through; some stop at the post. A lantern hung on a hooked corner shows its number; you get just enough lanterns. Cut a cloth for every other corner. If your lanterns cannot settle it, say "It can't be told" and move one. The lamps come on and the cloths lie down: a gap, a ruffle or a perfect fit.

**Checked board.** Three full ropes, and one half rope between corners 5 and 6. Hidden: 50, 60, 70, 50, 20, 40, 70. Hooks on 1, 3, 4, 5, 7. Three lanterns.

- 1 and 4 are across; so are 3 and 7. Light 5 and one from each pair: 4 of the 10 choices work.
- Read 50, 70, 20. Then 4 = 50, 7 = 70, 2 = 180 − 50 − 70 = 60. Corner 2 faces 5 *and* 6, so 6 = 60 − 20 = 40. Total 360.
- Light 1, 4, 5 instead, and 50, 80, 50, 50, 20, 60, 50 fits too. The game draws both ponds.

**Making boards.** Pick directions in tens for `f` full and `h` half ropes, on different lines. Reject corners under 20, over 150 or of 90. Lanterns = `f + h − 1`: there are `f + h` directions, and turning the whole pond changes no corner. Keep hooks where some choice works, so every board can be solved, but from level 3 at most half do. Checked: the lantern rule held on 3,000 random ponds; 400 level-3 boards took at most 16 tries each (after 200, use the board above); all 630 bad choices tested had a second pond to show.

**Growth.** (1) Two ropes, one lantern. (2) Three ropes, two. (3) As above. (4) Four full, or three and two halves. (5) A square mark given, one lantern fewer. (6) Make a pond for Ella.

**Why guessing fails.** On level 3, random hooks and a random split of the rest of 360 won 0.5% of plays.

## 7. Problem families

A bracket is 1 if true. Degrees in fives. Redraw if a wrong rule gives the truth or two agree.

| Family (depth) | Parameters and limits | Difficulty | Answer | Reveals |
|---|---|---|---|---|
| `all-four` (1–2) | a 15–165, not 80–100; beside or across | `.05 + .1(beside) + .1N` | `180 − a`, or a | `neighbour-equal`, `across-adds`, `total-swapped`, `reads-the-picture`, `longer-arms`* |
| `one-side` (2) | m = 2–4 corners ≥ 15, one missing | `.15 + .1(m−2) + .1N` | `180 − sum` | `total-swapped`, `line-anywhere` (m > 2), `neighbour-equal` (m = 2) |
| `round-post` (2) | n = 3–5 corners ≥ 20, one missing | `.25 + .1(n−3) + .1(no full line) + .1(answer > 180)` | `360 − sum` | `total-swapped` (sum < 180), `line-anywhere`, `bent-is-straight` (n = 4) |
| `three-through` (3) | three full lines; neighbours p, q given; r = 180 − p − q; all ≥ 20 and different | `.4 + .15(ask r) + .1(ask two joined) + .1N` | p, q, r or `p + q` | `line-anywhere`, `total-swapped`, `neighbour-equal` |
| `half-rope` (3) | two full lines, corner a; a half line cuts s off W, which is a (across) or `180 − a` (beside); parts ≥ 15 | `.55 + .1(beside) + .1N` | `W − s` | `bent-is-straight` (W), `line-anywhere` (`180 − s`), `neighbour-equal` (s) |
| `times-bigger` (2–3) | a neighbour is k times the other; k in 2, 3, 4, 5, 8, 9, 11, 14 | `.4 + .1(k > 5) + .1(no figure)` | `180/(k+1)`, or k times it | `total-swapped` |
| `can-it-be-known` (3) | half known; half not: two points, a gap, a bent rope, two unknowns | `.5 + .15(not enough) + .1N` | number, or "not enough" | `line-anywhere`, `bent-is-straight`, `shares-evenly` |
| `reason-chain` (4) | a game pond with just enough given; 2–4 steps by `Reasoner.depth` | `.6 + .1(steps−2) + .1(reason for every step) + .1N` | number, and `straight`, `across` or `round` | the trap reason `looks` |

N: drawn not to size. *Asked as "same, bigger or smaller?"

**Fair poses.** Any tilt; pairs lie left and right as often as up and down. Unequal arms, 56dp or more. `crowded` only from `three-through` on. A bent rope is 15° or more off straight. "Not to size" figures say so, are 15° or more out, and keep lines straight.

## 8. Contexts

| Life | Thing | Size |
|---|---|---|
| TRAVEL | two roads | [60–90°](https://iowadot.gov/design-manual/chapter-6-geometric-design/6a-8-intersection-alignment-and-realignment) (US, extract) |
| TRAVEL | road over railway, India | [ordinarily 45° or more](https://law.resource.org/pub/in/bis/irc/irc.gov.in.039.1986.pdf) |
| BUILD | X-brace in a 90 × 200 cm frame | about 48° and 132° |
| COOKING | flatbread cut right across 2, 3, 4 times | 90°, 60°, 45° |
| SCIENCE | pinhole at half the height of a 5 m tree, 5 m away | 53° outside and inside |
| ART | rangoli with 4, 6, 8 full lines | 45°, 30°, 22.5° |

**Misleading.** Tongs, clock hands and `Form.CORNER` things stop at the pivot: a V has no corner across. On scissors, use lines through the screw.

## 9. Hints

| | Depth 1 | Depth 2 | Depth 3–4 |
|---|---|---|---|
| 1 | "Follow one rope from end to end." | "Which line runs straight through?" | "Which corners were you already told, in disguise?" |
| 2 | "How many lamps lie on one side?" | "Which corners lie on one side of it?" | "Does every line go right through?" |
| 3 | "Which of them do you know already?" | "What must they make together?" | "Find a corner that belongs to two straight lines." |

## 10. Proof of learning

No crossing is drawn.

1. **The solid pillar.** "You cannot get inside. A string held along one wall runs on past the corner, 68° from the other wall. How wide is the pillar's corner?" **112°.** "Do the same along the other wall. How wide is the gap between the two loose strings?" **112°.** Saying 68 first means `neighbour-equal`.
2. **Four paths from a well.** "Going round, the gaps are 118°, 62°, 112°, 68°. Does any path carry straight on?" **Paths 1 and 3:** 118 + 62 = 180. Not 2 and 4: 62 + 112 = 174. Report as `can-it-be-known`.

**A week later.** "Three straight sticks are tied at one point. Two corners side by side are 50° each. Going on round, the other four?" **80°, 50°, 50°, 80°.** "One stick snaps at the knot; half of it swings a little. How many corners change?" **Two.**

## 11. The page and the words

**Rule Book: "What one corner tells."** On one side of a straight line, corners make 180°. All round, 360°. Where two straight lines cross, corners across are equal: they share a neighbour.
Symbols: `a + b = 180°`, `b + c = 180°`, so `a = c`. Example: the learner's own last crossing.

**Opening question:** "Two tight ropes, one post, four corners. Measure one. How many do you know?"

**Words people type:** crossing, X, intersecting lines, vertically opposite, linear pair, straight line, 180, 360, round a point, missing angle, supplementary, scissors.

**"You can** find every corner where straight lines meet from just a few, say why, and tell when you don't know enough."
