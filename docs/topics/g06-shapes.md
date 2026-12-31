# g06 What makes it a triangle

Checked 24 December 2026. "(Extract)" means we read only an abstract or search summary.

## 1. What the research says

- **Indian children pick the look-alike.** In Haryana 21% of class 3 found the real triangle; 35% chose a false one with two slanting sides and a level base. In class 8, spotting a narrow, tilted one is listed as a skill of the top quarter ([Haryana](https://cdnbbsr.s3waas.gov.in/s323d2e1578544b172cca332ff74bddf5f/uploads/2020/10/2020102019.pdf)). Strong: state survey.
- **People refuse true ones and accept false ones.** Of 65 children aged 5–6, over 90% knew a neat one; at most half accepted turned, thin or uneven ones. About 80% refused a gap. **Only 3 of 65 refused one with rounded corners** ([Tsamir](https://link.springer.com/doi/10.1007/s10649-008-9133-5)). Moderate.
- **Adults do it too.** All of seven trainee teachers said "three-sided shape"; 4 accepted every triangle, 1 every hexagon ([Ward](https://www.itejournal.org/wp-content/pdfs-issues/fall-2004/ward.pdf)). Weak. Asked to draw one, 78 adults and 68 five-year-olds tended to draw it level, two sides alike ([Kalénine](https://archive-ouverte.unige.ch/unige:30073), extract).
- **Guided hunting beats being told.** Sixty children of 4–5 accepted 68% of odd triangles after guided play, 43% if told, 10% after free play. False ones were accepted about equally, 10–18% ([Fisher](https://templeinfantlab.com/wp-content/uploads/sites/2/2019/06/Fisher_et_al-2013-Child_Development.pdf)). Moderate.
- **Two comparisons do two jobs.** Triangle beside triangle helps people accept new ones; triangle beside *non*-triangle stops false ones ([Smith](https://doi.org/10.1007/978-3-319-11215-2_23), extract; ages 3–4). With 105 sixth graders, matched pairs of true and false parallelograms beat shuffled ones for knowing the definition, not for sorting ([Petty](https://mspace.lib.umanitoba.ca/bitstreams/4a47651a-733f-4211-8c7a-a34312f39e90/download)). Moderate.

**So:** take the look away first, show odd ones early, pair near twins, test soft corners. We changed the seed: before pulling, you read an edge you cannot see. No study found: unverified.

## 2. The big idea

**A shape gets its name from its edge, not its picture: a triangle is any closed path of three straight sides, however turned or stretched.**

Discovery: read by touch, a neat triangle and an upside-down splinter feel exactly the same. Oh! And the prettiest one fails.

## 3. Wrong ideas

| id | Wrong rule | Example | Experience that breaks it |
|---|---|---|---|
| `needs-level` | "no" unless its lowest side is within 10° of level | equal sides, turned 37° → "no" | Turn the phone until it looks right. The shape never moved. |
| `needs-fat` | "no" if the smallest corner is under 20° | 10°, 85°, 85° → "no" | Squash it. The tape changes only when it is flat. |
| `needs-match` | "no" unless all sides match | 45°, 60°, 75° → "no" | Pull a corner. Sides change; the tape does not. |
| `three-points-do` | "yes" to anything closed with three pointed places, sharp or soft | corners rounded by 22dp → "yes" | Go close: a soft corner opens into a curve. |
| `gap-is-fine` | "yes" to any three straight pieces | 28dp gap → "yes" | The tape never gets home. |
| `regular-only` | from 5 sides up, names it only if all sides and corners match | an L is "not a hexagon" | Pull a neat hexagon into an L. When did the name stop? |
| `skips-inner` | counts only corners that stick out: `n − inward` | L: 5, not 6 | The tape notches there too. |
| `letters-any-order` | reads letters like a page, top row first | P, Q above S, R → "PQSR", not PQRS | Walk P, Q, S, R: the path crosses itself. |

Rows 1, 2, 4 and 6: section 1. Rows 3 and 5: [ARB notes](https://arbs.nzcer.org.nz/resources/triangle-or-not). The last two: our guess.

**First probe.** Six 104dp shapes: "Tap every triangle." (a) equal sides, level; (b) the same, turned 37°; (c) 10°, 85°, 85°, level; (d) 45°, 60°, 75°, level; (e) *a*, soft corners; (f) *a*, a gap in one side. Truth: abcd. Rows 1–5 give acd, abd, ab, abcde, abcdf: all different. **Then** an L: "How many corners? What is its name?"

`looks` map: `tilt`, `noBase`, `upsideDown` → `needs-level`; `thin` → `needs-fat`.

## 4. The signature interaction: The hole in the cloth

**On screen (360 × 600dp).** A flag maker's table. Task line, 56dp. A cloth, 328 × 328dp, with a round hole 72dp across. Its 48dp knob hangs 64dp below the hole's centre, clear of the finger. Below: a tailor's tape, 40dp; three empty word slots, 48dp; buttons. Shapes keep 40dp from the cloth's sides and top, 90dp from its bottom.

1. **Read.** "Something lies under here. Follow its edge." Pull the knob; within 24dp the hole clings to the edge and shows only the stretch you are on. Each straight piece prints one bar, **always 28dp, however long it was**. Each corner prints a notch, with a tick you feel (`rememberBuzz`; [no permission needed](https://developer.android.com/develop/ui/views/haptics/haptic-feedback)). Back at the start, a ring: home.
2. **Words light.** Home lights `closed`. If nothing bent, `straight` lights. The third bar lights `3 sides`.
3. **Bet, then lift.** A neat triangle, a splinter, a four-sided shape: "Two fit your tape. Which is it?" The cloth slides off: the splinter, 14°, 22°, 144°, 240dp long, 37dp high, point down. The words close up into 'triangle'.
4. **The pretty one.** A second cloth. Lift it: level, all sides alike. But every notch came out *soft*: the edge bends there, so `straight` stays dark.
5. **Pull.** Cloth gone. Drag any corner of a live triangle (`Board`, 48dp grips). "Make it look as little like a triangle as you can." The picture goes wild; the tape stands still, until all three stand in one row: "Flat. Nothing inside."
6. **Break it.** Three tools: *bend* a side, *snip* a corner, *add* a corner. Each puts out one word. Keep adding: 'quadrilateral', 'pentagon', 'hexagon'.
7. **Letters.** A, B, C drop onto the notches as you pass: `△ABC`. Start elsewhere, or go back: BCA, ACB. All six orders walk the same edge. With four corners, only 8 of 24 do.

First visit: beats 1–4. The finger can follow only what the definition names: the tape has no place for length, tilt or size.

**Without dragging.** `Next bit` steps the hole along; arrows move corners; tap a tool, then a side. Spoken: "straight, corner, straight…"

**Builder:** draw no dots on corners; they hide whether a corner is sharp.

## 5. Ways in

1. **`by-touch`, "What is under the cloth?"** Section 4. HANDS, PREDICT, DISCOVER. Depth 1–2. First meetings. Evidence: Fisher, for the hunt; the hole is a guess.
2. **`where-stop`, "Where does it stop?"** Narrow a neat triangle (slider). "Stop when you would no longer call it a triangle." Then turn it (dial). No stop is wrong; its look goes to `Sight`. The tape never changed. Now stand the phone up and turn it like a wheel until the odd one looks right (`Tilt.turn`, or the dial). SEE, PREDICT. Depth 1. For `needs-level`, `needs-fat`. Evidence: unverified.
3. **`draw-three`, "Not that one again".** Draw a triangle (`SketchPad`, or tap three dots). Now one as different as you can. Another. Ella says what never changed: "All three sit on a level side." MAKE, PLAY. Depth 1–2. For good spotters. Evidence: Kalénine shows the need, not the cure.
4. **`one-thing-wrong`, "Two that nearly match".** Near twins; just one is a triangle. Slide one over the other, circle where they part, pick the failed word. Watch one, finish one, do one. COMPARE, GUIDED, EXPLAIN. Depth 2. For `three-points-do`, `gap-is-fine`. Evidence: Smith, Petty.
5. **`go-closer`, "The world is not so sharp".** A flag, a road sign, a samosa and [the ringing kind, open at one corner](https://en.wikipedia.org/wiki/Triangle_(musical_instrument)), under a ×1 to ×20 slider. **Corners: go close.** A sharp one never changes; a soft one curves. **Sides: stand back.** Close up, even a bent side looks straight. STORY, SEE, DISCOVER. Depth 2. For "what for?". Evidence: a guess.
6. **`fewest-words`, "She does exactly what you say".** Give Ella words: `closed`, `straight`, `3 sides`, `3 corners`, `sides match`, `level`. In one line that never crosses itself, she draws the strangest thing that obeys. Add words until only triangles are left; then drop some. Three shortest lists work: closed + straight + 3 sides; closed + straight + 3 corners; straight + 3 sides + 3 corners. (An open path of three sides has only two corners.) PLAY, EXPLAIN. Depth 3. For askers of why. Evidence: a guess.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. by-touch: 1 = follow the edge of a hidden splinter, then pick which of three it was; 2 = read an unseen shape with inward corners and name it while still covered. draw-three: 1 = draw any triangle, then ones unlike it; 2 = Ella says "Every triangle ..." and you break it with one drawing, or say nobody can. fewest-words: 3 = give Ella words until only triangles come; 4 = four words already work, say which can never go, then find another short list. where-stop (only depth 1), one-thing-wrong and go-closer (only depth 2) speak to one depth each, so their first task does not vary.

## 6. The game: One Flag from the Cloth

**Goal.** Cut one three-sided flag with every gold star on it and no stain.

**Rules.** Chalk lines cross a 328dp cloth. Choose three; the scissors follow them from crossing to crossing. Some bend. Some have a gap: scissors stop there, but a gap off their path does no harm. Tap a line, or the 48dp bead at its end; nothing previews. Then **Cut**.

**Checked cloth** (0–10 across and up). A (0, 8)–(6, 0), bent. B (0, 9)–(7.5, 0). C (10, 4)–(0, 8.5), gap from 4.7 to 3.7 across. D (5, 0)–(10, 9). E (6.5, 0)–(10, 5.5). F (10, 3.5)–(0, 7.5). G (10, 0.5)–(3, 10). Stars (4.5, 4.5), (6, 4), (6, 3). Stains (7.5, 2.5), (6, 1).

**Answer: B, D, F.** Corners (6, 1.8), (7.5, 4.5), (1.875, 6.75), of 69°, 83°, 28°. Of 35 choices, 9 close on the cloth; 5 hold all the stars. B, E, F takes in a stain. **B, C, D** looks right, but has the gap. **A, D, F** looks right, but one side is bent.

**Making cloths.** Start from the flag, posed by `stage.pose()`, and run its sides to the cloth's edge. Outside one side lay a bent line, outside another a gapped one, outside the third a straight rival; add a loose line. Put stars in the flag, a stain in every straight rival. Keep the cloth only if exactly one three works. It starts from its answer, so it can be solved. Our script made 1,322, none failing.

**Growth.** (1) Four sound lines. (2) Five, with a rival. (3) As above. (4) Eight lines, thin or upside-down flags. (5) Four-sided flags: tap lines *in walking order*. The same four give three paths: one plain, one with an inward corner, one crossing itself, which the scissors refuse (checked on 20,000 sets). (6) Lay your own stars; does just one flag fit?

**After a miss.** The tape prints up to the fault, a star stays behind, or a stain comes along. Change a line; cut again. Only the first cut is evidence.

**Why guessing fails.** Three random lines win 1 time in 35. Seeing every triangle round the stars, but not stains or faults, wins 21%; seeing stains too, 33%.

## 7. Problem families

`t`, `n`, `u`, `b` are `Look`'s tilt, thin, upsideDown, noBase. A bracket is 1 if true. Difficulties are guesses.

| Family (depth) | Limits | Difficulty | Answer | Reveals |
|---|---|---|---|---|
| `is-it` (1) | true: smallest corner ≥ 10°. False, one fault: extra corner (≤ 155°, 10dp deep), gap 14–40dp, bent side (≥ 8% of its length), soft corners (14–30dp) | true `.05+.1t+.25n+.1u+.1b`; false `fault+.1t`, `fault` = .2, .25, .35, .5 in that order | closed, 3 bars, nothing bent | first five |
| `what-broke` (2) | as above, or no fault | `.25+.5fault+.1(none)` | the word that failed, or "none" | `three-points-do`, `gap-is-fine` |
| `count-name` (2) | n 3–10; 0–2 inward corners, over 200° | `.1+.05(n−3)+.15(uneven)+.1inward+.1(name)` | n, or its name | `skips-inner`, `regular-only` |
| `letter-walk` (2) | n 4–6, letters shuffled; page order must fail | `.35+.1(n−4)+.1(inward)` | any of the 2n walks | `letters-any-order` |
| `draw-to-order` (2) | n 3–6 and one wish: no level side, point down, one corner inward | `.2+.1(n−3)+.2(inward)` | closed, n corners, wish kept | `skips-inner` |
| `three-lines` (2) | 4–8 lines, one answer | `.2+.07(lines−4)+.15(bent)+.15(gap)+.2n` | the three | `gap-is-fine`, `three-points-do` |
| `word-test` (3) | 2–4 of way 6's words | `.5+.1(lets others in)+.15(corners)` | "works", "lets others in", "keeps some out" | `needs-level`, `needs-match`, `gap-is-fine` |

`word-test` tries all 250 paths of one to six sides, straight or bent, open or closed, then the two look words. Skip double faults.

**Fair poses.** All. Longest side at least 90dp, shortest 16dp. For beginners, one hard look at a time. `crowded` only in `three-lines`. `read` mends soft corners and small gaps, so never accuse a finger drawing of either.

## 8. Contexts

**True:** BUILD roof end, 6–10 by 2–4 m; L-shaped room (hexagon), 3–6 m; nut, 10–24 mm. FARM corner plot, 20–50 by 15–40 m. SPORT pennant, 20–30 by 40–60 cm. ART, SHOP bunting flag, 15–20 by 20–25 cm. NATURE honeycomb cell, 5–6 mm.

**Misleading, only for `go-closer`:** COOKING samosa (puffed); TRAVEL road sign, PHONE play button (often rounded: unverified); MUSIC triangle (open); NATURE pine tree (ragged). `stage.thing(Form.TRIANGLE)` can return all of these: filter them. Say, "Geometry's word is stricter."

## 9. Hints

- **Depth 1:** "Start at a corner. Go round." → "Did you get back? What did you pass?" → "Would the tape change if you turned it?"
- **Depth 2:** "Test one word at a time." → "Go close to each corner. Stand back from each side." → "Which word would you cross out?"
- **Depth 3:** "Can you draw something silly that still obeys?" → "Which word would stop it?" → "Does that word shut out a real triangle?"

## 10. Proof of learning

No cloth, tape or chalk.

1. **The snipped corner (no figure).** "One straight snip takes one corner off a paper triangle. How many sides are left? From a five-sided paper? If eight are left, how many were there?" **4, 6, 7.** One corner goes, two come.
2. **Two windows.** Move and turn two paper triangles. "Give their overlap as many sides as you can. Could it have seven?" **Six (a star shows it); no.** Each of the six sides gives the overlap one side at most. (60,000 random pairs agree.)

**A week later.** "Straight sides of 2, 90 and 91 cm close up, point down. A triangle?" **Yes:** corners of about 1°, 60° and 119°. "Another is perfect, but one corner is soft. Which word fails?" **Straight.** "Draw a pentagon no book would print."

## 11. The page and the words

**Rule Book: "Ask the edge."** Closed. Straight. Three sides. Turned or thin, still a triangle. Name corners in walking order: `△ABC = △BCA`. 4 quadrilateral, 5 pentagon, 6 hexagon, 8 octagon. Example: the learner's strangest one.

**Opening question:** "Could you name something by touching only its edge?"

**Words people type:** triangle, 2d shapes, polygon, sides, corners, pentagon, hexagon, octagon, quadrilateral, closed figure, trikon, tribhuj, bahubhuj.

**"You can** name a shape by its edge, however it is turned or stretched, and spot a clever fake."
