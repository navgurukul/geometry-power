# g21 Cut, slide, compare

Checked 24 December 2026. "(Extract)" means we read only an abstract.

## 1. What the research says

We found no controlled trial of exactly this.

- **The height goes wrong when the shape leans.** Of 159 trainee teachers, 28% joined the tip to the *middle* of the base on the hardest triangle, blunt-cornered on a slanted base. After activities, right answers there rose from 41% to 71% (49 people, no comparison) ([Gutiérrez](https://www.uv.es/angel.gutierrez/archivos1/textospdf/GutJai99.pdf)). Moderate.
- **Same sides, so same area.** Of Greek sixth graders taught by formulas, 45 of 50 called a 4 × 6 rectangle and a leaning shape with sides 4 and 6 equal; so did 37 of 56 taught by covering and cutting ([Zacharos](https://pasithee.library.upatras.gr/review/article/download/1627/1911)). Weak: the question also changed the unit.
- **Half a demonstration misleads.** Shown only a leaning frame, Japanese pupils learned "leaning shrinks it" and failed other problems ([Sato](https://www.jstage.jst.go.jp/article/japtl/4/1/4_KJ00007505170/_article/-char/en), extract). Weak.
- **Cutting makes sense; the trapezium rule does not follow by itself.** Six Indonesian pupils saw that nothing was lost, but the rule stayed hard ([Yunianto](https://repository.unsri.ac.id/6850/1/Wahid_Yunianto.pdf)). US students' first ways fitted only special trapeziums ([Manizade](https://www.geogebra.org/resource/X4gjXfKr/0Hr7GbezPbBQntOP/material-X4gjXfKr.pdf)). Weak.
- **Counting squares comes out small.** A Hungarian class got nearly every triangle and parallelogram too small ([Herendiné-Kónya](https://math.unideb.hu/sites/default/files/upload_documents/2016-area-measurement-teaching-cme-1.pdf)). Weak.

**So:** one cut that works for *every* leaning side; frame and stack side by side; tilted bases; no square-counting. The seed's card stack is now way 2: it cannot show a triangle's half.

## 2. The big idea

**Any leaning side can be straightened at its middle, so the shape covers as much as a straight box: its width half-way up × its height, measured square-on.**

**The "oh!":** make the hill steeper, and the level does not move. Take one wall away: a triangle, same story.

## 3. Wrong ideas

`b` base, `h` height, `s` leaning side, `a` the other parallel side.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`slant-height`|`b×s` (triangle: `÷ 2`)|base 8, side 10, height 6: 80; truth 48|Push the frame flat. Sides stay; the inside goes.|
|`no-half`|triangle `b×h`; trapezium `(a+b)×h`|11 and 12: 132; truth 66|Two flags fill that box.|
|`add-edges`|adds the edges|11, 13, 20: 44; truth 66|Paint the inside, string the edge.|
|`base-to-foot`|tip overhangs by `o`: `(b+o)×h÷2`|`o` 5: 96; truth 66|Tint the part with no cloth.|
|`middle-line`|height runs from the tip to the middle of the base|15.9; truth 12|Lower the beam: it stops at 12.|
|`one-wall`|trapezium: longer side `× h`|10, 4, height 6: 60; truth 42|Lay that box over: empty corners.|
|`longer-more`|longer edge covers more|card stack pushed over: "more"; truth "same"|Count the cards.|
|`hole-added`|adds a piece that was cut out|100 with 12 cut out: 112; truth 88|Lift the piece. Look through.|

Rows 1, 5: above. Rows 3, 7: [mistakes](../research/mistakes.md). The rest: guesses.

**First question.** Base 11, sides 13 and 20, height 12 drawn outside. "How much does it cover?" **66.** Rows 1–4 say 71.5 (or 110), 132, 44, 96. Then "Tap its height": `middle-line`.

## 4. The signature interaction: No soil in, none out

**Place.** A hillside cut open, seen from the side: two stone walls, a slope between. On real hand-dug terraces the [centre line is neither cut nor filled](https://www.fao.org/4/ad083e/AD083e07.htm).

**On screen (360dp).** Task line, 56dp. Scene 328 × 300dp, 28dp a metre: walls 10 m apart (280dp), 3 m and 7 m high. A spade, 48dp, rests on the slope. The slope's length, 10.8 m, is always written, as bait. Below: symbols and two 48dp buttons.

1. **Bet.** "Make this ground level. How high will it be?" Slide a chalk mark up the wall (½ m steps).
2. **Cut and turn.** Slide the spade along the slope; a level line runs through it. Earth above turns orange, the hollow below is hatched. Let go: the wedge swings half a turn about the spade, into the hollow. At 4 m, 10 m² is left over; at 6 m, 10 m² lies bare. At **5 m** it fits: `5 cut = 5 filled`. A box: `5×10 = 50`.
3. **Steeper.** Pull the wall tops (48dp) to 1 and 9. Bet; dig. Still 5, though the slope is 12.8 m. Now 0 and 10: a triangle. Still 5, *half* of 10. "Which number did you never need?" The slope. `(3+7)÷2 = (1+9)÷2 = (0+10)÷2`.
4. **Lift it off.** The cut earth peels off as paper, turned by `stage.pose()`. New sheets have *two* leaning sides. Slide a pin along each, let go, and the corner turns. Sides 11 and 5, 6 apart: a box 8×6 = 48. Base 12, height 6: 6×6 = 36. Base 8, leaning side 7.5, height 6: 8×6 = 48. Now 'base' and 'height' arrive, square corner between them.

First visit: beats 1–3. Their own cut finds the middle; the half-turn shows why.

**Without dragging:** "Up ½", "Down ½", "Dig"; "Wall +1", "Wall −1"; on paper, tap one of three dots on the side.

**Builder.** Wedge = `spin(p, spade, 180)`. No falling grains: g22 and g34 pour. A corner can turn only if half the side's sideways run fits in the parallel side it is cut from (20,000 random shapes agreed). A tip past the base fails: use way 2.

## 5. Ways in

1. **`level-ground`, "No soil in, none out".** Section 4. HANDS, PREDICT, DISCOVER. Depth 1–3. First meetings, `no-half`, `one-wall`. Evidence: Yunianto, weak.
2. **`stack-frame`, "One of these shrinks".** Side by side, 20 cards and a four-stick frame, both 8 wide and 10 tall (10dp a unit). Bet. Push both 6 across, or tilt the phone (`rememberTilt`). Frame: sides still 10, stands 8, covers 64. Cards: edge 11.7, still 10 tall, **80**. *Thinner*: 40 cards, 80; the steps melt away. Push it past its own base: every card can still slide home. Narrowing cards do the same for a triangle. COMPARE, PREDICT, HANDS. Depth 1–3. For `slant-height`, `longer-more`, `base-to-foot`. Evidence: Sato, for showing both; [sliding on touch screens](https://eric.ed.gov/?id=EJ1056789) worked in two lessons (extract). Weak.
3. **`flags`, "Flags from one strip".** Cut 10 festival flags, 20 cm wide and 30 long, from a strip 30 cm wide. Lay one; the next fits upside down. Bet the length: **110 cm**, only two half-flags wasted. "So how much cloth is *one* flag?" 300, half of 20 × 30. Drag the tips sideways: same cloth. STORY, MAKE, SEE. Depth 1–2. For `no-half`. Evidence: a guess.
4. **`just-as-big`, "Another, just as big".** On the same base, draw a very different triangle that covers as much (`SketchPad`, or tap a spot for the tip); judge with `estimated(AREA)`. After three, only the tips stay lit, nearly in line. Slide one along that line, far past the base: it covers the same. "Where else?" The other side. MAKE, DISCOVER. Depth 1–3. For `base-to-foot`, `longer-more`. Evidence: a guess; [NRICH](https://nrich.maths.org/2288) lets pupils explore such families.
5. **`low-door`, "How low a door?"** A slab with sides 110, 130 and 200 cm goes through a door standing on one edge. Turn the phone until an edge lies level (or tap *Next edge*); bet; a beam comes down until it touches: **120, 101.5, 66**. On the 110 edge the tip hangs outside; the door is still 120. Edge × door: always 13,200. SEE, PREDICT, HANDS. Depth 1–3. For `middle-line`. Evidence: Gutiérrez shows the need; the cure is a guess.
6. **`three-cuts`, "Three people cut one shape".** Parallel sides 4 and 10, height 6. Asha: `4×6 + 6×6÷2`. Dev: `4×6÷2 + 10×6÷2`. Meena turns a twin beside it: `14×6÷2`. Tap a term; its piece glows. All 42. A fourth says 60: what is not there? Then swipe your own cuts on a notched house (`cut`). COMPARE, EXPLAIN, GUIDED. Depth 2–4; at 4, letters. Evidence: Manizade, weak; comparing ways [helped elsewhere](https://cdn.vanderbilt.edu/t2-my/my-prd/wp-content/uploads/sites/3147/2021/01/Rittle-JohnsonStarDurkin2020_Current-Directions_CompareandExplain_Revision2.pdf), moderate.

## 6. The game: Shade by Noon

**Goal.** A bazaar yard at dawn, from above. Give each stall exactly the shade it ordered for noon. (No clock runs.)

**Rules.** The yard is 12 × 10 m (26dp a metre). Each three-cornered cloth already hangs from two hooks on a wall. Tie its loose corner to a pole. One cloth a pole; cloths may not cross. A tape runs between any two spots, so *you* must pull it square-on. Only thin strings show until noon.

**Checked yard** (across, up). Poles (1,6), (3,3), (4,5), (5,7), (6,3), (7,5), (8,7), (9,2), (10,6).

- **Sweets**, right wall, hooks 2 to 7, **15 m²**: 2×15÷5 = 6 m out: only **(6,3)**.
- **Tailor**, bottom wall, 1 to 4, **9 m²**: 6 out: (1,6) or (10,6).
- **Books**, top wall, 1 to 9, **16 m²**: 4 out: the same two.
- The tailor's cloth to (10,6) would cross the sweets. So **tailor (1,6), books (10,6)**.

Traps for sweets: forget the half and take (9,2), 7.5 m²; or measure on the slant, where (7,5) reads 5.8 m but gives 12.5.

**Making yards.** Hooks on whole metres, 3 to 8 apart; needs 3 to 8 m out. Place true poles, then slant, one-metre-off and half traps, all 2 m apart or more. Keep yards with exactly one answer. Drop those a slant or half rule wins, or a simulated eye (20% spread) wins over 30% of the time. 200 yards took at most 200 tries each (60 with four cloths: 1,089); after 3,000 use this one.

**Growth.** (1) One cloth: tap *every* pole that works; they line up. (2) Two cloths, 7 poles. (3) As above. (4) One cloth takes two poles: four corners. (5) Hooks on two walls, 3 and 4 m from the corner: a slanted string of 5. (6) Four cloths; or make a yard, and the phone counts its answers. (Levels 4, 5: within 72 tries.)

**After noon.** "Sweets: 2.5 m² still in the sun." Move one cloth. Only the first noon is evidence.

**Why guessing fails.** Random ties won 0.2%; those that never cross, 0.6%; that eye, no tape, 17%: pass `guess = 0.17`.

**Not copied.** We dropped a walking triangle that keeps its area, as [NRICH has one](https://nrich.maths.org/1888). [Sankaku](https://mathequalslove.net/sankaku-puzzles/) asks for one triangle of a given area; we found no shared yard like ours.

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is `look.tilt`. Skip a wrong rule where it gives the truth. Difficulties (.10 to .86) are guesses.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`which-height` (1–2)|four lines drawn; tip inside, over an end, or outside|`.10+.05(end)+.20(outside)+.15tilt`|the square-on line|`middle-line`, `slant-height`|
|`push-area` (1–2)|b 3–20, h 2–15, run 1 to 1.2h; `s` shown|`.12+.12(s whole)+.10(b short)+.10(h outside)+.10tilt`|`b×h`|`slant-height`, `add-edges`|
|`tri-area` (2)|b 3–20, h 2–15; tip as above|`.22+.08(end)+.22(outside)+.10(odd)+.10tilt`|`b×h÷2`|`no-half`, `slant-height`, `base-to-foot`, `add-edges`|
|`level-line` (2–3)|walls 0–12, unequal, 2–15 apart; ask level, area or missing wall|`.18+.10(area)+.25(wall)+.07(half)+.08tilt`|`(a+b)÷2`; that `× h`; `2×level − a`|`one-wall`, `no-half`|
|`same-or-not` (1–2)|two shapes; equal, or apart by `gap(AREA)`|`.20+.15(same)+.10(no numbers)+.10tilt`|more, less, same|`longer-more`, `slant-height`|
|`back-height` (3)|area given; or a second base|`.35+.10(triangle)+.20(second)+.05(not whole)`|`2A÷b`; `b₁h₁÷b₂`|`no-half` (`A÷b`)|
|`mixed-shape` (2–3)|2 or 3 pieces, one may be cut out|`.35+.10(3)+.15(cut out)+.10(find a length)+.05tilt`|sum, less holes|`hole-added`, `no-half`|
|`tie-cloth` (3)|yards, n 1–4|`.30+.12(n−1)+.10(four corners)+.10(slanted)`|the one tying|`no-half`, `slant-height`|

**Fair poses.** Any turn, upside down, no level side. Height at least a fifth of the base, sharpest corner 15°. Mark the square corner whenever `h` is given; dash outside heights.

## 8. Parts of life

|Life|Thing|Size|
|---|---|---|
|FARM|[canal cross-section](https://www.fao.org/docrep/pdf/010/ai585e/ai585e06.pdf): FAO itself averages top and bottom|0.9 and 0.3 m, 0.3 deep: 0.18 m²|
|SHOP, ART|shade cloths; festival flags|5–30 m²; 20 × 30 cm|
|BUILD|end wall under a roof|6 m wide, 1.5 high: 4.5 m²|
|TRAVEL, SCIENCE|a bus speeding up evenly, 4 to 12 m a second, for 10 s|level speed 8: 80 m|

Only FAO's figures are checked. **Misleading:** a roof *does* need its leaning length, as its sheet is a rectangle. Hilly land is [measured flat](https://www.fao.org/fishery/static/FAO_Training/FAO_Training/General/x6707e/x6707e10.htm), not along the slope. A sagging gate is a frame, not a stack.

## 9. Hints

- **Depth 1.** "Is anything added or lost?" → "Where is it too full? Too empty?" → "When would those two match?"
- **Depth 2.** "If it stood on this side, how tall would it be?" → "Is your line square-on to the base?" → "What box would hold two of these?"
- **Depth 3–4.** "How wide is it half-way up?" → "Which piece could you cut, turn or borrow?" → "Which length did nobody need?"

## 10. Proof of learning

No tools.

1. **The slanting path (depth 3).** "A straight path crosses a 30 by 12 m lawn on a slant. It takes 2 m of each long side; each path edge is 13 m. How much grass is left?" **336 m²**: 360 − 2×12. (334 means `slant-height`.) "Another path wriggles, but is always 2 m along any line level with the long sides?" **Same.** Report `push-area`.
2. **The loose nail (depth 3).** "Threads run from a nail, anywhere on a 90 by 60 cm cloth, to its four corners. The top and bottom pieces are red. How much red? Does the nail's place matter?" **2,700 cm²; no.** The two heights always add to 60. Report `tri-area`.

**A week later, words only.** "Two sisters share a three-sided field with one straight fence from a corner. Where does it end? Must the shares look alike?" **Half-way along the opposite side; no.** "A wall is 2 m high at one end, 5 at the other, 6 m long. How much to paint?" **21 m².**

## 11. For the app

- **Rule Book: "Straighten it."** "Cut a leaning side at its middle, turn the corner, and you have a box. Height is always square-on to the base. Leave the leaning side out." Parallelogram `b×h`; triangle `b×h÷2`; trapezium `(a+b)÷2×h`. Example: their hill.
- **Opening question:** "This hill is 3 metres high at one end and 7 at the other. Make it level, with no soil in and none out. How high will it be?"
- **Words people type:** area, triangle, half base height, parallelogram, trapezium, trapezoid, slanted height, land, field, paint, composite, kshetrafal.
- **You can** find how much any straight-sided shape covers, however it leans, and say why.
