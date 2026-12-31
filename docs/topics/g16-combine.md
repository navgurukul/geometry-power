# g16 One move after another

"Extract": only an abstract or search extract was read. * = our estimate. Numbers checked by script.

## 1. What the research says

- **Two flips get called a flip.** In a 2022 UK exam, a shape was flipped over x = 2, then x = 6 ([Q18](https://pmt.physicsandmathstutor.com/download/Maths/GCSE/Past-Papers/Edexcel/Paper-3H/QP/Nov%202022%20QP.pdf)). Few found the slide; many said another flip; some slid 4, not 8 ([examiners](https://qualifications.pearson.com/content/dam/pdf/GCSE/mathematics/2015/exam-materials/1ma1-3h-pef-20230112.pdf)). Moderate: a national exam, no counts.
- **Asked for one move, people give two,** and symmetrical shapes hide wrong answers ([older examiners](https://pmt.physicsandmathstutor.com/download/Maths/GCSE/Topic-Qs/Edexcel/Set-2/Geometry-and-Measures/Higher/Properties-and-Constructions/Reflection%20(H).pdf)). Same strength.
- **Let the finger hold the move, not the shape.** About 100 Grade 6 pupils played a moves game. Handling the *move* taught more than dragging the *shape*, most of all when help faded ([summary](https://graphicsinterface.org/wp-content/uploads/gi1999-5.pdf)). Moderate: one study, its makers' own game.
- **Undoing in the same order** [caught almost everyone out](https://nrich.maths.org/5331/solution?nomenu=1) on a puzzle site. Weak.
- **"Forward" gets muddled when the walker has turned.** [146 children aged 5–7](https://par.nsf.gov/servlets/purl/10438348). Weak here.
- **Order comes late.** One [five-level scheme](https://files.eric.ed.gov/fulltext/EJ1238359.pdf) puts combining at 3, order and undoing at 5. Theory.

**So:** move the lines, never the last dancer; show the middle copy, then fade it; use figures with no symmetry; *feel* order early, explain it late. We found no count of "order never matters". We changed the seed: matching by the shortest list is [an old idea](https://boxer-project.github.io/boxer-literature/papers/CaEL/8.%20Microworlds%20as%20Representations%20(Laurie%20Edwards,%201995).pdf) with [living cousins](https://symmetryscramble.web.illinois.edu). A little lives in `fix-photo`.

## 2. The big idea

**Moves done one after another add up to one move, set by their order and by the gap or angle between them.**

**The "oh!":** tie two mirror lines together and drag them. The middle copy runs about; the last one never moves.

## 3. Wrong ideas

`a`, `b` are `Move`s; the truth is `a then b`. Pole O (0, 0).

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`order-free`|answers `b then a`|dot (1, 0): 4 right, then a quarter turn left round O: (4, 1); truth (0, 5)|Two walkers, same cards, other order: they part.|
|`flips-stay-flip`|any flip in the list → turned over|two flips: scarf in the left hand; truth right|Count hands down the row.|
|`gap-once`|slides by the gap, turns by the angle|x = 2, then x = 6: 4 right; truth 8|Pull a line 1 step. She goes 2.|
|`undo-same-order`|undoes `a`, then `b`|undo row 1 from (0, 5): (5, 4); truth (1, 0)|The photo comes back upside down.|
|`turns-cancel`|turns adding to 0 leave it in place|quarter right round O, quarter left round (4, 0): stays; truth: 4 right, 4 down|Two poles, one chair.|
|`own-right`|after a turn, "right" turns too|dot (2, 0): quarter left, then 3 right: (0, 5); truth (3, 2)|"Towards the gate" does not turn with you.|
|`one-corner-enough`|a slide that lands one corner is the move|A (1, 1), B (1, 4) go to (−1, 1), (−4, 1): "2 left"; truth: quarter left round O|A lands. B misses.|

Rows 2–4 and 6: section 1. Row 7: [notes on university work](https://www.maths.dur.ac.uk/users/anna.felikson/Geometry/Geometry23/feedback1-2.pdf). Rows 1 and 5: our guesses.

**First questions.** (1) Lines at 1 and 4 cross a strip from −7 to 7. A dancer at 0 is copied over 1, then the copy over 4. Where is the last one, and which hand holds the scarf? Truth 6, right. `gap-once` 3; `order-free` −6; `flips-stay-flip` left hand. (2) Dot (2, 0): 3 towards the gate (right), then a quarter left. Truth (0, 5). (3) The cards swapped. Truth (3, 2). Missing both: `order-free`. Missing only the third: `own-right`.

## 4. The signature interaction: Make the last one move

**Place.** A dance floor from above. Bina is Asha's mirror copy over ribbon 1; Chand is Bina's over ribbon 2.

**On screen.** Task line 56dp. Floor 328 × 328dp, 20dp a step. Dancers 40dp: head, nose, arms, a gold scarf marked R or L. Ribbon 1: plain, one knot. Ribbon 2: striped, two knots. Grips 48dp. Below: a 48dp strip; 48dp buttons *Tie*, *Cross*, *Swap*.

1. **Three hands.** Tap the floor: Asha walks, the others follow. "Asha's scarf is in her right hand. Chand's?" Bet. Right, left, **right**.
2. **Pull ribbon 2.** Ribbons stand at −4 and 0; Asha at −6, Bina −2, Chand 2. "Pull it one step. How far will Chand go?" Bet, pull: two. The strip writes itself under the finger: `gap 4 → slide 8`, `gap 5 → slide 10`.
3. **Tie.** A thread joins the ribbons. "Now make Chand move." Drag both, 1½ steps either way. Bina runs from −5 to 1. **Chand stands at 2.**
4. **Cross.** The ribbons lean and cross at a peg in mid-floor; Asha is 5 steps out. Swing the end of ribbon 2: `40° → turn 80°`. Tie and swing: Bina circles, Chand stands.
5. **Swap.** Copy over ribbon 2 first. A pale Chand lands 80° the *other* way. "Can both Chands share a spot?" Swing until they do: ribbons square-on (or lying together). The strip: `1 then 2 ≠ 2 then 1`.
6. **A third ribbon.** Dev's scarf is in his left hand. "Could one slide or turn take Asha to Dev?" Never. Now lay ribbons until the last dancer fills a chalk outline, anywhere. Never more than three.

First visit: 1–3. **Without dragging:** tap a ribbon, then ‹ › (half a step) or ↺ ↻ (5°).

**Build.** `Move.flip(…) then Move.flip(…)`; animate with `part`. Ribbons snap to half steps and 5°. A copy off the floor: an arrow at the edge. `stage.pose()` turns the whole floor, so say "towards ribbon 2", never "right". Later, hide Bina.

## 5. Ways in

1. **`still-last` "Make the last one move"** HANDS, SEE, DISCOVER. Depth 1–3. Section 4. First meetings, `gap-once`. Evidence: the moves game; tying is a guess.
2. **`be-third` "Dance her part"** HANDS, PREDICT. Depth 1–2. Asha's path is shown. Draw *Chand's* (`SketchPad`, or tap one of four); then all three dance over your line. Side by side: the same path. Crossing at 45°: a quarter turned. Try it beside two friends. For restless hands, `flips-stay-flip`. Evidence: [fitting movements](../research/pedagogy.md) helped insight, moderate.
3. **`meet-or-part` "Same two cards"** STORY, COMPARE, PREDICT. Depth 1–3. A drill ground with a pole and a gate. Two walkers start on one spot, same two cards, opposite order. Bet *meet* or *part*. Then write cards that always meet: two slides; two turns round one pole; a flip and a slide along its line. For quick, sure people; `order-free`, `own-right`, `turns-cancel`. Evidence: [predict, then see](https://pmc.ncbi.nlm.nih.gov/articles/PMC8642250/), moderate.
4. **`fix-photo` "Who spoiled this photo?"** PLAY, GUIDED. Depth 1–3. A sign says FRUIT, but someone tapped *Turn* and *Flip*. First turn the real phone (`Tilt.turn`, or ↺ ↻): if no turn makes it read, it was flipped. Mend it in the fewest taps (three at most). Next, undo the log *Flip, Turn*. *Flip, Turn back* leaves it upside down. One log is undone for you, the next half, then none. For `undo-same-order`. Evidence: section 1; [fading](https://link.springer.com/doi/10.1007/s11251-009-9107-8) (extract).
5. **`print-twice` "Print it twice"** MAKE, PLAY, DISCOVER. Depth 1–2. Press a wooden leaf block on cloth. Shift or turn it (↺ ↻ by 15°), press again. **Two prints fix one move, and the phone repeats it for ever:** a border, or a ring. "Make a ring of exactly 8." (Turn 45°, or 135° for a star.) Use the reverse-cut block second (blocks can't turn over): footprints or, straight across, just two prints. For makers. Evidence: a guess.
6. **`always-three` "Is there always a way?"** EXPLAIN, GUIDED. Depth 3–4. Two same-shape triangles, dropped anywhere. Ribbon 1, halfway from A to A′: A lands. Ribbon 2, halfway from B's copy to B′, *must pass through A′*. Why? A′ is equally far from both. Now C is home, or its mirror twin over A′B′: ribbon 3. Needs g10. For people who ask "but always?". Evidence: [examples that show the searching](https://link.springer.com/article/10.1007/s11858-008-0105-0) (extract).

## 6. The game: Before the Drums

**Goal.** A harvest dance. Someone moved the ribbons; the last dancer misses her mark. Make **one change** before the drums.

**Rules.** Floor 13 × 13 crosses, 24dp apart. Ribbons: upright, level or at 45°, numbered. One change: **push** a loose ribbon, up to 3 steps by halves (slanted ones by wholes); **swap** two numbers; or **take one away**. Nailed ribbons can't be pushed. You see where all stand now, and the mark: spot, facing, scarf hand. Planning shows only the ribbon. Tap *Drums*: they run on one by one.

**Read the miss.** Wrong hand: the *number* of ribbons is wrong. Wrong facing: no push can mend it. Only the spot wrong: push, by half the miss.

**Checked board.** Asha (0, 5). Ribbon 1: upright, x = −1, loose. Ribbon 2: y = x, nailed. Ribbon 3: upright, x = 2, loose. Now: (−2, 5), (5, −2), (−1, −2). Mark (−1, 2), same facing, same hand: she is 4 too low.

- Ribbon 3 moves her only left and right.
- Push ribbon 1 right: Bina goes right twice as far. Ribbon 2 turns "right" into "up". Ribbon 3 leaves "up" alone.
- 4 up needs a push of **2 right**: (2, 5), (5, 2), (−1, 2). Home.
- Push the whole 4: (−1, 6), now 4 too *high*.

Of 25 changes only one works.

**Making boards.** Draw ribbons and a leader; everyone needs her own spot on the floor. List every change; as the mark, pick an ending that exactly one reaches. So it is always solvable. Of 7,500 boards the slowest took 59 tries; after 300, use the one above.

**Growth.** (1) Two side by side, push. (2) Slanted; swap. (3) Three, one nailed. (4) Take one away. (5) Four, two nailed. (6) You spoil a floor for Ella so that no push can mend it.

**After.** Home: drag Asha, and the row dances with her. A miss stays on view; change again. First tries are the evidence.

**Why guessing fails.** Random changes win 4–6%. Pushing by the whole miss won none of 4,766 boards. A quick search found none like it.

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is `look.tilt`.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`last-spot`|2–3 lines; gap ½–4 or angle 15–90°|`0.15+0.10(cross)+0.20(third)+0.15(middle hidden)+0.15tilt`|place and hand after `f₁ then f₂`|`gap-once`, `flips-stay-flip`, `order-free`|
|`one-for-two`|two moves; name the one|`0.35+0.10(turn)+0.15(two poles)+0.20(no picture)`|`a then b`|`gap-once`, `flips-stay-flip`, `turns-cancel`|
|`same-either-way`|two cards: does order matter?|`0.25+0.15(flip)+0.15(two poles)+0.15(no picture)`|`(a then b).same(b then a)`|`order-free`|
|`after-list`|dot in −6…6; 2–3 cards|`0.15+0.15(third)+0.15(turn, then slide)+0.15(flip)+0.10(no grid)`|the dot, moved|`order-free`, `own-right`|
|`take-back`|2–3 done; order the undo cards|`0.30+0.20(third)+0.15(a flip)+0.10(no picture)`|last first; accept any order whose total is `STAY`|`undo-same-order`|
|`fewest-flips`|two same shapes; how many flips?|`0.30+0.10(turned)+0.20(glide)+0.15tilt`|same place 0, `FLIP` 1, `SLIDE` or `SPIN` 2, `GLIDE` 3|`flips-stay-flip` (says 1)|
|`name-it`|two same shapes, lettered; name the one move|`0.25+0.20(turn)+0.30(glide)+0.10tilt`|`carry(from, to)`|`one-corner-enough`|
|`round-again`|one turn of d°, or two lines at d° in turn; how many till it closes?|`0.20+0.20(lines)+0.25(d doesn't divide 360)`|`360 ÷ gcd(360, d)`; lines `2 × 180 ÷ gcd(180, d)`|`gap-once` at 30, 45, 60°: 16 for 8|
|`mend`|a game floor|`0.25+0.10(lines−2)+0.10(nailed)+0.15(swap or take)`|by search|`gap-once`|

**Fair poses.** Any turn or size of the whole floor; never squash. Shapes with no symmetry, else accept every `carries`. Compare with `Move.same`: 270° left is 90° right. A true list of two gets "Yes. Can *one* move do it?"

## 8. Parts of life

- **PHONE:** a photo editor's *turn* and *flip*. **MUSIC:** lines 2 m apart* put the third dancer 4 m from the first.
- **ART:** block printing, 10 cm a press*. **SHOP:** ["half drop" wallpaper](https://www.selectedwallpapers.com/en/blogs/inspiration/wallpaper-pattern-repeat-explained-what-do-straight-match-half-drop-match-and-free-match-mean): repeats after 64 cm; the next strip starts 32 cm off.
- **NATURE:** footprints: a flip and a 70 cm* slide. **GAMES:** a kaleidoscope, mirrors at 60°, shows a ring of 6.
- **SCIENCE:** [two mirrors joined square-on](https://en.wikipedia.org/wiki/Non-reversing_mirror) show you as others see you (extract).

**Misleading.** Street directions are only slides, so order never matters. Glass mirrors copy one side only; ribbons copy both.

## 9. Hints

- **Depth 1.** "Which hand holds the scarf now?" → "Follow one dancer at a time." → "Move the ribbon a little. Who moves more?"
- **Depth 2.** "Where does the middle copy stand?" → "What stays the same when tied ribbons move?" → "Do the last thing first. Now go back one."
- **Depth 3–4.** "How many flips so far: odd or even?" → "Which place does neither ribbon move?" → "Once A is home, which lines leave it there?"

## 10. Proof of learning

No ribbons.

1. **The clear sheet.** A square clear sheet says F. Turn it over sideways, like a page, then again, bottom to top. "Which one turn, never lifting it, leaves F the same way up?" **A half turn.** "Sideways, then over the corner-to-corner line that rises to the right?" **A quarter turn, clockwise.** Reports `one-for-two`.
2. **Seven lines.** "I flipped a tile over seven lines, one after another. It lies exactly as it began." Can it be true? **No: its back is up.** Eight? **Yes: one line, eight times.** Reports `fewest-flips`.

**A week later, words only.** "Meena slides a stencil 4 cm right, then flips it over an upright line. Tara, from the same place, flips first, then slides. How far apart are they?" (**8 cm.**) "And over a level line?" (**The same place.**)

## 11. For the app

- **Rule Book:** "Two flips, lines side by side: a slide, twice the gap. Lines crossing: a turn round the crossing, twice the angle. Swap them and it goes the other way. To undo a list, start from its end. Same shape, same size, anywhere: at most three flips." Symbols: `gap g → slide 2g`, `angle θ → turn 2θ`. Picture: the learner's printed border.
- **Opening question:** "A dancer waves her right hand. Copy her in a mirror, then copy the copy. Which hand now?"
- **Search words:** combine, order, two reflections, double flip, transformation, composition, pattern, border, kaleidoscope, glide, footprints, undo.
- **You can** say which one move a list of moves adds up to, and when their order matters.
