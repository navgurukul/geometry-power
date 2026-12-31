# g09 Can three sticks close?

Opened 24 December 2026. "(Extract)" means we read only an abstract or search summary.

## 1. What the research says

- **Most people have never met this.** Of 353 primary teachers in Mexico City, 46% said all five sets of lengths would close. Only 40% refused 4, 4, 10; only 19% refused the flat 8, 5, 3 ([Alatorre](https://weizmann.elsevierpure.com/ws/portalfiles/portal/112548564/re_PME36_Vol2_PV2012.pdf)). Good: large, but adults in one city.
- **Free building hides the rule.** Twelve 14-year-olds picked near-equal sticks, so nearly all closed. Some then wrote "consecutive numbers make a triangle". Some refused sets that do close, because nobody swung the sticks ([Türnüklü](https://educationandscience.ted.org.tr/article/download/816/801)). Weak: tiny, but exactly our task.
- **Fix two, change the third.** Six pupils with 5, 8 and straws of 1–16 cm found both ends, 3 and 13. One first said "not less than 5"; others doubted 12, so wide at the top ([Yenil](https://files.eric.ed.gov/fulltext/EJ1398176.pdf)). Weak.
- **Straws can lie.** In the flat case they can be laid to look closed ([teachers' notes](https://annielawless.weebly.com/triangle-inequality-lesson-study.html)). Weak.
- **Nobody checks.** Forty of 43 trainee maths teachers passed a solved problem whose triangle had sides 2, 3 and 6. Only 26 noticed a wide corner facing a short side ([Gedik Altun](https://dergipark.org.tr/en/download/article-file/1318855)). Moderate.
- **The side *next to* the widest corner gets called longest** ([Virginia](https://www.doe.virginia.gov/home/showpublisheddocument/75319/639027783735000000), extract). Weak: no count.

We found no trial of the interactions below.

**So:** pin the ends, so only swinging is left; let sets fail early, at *both* ends; let code, not the eye, judge flat; ask "can this exist?". We changed the seed: two swinging sticks mostly show "too short"; one bending arm shows too far, too near and the widest corner in one pull. The seed lives on in `overlap`.

## 2. The big idea

**Two joined sides open only from folded shut to pulled straight, so the third side lies between their difference and their sum, and grows as the corner opens.**

The "oh!": a robot that reaches 13 cm cannot pick up a marble 2 cm from its own shoulder. An arm can be too long.

## 3. Wrong ideas

`p, q, r` as shown; `s≤m≤l` in order; `a, b` given, `x` unknown. Truth: `s+m>l`.

| id | Wrong rule | Example | What breaks it |
|---|---|---|---|
| `any-three` | always closes | 4, 4, 11 closes | Swing both. The tips stay 3 apart. |
| `flat-counts` | `s+m≥l`; both ends allowed | 2, 3, 5 closes | Nothing fits inside. The goat walks out. |
| `first-two` | `p+q>r`, one check | 9, 2, 4 closes; 2, 4, 9 doesn't | Same sticks, new order, new answer. |
| `must-match` | closes only if two are equal | 6, 12, 9 doesn't | Swing them. They meet. |
| `in-step` | closes only if each step in size is 2 or less | 6, 12, 9 doesn't; 2, 3, 5 does | One closes, one falls flat. |
| `no-near-end` | `0<x<a+b` | 9, 6: allows 2 | Fold the arm. It stops 3 away. |
| `between-only` | x from the shorter to the longer | 9, 6: refuses 12 | Open wide. A low roof is still a roof. |
| `next-to-it` | widest corner is the wider *end* of the longest side | 5, 8, 10: picks the corner facing 8 | Open the elbow. Which side grows? |

Row 3 is [Carnegie's](https://www.carnegielearning.com/shared/TX-SC/G6-Acc/AccG6_M01_T03_L01_TIG_Final.pdf); the rest follow section 1 (the limit 2 is ours).

**First question.** "Which sets will close?" In this order: 9, 2, 4 / 3, 2, 5 / 4, 4, 11 / 6, 12, 9. Truth: the 4th. `any-three` all; `flat-counts` 2nd, 4th; `first-two` 1st, 4th; `must-match` 3rd; `in-step` 2nd. **Then** 9 and 6: tap what fits from 2, 3, 5, 7, 12, 15, 17. Truth 5, 7, 12; `no-near-end` adds 2, 3; `between-only` keeps 7.

## 4. The signature interaction: The arm that can't scratch itself

**On screen (360dp).** Task line, 56dp. A 328dp square: a table from above, dusted with flour. A pin in the middle is the shoulder. A plain robot arm, 12dp a unit: upper bar 8 (96dp), lower bar 5 (60dp), a hand (24dp ring, 48dp touch). Marbles lie 2, 5, 9, 12 and 15 units from the pin, in different directions. Below, a strip from 0 to 16, 20dp a unit.

1. **Predict.** "Tap every marble it can't pick up."
2. **Reach.** Drag the hand. The elbow bends by itself; the hand wipes the flour. At the far marble the arm goes stiff: a buzz. At the marble *beside the shoulder* it folds double and stops 3 units short. The clean table is a ring with a hole.
3. **Tape.** A tape joins pin and hand; its length paints the strip. Straight, the bars lie end to end: `8 + 5 = 13`. Folded, the lower covers 5 of the 8: `8 − 5 = 3`.
4. **Flat.** At 3 and 13 there is no inside, so those ends become hollow dots: `3 < tape < 13`. Ease back to 12: the elbow jumps 29dp off the line. One spare unit is plenty.
5. **Crown.** Pull from 3 to 13. The elbow only opens. A crown sits on the widest corner; a dotted thread runs to the side it faces, which glows. Below 8 it is at the hand; at 8 two corners tie (72°); past 8 it hops to the elbow. The glowing side is always the longest. The word 'opposite' arrives.
6. **Sticks.** The robot fades. The tape hardens into a stick: 8, 5 and 10, tilted by `stage.pose()`. Swap any from a rack; the longest lies beside the other two, end to end: `10 < 8 + 5`. Last, 5 and 5: "What happened to the hole?" Gone: `0 < x < 10`.

Beats 1–4 make a first visit. **Without dragging:** `−1` and `+1` on the tape, ↺ ↻ to turn the arm; tap a marble and the hand goes as near as it can.

**Build notes.** Stop the hand by numbers, on the rim nearest the finger. Never snap a wrong set shut. The elbow keeps its side; a tap flips it to its twin (saved for g17). The hole is this idea alone: two lengths fixed, one free.

## 5. Ways in

1. **`reach`, "Why can't it reach?"** Section 4. HANDS, DISCOVER, SEE. Depth 1–3. First meetings, `no-near-end`, `between-only`. Evidence: Yenil's set-up; this version, a guess.
2. **`overlap`, "Lay two on the longest".** Pick the longest of three loose sticks. Push the others along it, one from each end: gap, touch or overlap. Lift the tips; chalk draws each swing. The overlap lets them rise. The phone lays them, then you, then only numbers. Two thumbs, or taps. GUIDED, SEE. Depth 1–2. For long pauses, `first-two`. Evidence: [fading](../research/pedagogy.md), moderate.
3. **`ring`, "Two bends, one ring".** A steel rod, 24 units (288dp). Slide two marks, bend, listen: closed rings, flat clunks. Ripples show it silently. Each try leaves a dot on a map of all tries; ringing ones fill a small upside-down triangle. "What spoils it?" Any piece of 12 or more. PREDICT, DISCOVER, PLAY. Depth 2–3. For quick, sure learners: only 55 of 253 whole-number pairs ring. Evidence: a guess.
4. **`trick`, "Draw it. I won't look."** Draw any triangle (`SketchPad`, or tap three dots). Crown its widest corner, and Ella, eyes covered, names the longest side. Try to beat her. Then swap: she tells three corners, you name the side. Near ties, inside `stage.gap`, count as equal. MAKE, PLAY, PREDICT. Depth 1–3. For makers, `next-to-it`. Evidence: a guess.
5. **`never-drawn`, "One of these was never drawn".** Four sketches, "not to size". One cannot exist. Say why: "can't reach", "lies flat", "wide corner, short side". Later the fault hides: sides 3 and 5, a base cut into 4 and 5. COMPARE, STORY, EXPLAIN. Depth 2–3. For fast, careless answers. Evidence: Gedik Altun shows the need, not the cure.
6. **`why-so`, "Nobody beats a straight line".** Tiles. *Reach:* AB is the shortest way from A to B (g01), so going through C is longer: `AC + CB > AB`. Another side gives the near end: `5 + x > 8`. *Crown:* AB is longer than AC. Fold AC onto AB; C lands short of B, at C′. Corner C′ equals corner C, yet is an *outside* corner of the little triangle left over, so it beats corner B (needs g08). EXPLAIN. Depth 3–4. For "but why?". Evidence: [de Villiers](../research/pedagogy.md). `Reasoner` has no "longer than" facts; check tiles in `Logic.kt`.

We found no honest use for tilt.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. Reach: 1 tap the marbles a robot can't reach, 2 the same with other bars, their lengths given in the question; 3 robot gone, work out both bars from the ring it wiped. Overlap: 1 pick which of four sets close; 2 saw the longest stick so all three close with least waste. Ring: 2 slide two marks, guess ring or clunk; 3 one bend is stuck, find the last ringing place to the right, then the left. Trick: 1-2 draw your own triangle and crown its widest corner; 3 order the sides of a covered triangle from its corners alone. Never-drawn: 2 which plain sketch cannot exist; 3 two triangles share an unnumbered side x, find the sketch where no length fits. Why-so: 3 drag C to make the way as short as possible; 4 swing CB into line with AC and prove it by corners.

## 6. The game: The Goat Who Liked Sugar Cane

**Goal.** You are the goat. Tonight the herder builds a pen from any three canes that close. Eat a few now, so that no three can.

**Rules.** A yard of 328 × 336dp. Four to seven canes, 3 to 15 hand-spans long (18dp a span), lie 48dp apart, unsorted, slightly turned. Tap to eat; you have just enough bites. "Night falls." If three close, they stand up round you: `4 + 6 > 9`. If not, his best three fall flat or gape, and you trot out.

**Checked yard.** 3, 14, 13, 10, 4, 6, two bites.

- Eat the longest, 14 and 13: 3 + 4 > 6. Penned.
- Eat the shortest, 3 and 4: 6 + 10 > 13. Penned.
- Eat **13 and 6**: 3 + 4 < 10, and 4 + 10 = 14, flat. Free.

The other 12 choices fail too. The secret: put them in order, then check only neighbours (held in 20,000 random yards).

**Making yards.** Draw canes at random; search every way to eat. Keep a yard if it needs exactly the bites given, has at most two answers, each leaving a flat three, and eating the longest or shortest fails. So each is solvable. In 1,000 yards a level none took over 100 tries; after 300, use the one above.

**Growth.** (1) 4 canes, 1 bite. (2) 5, 1. (3) 6, 2. (4) 7, 3. (5) *A cane blows in.* 2, 3, 10 lie safe. Which lengths up to 15 are safe to add? 1, 5, 6, 7, 13, 14, 15, by the same search. (6) *Grow your own.* From canes 1 to 13, keep as many as you can. The best is six, one set only: 1, 2, 3, 5, 8, 13.

**After a pen.** Change any bite; run again. Only the first night is evidence.

**Why guessing fails.** Random bites win 26%, 9% and 4% at levels 1, 3 and 4. At level 3 `flat-counts` and `must-match` never win; `in-step` wins 4%.

## 7. Problem families

Whole numbers. A bracket is 1 if true. Redraw if a wrong rule gives the truth.

| Family (depth) | Parameters and limits | Difficulty | Answer | Reveals |
|---|---|---|---|---|
| `will-it-close` (1–2) | spare `k=s+m−l`: 1…4 half the time, 0 a quarter, −1…−4 a quarter; lengths 2–20, shuffled | `.1+.3/(1+\|k\|)+.1(longest not last)` | closes if `k>0` | `any-three`, `flat-counts`, `first-two`, `must-match`, `in-step` |
| `third-stick` (2–3) | a≠b, 3–40; tap those that fit, give both ends, or count whole lengths | `.25+.1(ends)+.2(count)+.1(over 20)+.1(words only)` | `\|a−b\|<x<a+b`; count `2·min−1` | `no-near-end` (`a+b−1`), `flat-counts` (`2·min+1`), `between-only` |
| `widest-corner` (1–3) | sides 4–15, closing, 15% apart or more; or corners given, sides asked | `.15+.15(from corners)+.15(order all)+.15(words only)` | corner facing the longest side | `next-to-it` |
| `mend-it` (3) | a≤b, a+b≤c≤30; least whole length to replace a | `.45+.1(c>a+b)+.1(words only)` | `c−b+1` | `flat-counts` (`c−b`), `any-three` |
| `one-rod` (3) | rod L, 9–40, bent twice; greatest whole piece | `.5+.1(L odd)+.1(words only)` | `⌈L/2⌉−1` | `flat-counts` (`L/2`), `any-three` (`L−2`) |
| `two-doors` (3–4) | x shared by two triangles, sides a, b and c, d (3–12); each limits one end | `.6+.1(no figure)` | larger difference < x < smaller sum | `flat-counts`, `no-near-end` |
| `claim-check` (3–4) | three sticks close. All 1 longer: *always*. 1 shorter: *sometimes*. Doubled: *always*. Squared: *sometimes*. Any three, two equal: *sometimes* | `.6+.15(show a failure)` | as marked; code checks the example | `must-match` |

**Fair poses.** `will-it-close`: loose sticks at any slant, never a drawn triangle, which gives it away. `widest-corner`: any tilt; longest side level at most a third of the time. Draw true, except in `never-drawn`.

## 8. Parts of life

| Life | Thing | Size |
|---|---|---|
| SCIENCE | small factory arm | [225 and 175 mm](https://epson.com/For-Work/Robots/SCARA/Epson-Synthis-T3-All-in-One-SCARA-Robots/p/RT3-401SS): reaches 400, never nearer than 50; its elbow stops sooner, near 142 (our sum from a [141° limit](https://manualslib.com/manual/1903654/Epson-T3-Series.html?page=49), extract) |
| TRAVEL | Delhi, Agra, Jaipur, straight lines | 178, 223, 235 km (our sum from map positions) |
| BUILD | two 2.5 m poles as a tent front | feet under 5 m apart; at 3 m, 2 m high |
| FARM | three hurdles for a pen | 1.5–3 m* |
| MUSIC | triangle bent from one rod | rod 45–75 cm, each side under half* |

*Our estimates.

**Misleading.** Rope and elastic. Poles tied *across* each other. Ladders that slide longer. Winding roads. Fares: two cheap tickets may cost less than one.

## 9. Hints

| | Depth 1 | Depth 2 | Depth 3–4 |
|---|---|---|---|
| 1 | "Which stick is longest?" | "Which side has the hardest job?" | "Which one check covers the others?" |
| 2 | "Lay the other two along it." | "Fold the two shut. Then pull them straight." | "Say the rule for a different side." |
| 3 | "Is anything left over to lift?" | "At that exact length, is there an inside?" | "Could any way beat a straight one?" |

For corners: "Stand in that corner. Which side can't you touch?"

## 10. Proof of learning

No sticks, no strip. Report both as `third-stick`.

1. **The lost phone.** "Asif and Bela stand 500 m apart. Asif's phone says Rani is 180 m from him. Bela's says 250 m from her. Can both be right?" **No: 430 < 500.** "Asif's is right. How near, and how far, can Rani be from Bela?" **320 m, 680 m.** "At exactly 320, where is she?" **On the line between them.** Here the ends count: people may stand in line, a triangle may not.
2. **Four sticks.** "3, 4, 5 and one longer stick close into a four-sided shape. Its greatest whole length?" **11**; 12 lies flat. Answering 8 means only two were added.

**A week later, words only.** "PQ is 7, QR is 10, RP is 5. Widest corner? Narrowest?" **P (112°), Q (28°).** "Make every side 4 shorter. Does it still close?" **No: 3 + 1 < 6.**

## 11. The page and the words

**Rule Book: "Not too long, not too short."** Three sticks close only if the longest is shorter than the other two together. With two fixed, the third lies between their difference and their sum. The widest corner is 'opposite' the longest side.
Symbols: `a − b < x < a + b` (a the longer). Example: the learner's own last arm.

**Opening question:** "This robot can grab a cup 13 cm away. Why can't it grab one right beside it?"

**Words people type:** triangle inequality, three sides, sticks, third side, possible triangle, sum of two sides, longest side, biggest angle, opposite, range, tribhuj.

**"You can** tell if three lengths will close, how long a missing side could be, and which corner is widest."
