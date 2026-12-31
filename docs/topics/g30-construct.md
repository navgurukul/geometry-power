# g30 Only a compass and a straight edge

"Extract": only a search extract was read. * = our estimate. 'Lath' is the straight edge; 'opening' is the gap between the compass legs. Learners practise without numbers; sizes are for builders.

## 1. What the research says

- **"It looks right" becomes the test.** In [one well-run class](https://jwilson.coe.uga.edu/emat7050/SchoenfeldGoodTchngBadRslts.pdf), steps were memorised and marked for accuracy. In related interviews, nearly a third of college students proved a fact, then began a construction by guessing against it. Weak to moderate: one class of 20.
- **False assumptions slip in.** Of [68 trainee teachers](https://dergipark.org.tr/en/download/article-file/651358) already taught the basics, 38% made valid parallels; 37% leaned on something not made true; 15% used the lath by eye. Some gave one reason: "I kept the opening the same." Moderate.
- **Steps without meaning vanish.** None of [86 ninth graders](https://dergipark.org.tr/en/download/article-file/1790910) could complete the steps for halving a corner. One wanted the line to the middle of the far side. Moderate; little practice likely.
- **Pins go in the wrong place.** [Examiners](https://qualifications.pearson.com/content/dam/pdf/International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-1h-pef-20260122.pdf) saw swings from the *ends of the arms*, and halving lines drawn for both arms. Weak: no counts.
- **One shape explains the steps.** [English guidance](https://www.ncetm.org.uk/media/3viclabl/ncetm_ks3_cc_6_4.pdf) hangs the halving and square-on constructions on the rhombus. Advice, not a trial.

We found no trial on phones. **So:** test each construction elsewhere, never for neatness; ask "why?"; teach one idea, not five recipes. Dragging gets a reason.

## 2. The big idea

**An opening kept the same is an equal length without a number, so where two equal swings cross is a place fair to both pins, and it stays fair wherever the pins go.**

**The "oh!":** open the compass as wide as you like. The crossing never leaves one straight line, which halves the gap exactly.

## 3. Wrong ideas

Gap `d`; openings `r1` from A, `r2` from B. Corner O, arms OX, OY.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`by-eye`|valid if it looks right *here*|middle dot by eye: works everywhere (only here)|Open the shutters.|
|`only-the-cross`|only the crossing is one opening away|taps C alone (every dot on the arc)|Carry the compass to other dots.|
|`arm-ends`|swings from X and Y, opening XY|corner 60°, arms 120, 60: 41° (30°)|Fold. One arm misses the other.|
|`far-side-middle`|line from O to the middle of XY|same: 19° (30°)|Lengthen one arm: only the line moves.|
|`two-halvers`|line from O to where the arms' halving lines meet|same: 0°, along the arm (30°)|Fold.|
|`always-meet`|equal swings always cross|d 12, both 5: cross (never)|Close the legs.|
|`change-between`|openings may differ; still halfway|d 12, 7 and 9: at 6 (4.67)|Widen one compass alone.|
|`must-be-gap`|only opening `d` works|d 12, both 7: fails (works)|Pull both wider.|

Rows 1, 3–5: section 1. The rest are guesses.

**First question.** Five patterns for halving a corner with unequal arms. "Which will still be right in every window?" An exact line without arcs (`by-eye`); equal marks, equal swings (true); rows 3, 4, 5. **Then**, as bars beside a gap of 12: 7 and 7, 5 and 5, 7 and 9. "Does the line through the crossings halve the gap?" Yes; they never meet; no. The last three rows miss one each.

## 4. The signature interaction: No two windows match

**Place.** An old palace whose stone window screens, *jali*, need new patterns. Even [a museum's matching pair](https://www.metmuseum.org/toah/works-of-art/1993.67.2) differs by about 1 cm in width (extract). You work on paper for one window, without a ruler. Rehana, the cutter, then does **exactly what your hands did** in the others.

**On screen (360 × 600dp).** Task line 56dp. Paper 328 × 328dp; marks A and B, 150dp apart, posed. Three shuttered windows, 100dp each. Buttons 48dp: *Lath*, *Open the shutters*. A brass compass with two 48dp knobs.

1. **By eye.** "Put a dot where all three gaps will match." It looks good. *Open the shutters.* Rehana put your dot the same way from A each time, but the gaps are 110, 190 and 230. Three crooked triangles of light. "She copied your hand. Your hand gave no reason."
2. **Take, carry, swing.** Pull from A to B: the legs lock. This opening is *taken*. Put the pin on A and pull the pencil round. The finger may wander; the pencil can't. `AC = AB` writes itself along the arc. Carry the compass to B: `BC = AB`. The arcs cross at C. Lay the lath: `AB = BC = CA`. Shutters: three perfect patches.
3. **Pull them wider.** A compass at each mark, openings locked together. "Where will the crossing go?" Bet: a curve, a slant, a straight line. Pull a pencil leg. The crossings leave a chalk trail, **dead straight**. Close the legs: the arcs kiss exactly halfway. Closer: they never meet. Two crossings and a lath are enough: `AM = MB`, 'square-on'. Widen one compass alone, and the line slides off the middle.
4. **Fold.** The paper folds along the line and A lands on B. The four equal openings glow: a rhombus (g11).
5. **The corner.** Two unequal arms. "Find the line that folds one arm onto the other." Shutters and *Fold* judge. What works: pin the corner, swing across both arms: two fair marks. Then beat 3 again.
6. **Square-on.** From a dot off a line, or on it: swing, get two fair marks, beat 3. (On the line, open wider first, or the arcs only kiss at the dot.) **"Make two fair marks. Then find a place fair to both."** One recipe, every job.

First visit: 1–3.

An opening set on bare paper is *guessed*: dashed arc. Rehana keeps its size, so in a wide window arcs may not meet: "too short here".

**Without dragging:** tap two marks, then one to pin; *Swing*; `−` and `+` to open.

**Builder.** A by-eye dot is `free`. A guessed opening is `circle(name, centre, r)`; a taken one is `copy(…, 0.0)`, then `circle(name, centre, through)`. `copy` also states a corner, so give `Reasoner` only your own `SameLength` facts. Judge with `Figure.verdict`, off the main thread: any true route passes. Judge a guessed opening only where its arcs meet: "more than half" is fair.

## 5. Ways in

1. **`every-window`, "No two windows match".** Section 4. HANDS, PREDICT, DISCOVER. Depth 1–3. First meetings, `by-eye`, `must-be-gap`. Evidence: [live figures](../research/pedagogy.md), strong; this one, a guess.
2. **`pinholes`, "Whose arc is this?"** Six pinholes, four arcs. Set the pin in a hole, touch an arc, swing. The pencil follows it or drifts off. Which hole made which? SEE, COMPARE, PREDICT. Depth 1–2. For `only-the-cross`. A guess.
3. **`dark-window`, "Which step broke it?"** Two windows bright, one dark. Tap the first step that goes wrong; change it. The fault is the learner's own likely one. COMPARE, EXPLAIN. Depth 2–3. For quick, careless hands. Evidence: studying errors [helps a little, g = 0.14, more with explanations](https://fis.tu-dresden.de/portal/en/publications/a-framework-for-learning-from-erroneous-examples-and-metaanalysis-of-empirical-research%28113f115d-59d4-43c3-b1c8-52c3c97b0b40%29.html) (extract).
4. **`light-table`, "Put paper on your phone".** Two marks glow, 200dp (3 cm) apart. Copy them onto thin paper laid on the screen. **Lift the paper off before using anything sharp.** No compass? Two holes in card, two pencils. Make the halving line, lay it over the true one, then fold along it. Touch sleeps meanwhile. No paper? Use the strip on screen. MAKE, HANDS. Depth 1–3. For makers. A guess.
5. **`rusted`, "The compass that won't open".** A [tenth-century book for craftsmen](https://www2.kenyon.edu/Depts/Math/Aydin/Teach/Sp24/128/GeometryNeededbyCraftsmen.pdf) used a compass with one fixed opening. Yours is stuck at 3; the gap is 10. Step in once from each end: 4 is left, same middle, and 3 is over half of it. STORY, DISCOVER, PLAY. Depth 3. For sure learners, `always-meet`. A guess.
6. **`arcs-pay`, "Every arc is a promise".** Tap an arc: it hands over a fact, `OP = OQ`. The next two: `PR = QR`. OR is shared. SSS, so `∠POR = ∠ROQ`. Then: "Now invent a square-on line." GUIDED, EXPLAIN. Depth 3–4; needs g17. For "but why?". Leave `HALVING_LINE_BACK` out of the `Reasoner`, or the proof is one step. Schoenfeld shows the need, not the cure.

No honest use for tilt.

## 6. The game: One Recipe, Every Window

**Goal.** Each window has the same marks, differently placed, and a speck of gold. Find one recipe whose strokes cross on the gold in **every** window.

**Rules.** Tap a window to work on it. *Trying* is free: take an opening, pin a mark, see if the pencil touches the gold. Real strokes (swings or laths) are few, and show in window 1 alone. Openings are taken from marks. Crossings become marks. Then *Open the shutters*.

**Checked board, two strokes** (dp from top left).

|Window|A|B|C|Gold|AB|BC|Gold–A|Gold–C|
|---|---|---|---|---|---|---|---|---|
|1|140, 120|90, 240|220, 240|270, 120|130|130|130|130|
|2|90, 210|60, 125|210, 50|240, 135|90|168|168|90|
|3|250, 60|130, 150|172, 212|292, 122|150|75|75|150|

In window 1, four recipes look perfect. Window 2 splits them: the gold is as far from A as **C is from B**, and as far from C as **A is from B**. So: *pin A, opening BC; pin C, opening AB.* Of 66 pairs, only this works.

**Making boards.** Scatter 2 or 3 marks, 64–230dp apart; with three, two gaps are equal in window 1, to tempt. A random recipe's last crossing is the gold, so every board is solvable. Search all recipes. Keep a board if the gold needs every stroke and is 30dp from any mark, at most two recipes win, and the rest miss by 10dp somewhere; with three marks, at least one fits window 1 only. Level 2 took at most 92 draws, level 4 282. Stop at 1,000; use the board above.

**Growth.** (1) Two marks, two strokes: a warm-up. (2) Three marks, two strokes. (3) Two marks, four strokes; gold halfway. (4) Three marks, three strokes. (5) Square-on feet, four strokes. (6) Hide your own gold; the phone hunts for a shorter recipe. (5–6 untested.)

**After a miss,** threads join crossing and gold. Change a stroke; reopen. Only first tries are evidence.

**Why guessing fails.** Random strokes win 33% at level 1, then 1.5%, 0.3%, 0.1%. Trusting window 1 alone wins 39% at level 2, 24% at level 4. [Euclidea](https://euclidea.xyz/en/faq) states the goal and counts moves; here you discover the goal. We found none like it.

## 7. Problem families

A bracket is 1 if true.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`on-arc` (1–2)|6 dots; 2–4 at distance r, others off by `gap(LENGTH)`|`.1+.15(short arc)+.1(crowded)`|dots with `d = r`|`only-the-cross`|
|`lay-off` (1–2)|openings p, q; n steps on (2–5), m back (0–3); `np > mq`|`.1+.05(n+m)+.1(m>0)`|dot at `np − mq`|slips: one step short|
|`will-they-meet` (2–3)|bars r1, r2, d, 15% clear unless exact|`.2+.15(r1≠r2)+.2(exact)`|2 if `\|r1−r2\| < d < r1+r2`; 1 at either end; else 0|`always-meet`, `must-be-gap`|
|`where-cut` (3)|as above, meeting; nearer A, B or halfway? Square-on?|`.35+.2(r1≠r2)+.1(words only)`|`(r1² − r2²) ÷ 2d` past the middle; always square-on|`change-between`|
|`holds-everywhere` (2–3)|step pictures, 2–6, true or from section 3|`.3+.05(steps−2)+.2(looks right here)`|`verdict` is `Always`|`by-eye`, rows 3–5, `change-between`|
|`make-it` (2–3)|equal sides, halve a gap or corner (40–70°, long arm 1.8–2.4 × short), square-on|`.35+.1(strokes−2, at most 3)+.15(corner)`|any figure whose `verdict` is `Always`|same five|
|`missing-swing` (3)|one step hidden; choose pin and opening|`.4+.15(opening differs)`|every choice that makes it hold, by search|`arm-ends`, `must-be-gap`|
|`arc-facts` (3–4)|2–3 arcs; which facts, which triangles?|`.55+.1(steps, at most 3)`|`Reasoner.follows`|`by-eye`|

The game reports `missing-swing`. Judge corners by *pins used*: a wrong line may be only 6° off. **Fair poses:** any tilt, level at most a third of the time; every crossing on the paper.

## 8. Parts of life

- **ART:** jali, about 186 × 131 cm.
- **SCIENCE:** a cord tied to two pegs, its middle pulled tight to each side: [Kātyāyana's](https://vishvasa.github.io/vedAH_yajuH/vAjasaneyam/sUtram/kAtyAyanaH/shulba-sUtrANi/sen_bAg_commentary) north–south line, now in [India's Class 7 book](https://www.teachoo.com/27451/5773/Construction-Methods-in--ulba-S-tras/category/Construction-Methods-in--ulba-S-tras/).
- **FARM:** mango trees 10 m apart in equal-sided triangles; [rows 8.66 m apart](https://agritech.tnau.ac.in/horticulture/horti_orchard%20management.html).
- **BUILD:** square-on from a wall: marks 1 m each side, 1.5 m cord, crossing 1.12 m out.*
- **TRAVEL:** sailors [walk dividers](https://casualnavigation.com/how-to-measure-distances-on-a-nautical-chart/), set to 5 miles, along a chart.

**Misleading.** A compass that shows north. Stretchy string. Tape measures.

## 9. Hints

- **Depth 1.** "Which gaps must match?" → "Can the compass carry one?" → "Where are *all* places that far from A?"
- **Depth 2.** "Which are your two fair marks?" → "Did the opening change on the way?" → "Would it still work if B moved?"
- **Depth 3–4.** "Which step has no reason?" → "What does each arc promise?" → "Which four openings are equal?"

## 10. Proof of learning (never practised)

1. **The pond (depth 2–3).** "Two posts stand 24 m apart. The pond between them reaches 10 m out each way. Mark the square-on line through the middle, staying dry. Which rope: 10, 12 or 20 m?" **20.** 10 never meets; 12 only touches, in mid-pond; 20 crosses 16 m out, on land. Reports `will-they-meet`.
2. **The lath is lost (depth 3).** "Swings only. Mark the dot straight beyond B, as far as A is before it." **Opening AB. Swing round B. From A, step along that ring three times.** Three equal-sided triangles make 180°. Reports `make-it`.

**A week later, words only.** "A and B are 12 cm apart. Swing 7 cm from each; join the crossings. Where does the line cut AB?" (**The middle, square-on.**) "7 from A, 9 from B?" (**Square-on, but nearer A.**) "5 from each?" (**They never meet.**)

## 11. For the app

- **Rule Book: "Equal swings, no numbers".** "Every place on an arc is one opening from its pin. Join two places fair to both ends: the line halves the gap, square-on." `AC = BC`, `AM = MB`, `⟂`.
- **Opening question:** "Every window in this wall is a slightly different size. How can one set of instructions, with no numbers, fit them all?"
- **Words people type:** construction, practical geometry, compass, rounder, straightedge, perpendicular bisector, angle bisector, equilateral triangle, 60 degree angle, midpoint, prakar, rachna.
- **You can** halve any gap or corner and make a square-on line with no numbers, and say why it works.
