# g08 Three corners of a triangle

"(Extract)": we read only an abstract or search summary.

## 1. What the research says

- **"Bigger triangle, bigger total" is a real belief.** Balacheff calls it common among French seventh graders ([paper](https://openjournals.libs.uga.edu/tme/article/download/1803/1711)). Moderate; no counts.
- **Adults have it too.** If two corners keep their size but move apart, what of the third? 407 adults online did no better than chance; many said it grows ([Hart](https://www.biorxiv.org/content/10.1101/183152.full)). Good. Among 125 children, most under ten said that when two corners grow, so does the third ([Hart 2022](https://par.nsf.gov/servlets/purl/10316356)). Moderate.
- **Measuring leaves doubt.** A Rajasthan pupil doubted that the corners really make 180 "when you measure them" ([CLIx](https://clix.tiss.ac.in/wp-content/uploads/2017/11/Analysing-Geometry-Learning-CLIx-Maths-2.pdf)). The teacher had no answer. Weak: one story.
- **Outside corners come late.** In Haryana's class 8, only the [top tenth](https://cdnbbsr.s3waas.gov.in/s323d2e1578544b172cca332ff74bddf5f/uploads/2020/10/2020102019.pdf) could reliably find one, given the other two. Strong.
- **Tracing solved examples helps.** Of 52 pupils learning triangle geometry, tracers did better on new problems (d = 0.78) ([Ginns](https://eld.bl.uk/catalog/100031094445_0x000001), extract). Moderate.
- **Tearing convinces but [does not prove](https://www.open.edu/openlearn/mod/oucontent/view.php?id=83403&section=3.2).** We found no trial comparing tearing, measuring and turning.

**So:** break the size belief, make the total exact, meet the outside corner on day one. We break off *two* corners, not three: they fill the gap beside the third, so one act shows both facts. Walking round is g13's; free turtle walking [may not help angle ideas](https://link.springer.com/article/10.1007/BF00304265) (extract).

## 2. The big idea

**The gap beside any corner of a triangle is exactly filled by the other two corners, so all three always share one half turn.**

The "oh!": pull the triangle thin, wide or tiny. No gap ever opens.

## 3. Wrong ideas

Corners `a`, `b`, `c`. The outside corner at `c` is `180 − c = a + b`.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`bigger-more`|true value × size factor `k`|50, 60, sides doubled: third 140, not 70. Half a pane: total 90|Grow the pane, or cut it: two pieces still fill the gap.|
|`all-grow`|when `a` gains `p`, `c → c + p`|50, 60, 70; 50 opens to 60: third 80, not 60|Lean one pole; watch the top.|
|`about-180`|three corners fit if they make 175–185|62, 55, 60: "yes"; truth no|The frame will not shut: 3° gapes.|
|`others-equal`|`(180 − a) ÷ 2`, ignoring `b`|40, 60: 70, not 80|Lay one corner on the other.|
|`two-make-90`|the two unknown corners make 90|80 and two equal: 45, not 50|Put both 45s in the gap: 10° stays bare.|
|`stops-at-sum`|gives `a + b`|40, 60: 100, not 80|100 fits outside, not inside.|
|`wraps-round`|outside corner is `360 − c`|c 80: 280, not 100|Run the side on. The gap stops there.|
|`next-door`|outside is `c + a`|40, 60, 80: 120, not 100|Try it: 20° sticks out.|

Rows 1–3: section 1. Rows 4 and 5: seen in New Zealand ([77.5](https://arbs.nzcer.org.nz/resources/working-out-angles-iii), [45](https://arbs.nzcer.org.nz/resources/working-out-angles)), row 7: [a teacher's notes](https://mrbartonmaths.com/is-this-an-exterior-angle/). No counts. Rows 6 and 8: guesses.

**First question.** A tilted pane marked 35 and 65. The third corner? Truth 80; `stops-at-sum` 100; `others-equal` 72.5 or 57.5. Then the outside corner there. Truth 100; `wraps-round` 280; `next-door` 115 or 145. Then: "Sides twice as long. The third corner: bigger, smaller, same?" `bigger-more` says bigger.

## 4. The signature interaction: No gap left

**On screen (360dp).** A glazier's bench in daylight, 328 × 360dp. A brass rule, 12dp thick, carries the 170dp side of a coloured glass pane and runs 110dp on, past corner C. Beside C, between pane and rule, is a bare notch, 48dp deep. Corners: A 50, B 70, C 60. `stage.pose()` turns it all. Below: one task line, 48dp buttons.

1. **Bet.** "Break off the *other two* corners. Will they fill this notch?" Tap *no*, *exactly*, *too big*.
2. **Break.** Pull A's tip. After 12dp it snaps off as a 48dp piece with one ragged edge. A white dot marks the true corner. The piece rides 56dp above the finger.
3. **Fit.** Bring its dot to C; it clicks within 24dp. Push the ragged rim to turn it round the dot. A magnet closes the last 4°. A fits unturned; 70° is still bare. B needs a half turn. The notch is full. (Either order works.)
4. **Read it.** Numbers rise off the glass: `50° + 70° = 120°`. The rule glows: `120° + 60° = 180°`. "The gap outside a corner is as big as the other two together."
5. **Try to spoil it.** The pane is whole again; live copies stay in the notch. Drag B anywhere 30dp or more above the rule. "Make a gap." Nobody can. Does it work at the other corners?
6. **Why (depth 3–4, after g05).** Replay both journeys. A *slid* along the rule, so its free edge still points the way AB does. B made a *half turn* about the middle of BC, so its edge does too. Both lie on one line: no gap, no overlap. Now the names 'corresponding', 'alternate', ∥. Before g05, `one-cut` gives the why.

**Without dragging:** tap a corner, tap the notch; buttons "5°" and "half turn"; arrows move B by 8dp.

**Builder:** shown degrees must add to 180. Round two; the third gets the rest. Rounding all three shows 179 or 181 a quarter of the time.

## 5. Ways in

1. **`fill-notch`, "No gap left".** Section 4. HANDS, DISCOVER. Depth 1–2. For first meetings. Evidence: [hands-on work](../research/pedagogy.md), moderate; this version, a guess.
2. **`phone-turns`, "Three turns of the phone".** Hold it up like a mirror. A pane hangs still in the room: the picture turns back by `Tilt.turn`. An arrow fixed to the phone lies along one side. Bet which way up it ends. Turn until it lies on the next side; it slides to the far corner; turn on, the same way; once more. The phone is upside down: 50, 110, 180. A thin pane? The same! Unwrap `turn`: it jumps at ±180. No sensor: a dial. PREDICT, SEE. Depth 1–3. For movers and `about-180`. Evidence: matching movement, mixed; a phone, unverified.
3. **`lean-poles`, "Two poles that never meet".** Two bamboo poles stand square on the ground: 90, 90, no top. Lean one in by 20°: twenty beads leave its foot for the top. 70, 90, **20**. Lean the other by 35°: 70, 55, **55**. Lean one *out*: 110, 40, **30**. Now pull the feet apart, leans unchanged. "The top: bigger, smaller, same?" This pays g05's debt. PREDICT, EXPLAIN. Depth 2–4. For `all-grow` and `bigger-more`. Evidence: Hart for the need; the trade is [Clairaut's, 1741](https://www.geogebra.org/m/uwbkdqxg) (extract).
4. **`one-cut`, "Half the glass, half the total?"** Bet each half's total. A rectangle has four square corners, 360°. Cut it corner to corner: twins, 180° each. Now any pane: cut square-on from its widest corner. Two square-cornered panes, 360° together; take away the two square corners at the cut: 180°. STORY, COMPARE, EXPLAIN. Depth 2–4. For doubters. Evidence: Balacheff for the clash; the rest, a guess.
5. **`pick-two`, "You pick two. Who picks the third?"** Draw two sides up from a line (`SketchPad`); a cloth hides where they meet. Draw the top corner you expect. The cloth lifts and the real one lies over yours; judge with `estimated(ANGLE)`. Then order "two corners over 90": they never meet. MAKE, PLAY. Depth 1–3. For quick, sure learners. Evidence: Hart *tested* people this way; that it teaches is a guess.
6. **`trace-one`, "One pane at a time".** A lead-lined window with three to five triangles. Trace the triangle in use; the rest go pale; find a number; tap its reason. Watch one, finish one, do one alone. SEE, GUIDED. Depth 3–4. For crowded figures. Evidence: Ginns.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. fill-notch: 1 bet with letters only; 2 gap told in degrees; 3 cut the missing piece for a covered corner. phone-turns: 1 where it points at the end; 2 how far it turns in all; 3 two corners hidden, set a dashed arrow for two turns, then name the hidden corner. lean-poles: 2 lean poles that never meet; 3 make a clouded top exactly N°; 4 only the leans are told, find the top. one-cut: 2 half of a sheet; 3 which corner can be cut square to the far side; 4 any cut, find the unknown total T. pick-two: 1 draw two sides, no numbers; 2 the same with degrees; 3 top told, draw two equal ground corners. trace-one: 3 watch one; 4 no numbers, choose which two corners to measure.

## 6. The game: Cut to Order

**Goal.** Cut one pane so that every order slip gets its piece, with nothing left.

**Rules.** The pane's corners are stamped. Each slip names two corners of a piece; size does not matter. A cut runs from a corner of any piece to the far side. Set the cutter in steps of 5°. Where it lands shows "?". Pencil in all cuts, then snap. Any plan that fills every slip wins.

**Checked board.** Pane **60, 40, 80**. Two cuts. Slips: **50 & 90**, **35 & 85**, **55 & 95**.

- Hidden third corners: 40, 60, 30. So the pane's 40 and 60 stay whole, in slips 1 and 2.
- Cut the 80, taking 50 beside the 40. It lands at 180 − 40 − 50 = 90 ✓. Left: 60, 30, 90.
- Cut that 90, taking 35 beside the 60. It lands at 85 ✓, and on the other side at 60 + 35 = 95, with 55 and 30 ✓.
- Trap: 10 off the 60 corner also makes slip 1, but leaves 80, 10, 90.

Of 2,178 plans, only this one works.

**Making boards.** Pane corners 40–100, all different, in fives. Cut at random, keeping corners 20–130 and sides 48dp or more on a 300dp pane. Slips hide the pane's own numbers where possible. At two cuts, keep a board if only one set of pieces fits. It starts from its answer, so it is always solvable. 550 boards took 12 tries at most; after 200, use the one above.

**Growth.** (1) One cut, corner chosen, whole slips. (2) One cut, any corner. (3) As above. (4) A slip gives an *outside* corner. (5) The pane has a blank stamp. (6) Three cuts, any number of answers. (7) Write slips for Ella; the phone counts the ways.

**After the snap.** Pieces rise into a window. A misfit shows a bare wedge: "10° short". Move a line; snap again. Only first snaps are evidence.

**Why guessing fails.** On 400 boards, random plans won 0.06%; using only the slips' numbers, 0.6%. Players *told* where to cut, but judging angles by eye, won 15% with a 5° error, 4% with 10° (usual for adults, g03).

## 7. Problem families

A bracket is 1 if true; `tilt` is 0 to 1. Whole degrees. Redraw if a wrong rule comes within 5 of the truth.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`third-corner` (2)|a ≠ b, 20–120; c 15–130|`.10+.10(not fives)+.10(one over 90)+.10tilt+.15(no figure)`|`180−a−b`|`stops-at-sum`, `others-equal`|
|`outside-corner` (2–3)|a, b 20–110, c ≥ 15; or `e`, `a` given|`.25+.15(back)+.10(spare number)+.10(not fives)+.10tilt`|`a+b`; back `e−a`|`wraps-round`, `next-door` (spare number), `stops-at-sum` (back)|
|`trade` (1–2)|a gains p 5–25, b changes q −20…20; or sides × 2, 3|`.20+.20(both move)+.10(ask number)`|`c−p−q`; sides: same|`all-grow`, `bigger-more`|
|`share-rest` (2–3)|a 20–140; the others equal, d apart (10–40), or one m times the other (2–4)|`.35+.15(apart)+.20(times)+.10(words only)`|`(180−a−d)/2`; `(180−a)/(m+1)`|`two-make-90`; `others-equal` if not equal|
|`can-it-be` (2–3)|three corners, 0, ±2–4 or ±20–30 off 180; or two corners|`.30+.20(2–4 off)+.10(not fives)+.10(two only)`|yes exactly if they make 180; two: under 180|`about-180`|
|`cut-total` (1–2)|pane cut in shares ½, ⅓, ¼; ask one piece, both, or the two new corners at the cut|`.15+.20(both)+.15(at the cut)+.10(not half)`|180, 360, 180|`bigger-more`|
|`cut-lands` (3)|pane 35–100; x taken off c beside a|`.45+.10(wide side)+.10(no figure)+.10tilt`|`a+x`, or `180−a−x`|`stops-at-sum`|
|`window-chase` (3–4)|`Riddles.make`, 2–4 steps; `straight`, `across`, `triangle`, `outside`|`.55+.12(steps−2)+.10(reason each step)`|by `Reasoner`|`others-equal`; trap reason `looks`|

Script, main forms of all but `cut-total` and `window-chase`: 31–79% of draws kept, difficulties .10–.75. The game reports `cut-lands`.

**Fair poses.** Any tilt, upside down, blunt, or thin down to 15°; sides run on either way. `crowded` only in `window-chase`. Drawn true, or marked "not to size". No accidental equal corners: they reward `others-equal`.

## 8. Parts of life

|Life|Thing|Corners (°)|
|---|---|---|
|BUILD|roof end 8 m wide, 30° slopes, 2.3 m high|30, 30, 120|
|FARM|corner plot, sides 40, 50, 60 m|41, 56, 83|
|COOKING|toast, 10 cm square, cut corner to corner|45, 45, 90|
|SPORT|pennant 25 cm wide, 50 cm long|76, 76, 28|
|TRAVEL, SCIENCE|give-way sign, 75 cm sides; prism end, 25–50 mm|60, 60, 60|

`Form.TRIANGLE` with matching slopes: bottom corners are `atan(2h ÷ w)`. No honest MONEY use.

**Misleading.** Pizza slices, samosas and pine trees lack straight sides. A struck triangle is open. On a globe the total is *more* than 180°: g38.

## 9. Hints

- **Depth 1.** "Which two corners could move next to this one?" → "Put one in. Is any bench still bare?" → "What must the last piece fill?"
- **Depth 2.** "What do all three make?" → "How much do the two you know use up?" → "Is your corner inside, or outside beside it?"
- **Depth 3–4.** "Trace a triangle where you know two corners." → "Does a side run straight on?" → "Which corner belongs to two triangles?"

## 10. Proof of learning

No notch, pane or colours.

1. **The drone (words only; depth 2).** "It flies straight, turns left 110°, flies on, turns left 130°, and flies straight home. How sharp is the corner between its first path and its last?" **60°.** (Inside corners 70 and 50; or 110 − 50.) Report as `outside-corner`.
2. **The five tips (depth 3).** A five-pointed star of five straight lines, drawn true. Four tips in order: 30°, 40°, 35°, 45°. The fifth? **30°.** Its small triangle's other corners are outside corners: 40 + 45 = 85 and 30 + 35 = 65; 180 − 85 − 65 = 30. Report as `window-chase`.

**A week later.** "A pane has corners of 48° and 67°. The third? A copy is twice as big: what do *its* corners make? Run a side on past the 67° corner: how wide is the gap?" **65°; 180°; 113°** (48 + 65).

## 11. For the app

- **Rule Book: "Two fill the gap of the third."** "An outside corner is as big as the two far corners together. All three make 180°, at any size." `∠A + ∠B + ∠C = 180°`.
- **Opening question:** "Break two corners off a three-sided piece of glass. Will they fill the gap beside the third?"
- **Words people type:** triangle, angle sum, 180, missing angle, third angle, exterior, outside angle, interior opposite, find x, tribhuj, trikon.
- **You can** find any corner of a triangle, inside or outside, from two others, and say why.
