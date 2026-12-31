# g13 Corners of any shape

Checked 24 December 2026. "(Extract)" means we read only an abstract.

## 1. What the research says

- **Inside and outside get swapped.** In a 2024 Edexcel exam, most who found 72 and 60 for regular five- and six-sided shapes took them for *inside* corners; about 60% got no marks ([examiners](https://qualifications.pearson.com/content/dam/pdf/International-GCSE/Mathematics-A/2016/Exam-materials/4ma1-2f-pef-20250123.pdf)). Moderate.
- **One total is borrowed for the other.** Asked how far you turn walking round an eight-sided town centre, New Zealand pupils commonly say [1,080](https://arbs.nzcer.org.nz/resources/angles-octagon), the inside total. For five inside corners they say [360](https://arbs.nzcer.org.nz/resources/working-out-angles-ii), the outside total. Weak.
- **The rule outlives its reason.** Asked why n corners make (n−2) × 180, nine of 16 Turkish eighth graders scored zero; one took the 2 for the number of triangles ([Demircioğlu](https://files.eric.ed.gov/fulltext/EJ1407301.pdf)). An Australian boy found "add 180 each time" but not why ([Williams](https://files.eric.ed.gov/fulltext/ED501159.pdf)). Weak.
- **Steering a robot is not enough.** Drawing closed shapes by turns for 12 hours may have *added* confusion for 12 children ([Cope](https://eric.ed.gov/?id=EJ445078), extract). Weak.
- **Seeing a floor is not knowing why it fits.** Of 40 eighth graders, 90% judged regular tilings rightly; 45% could continue one ([Aydın-Güç](https://files.eric.ed.gov/fulltext/EJ1266864.pdf)). One class of 17 gained 3 points in 21 from tile lessons; another of 18 stayed level ([Scippo](https://www.jite.org/documents/Vol24/JITE-Rv24Art009Scippo10988.pdf)). Weak.

**So:** show inside and outside together, give the "−2" a body, ask *why* a tile fits. We dropped the robot: typed turns hide the corner. Its loop lives on in way 5. Our signature is untested.

## 2. The big idea

**Go once round any shape and you make exactly one full turn, so its n inside corners make n half turns, less that one.**

The "oh!": squeeze the shape down to a dot. The sides vanish; the turning stays, and closes into one perfect disc.

## 3. Wrong ideas

`n` corners. Truth: inside total `180(n−2)`, outside `360`.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`outside-grows`|outside total is `180(n−2)`|n 8: 1,080, not 360|Squeeze a 4 and an 8: the same disc.|
|`middle-kept`|inside total is `180n`|n 6: 1,080, not 720|Six tips in the middle were never corners.|
|`counts-cuts`|inside total is `180(n−3)`|n 6: 540, not 720|Pull the pieces apart: three cuts, four pieces.|
|`always-360`|inside total is 360|n 6: 360, not 720|Hook on a corner: a whole triangle comes in.|
|`swap-in-out`|a regular shape's inside corner is `360÷n`|n 8: 45, not 135|Lay a 45 on the blunt tile.|
|`equal-sides-enough`|sides equal, so every corner is `180(n−2)÷n`|triangle on a square: top corner 108, not 60|Lean the frame: corners change, sides do not.|
|`dent-small`|at a dent, gives `360−c`|c 230: 130|Fill it with sand: 130 is the sea side.|
|`neat-only`|covers a floor if regular, never if crooked|five equal sides: "yes"; crooked four: "no"|Lay both.|

Evidence: rows 1, 4, 5 above; row 2, a New Zealand page itself prints it; row 6, [Tsamir](https://link.springer.com/article/10.1007/s10649-006-9053-1) (extract); row 8, [tile answers](https://arbs.nzcer.org.nz/resources/shapes-tessellate). Rows 3 and 7: guesses.

**First question.** A tilted, uneven six-sided shape: "All its inside corners together?" 720; rows 2, 3, 4 say 1,080, 540, 360. "Walk once round it. How far have you turned?" 360; row 1 says 720. At n = 4, rows 1 and 5 give the truth; at n = 5, rows 3 and 4 agree.

## 4. The signature interaction: Once round the island

**On screen (360 × 600dp).** Task line, 56dp. Sea, 328 × 328dp, from above. An island, posed by `stage.pose()`, up to 205dp across, shores at least 56dp. A 28dp boat (48dp touch) starts mid-shore, land on its left. Below: symbols, two 48dp buttons.

1. **Sail.** Push the boat along the shore. At a corner it stops; a dashed line runs straight on, 40dp. Swing the bow until it lies along the next shore (a magnet takes the last 4°). A fan of foam opens between dashes and shore; its number rolls up. After four corners: `70°+110°+80°+100° = 360°`. The boat faces as it began.
2. **Bet.** Seven corners. "More turning, less, or the same?" The boat sails itself: 40, 65, 50, 60, 45, 55, 45.
3. **Squeeze.** Pinch the island. It shrinks towards a dot; **the foam does not shrink**. The seven fans ride in and shut into one disc: 360°, no gap, no overlap. Open your fingers; the island returns.
4. **"Make it turn more."** Drag corners, tap a shore for a new one, pinch again. Nobody can. Now push a corner *in*. There the boat must swing back: a striped fan, −50°. `90+100−50+120+100 = 360`. Pinched, the stripes peel one layer off where foam lies two deep.
5. **Fill with sand.** Tap an island corner: sand fills it up to the dashes. Sand and foam always make a straight line. Five corners, `5 × 180°`. Pinch, and the foam leaves as one disc, `− 360°`: `540°` of sand is left. Depth 3: 360 is two half turns, so `(n−2) × 180°`. **The 2 is the full turn you made.**

First visit: beats 1–3. Swinging *makes* the outside corner; squeezing removes all that is not turning.

**Without dragging:** *Sail on*, `5°` and `1°` turns, a *Smaller* slider; tap a corner, then arrows.

**Builder:** fan = 180 − inside corner (`corners(ps)` in `Plane.kt`), below 0 at a dent. Shown degrees must add to 360; plain rounding fails 40% of the time, so give the largest fan the rest. Refuse drags that cross shores. `Modifier.grip` follows two fingers (`it.grow`). The `Reasoner`'s `polygon` rule skips dented shapes.

## 5. Ways in

1. **`round-island`, "Once round the island".** Section 4. HANDS, SEE, DISCOVER. Depth 1–3. First meetings, `outside-grows`. Evidence: [live figures](../research/pedagogy.md), strong; this one, untested.
2. **`any-loop`, "Draw any loop".** Draw a closed loop (`SketchPad`). A bead runs along it; a pinned arrow copies its heading, winding a ribbon. An oval has no corners, yet winds once. Orders: "Wind it twice" (a curl inside), "not at all" (figure of eight), "half" (nobody can). A five-pointed star: 144° a tip, two turns. Or tap ready loops. MAKE, PLAY, PREDICT. Depth 2–4. For quick people. Builder: `sketch.strokes`, points 10dp apart; 20,000 scribbles all gave whole turns. Evidence: a guess.
3. **`two-cuts`, "Two ways to cut a chikki".** A six-sided slab of peanut sweet. Asha cuts from one corner: four pieces, 720. Dev, from the middle: six pieces, 1,080. One slab! Tap the tips that were never its corners: the extra 360. Now swipe your own cuts, eight sides, from a point on a *side*: seven pieces; what must go? 180. COMPARE, EXPLAIN. Depth 2–4. For `middle-kept`, `counts-cuts`. Evidence: right beside wrong [helped children with decimals](https://cdn.vanderbilt.edu/t2-my/my-prd/wp-content/uploads/sites/3147/2021/01/Rittle-JohnsonStarDurkin2020_Current-Directions_CompareandExplain_Revision2.pdf). Moderate, other topic.
4. **`one-more-peg`, "One peg more".** Hook one side of an elastic band over another peg: a new triangle glows, and 180 joins the total. Watch, finish, do one. "Twenty corners?" 18 triangles, 3,240. GUIDED, SEE. Depth 1–3. For `always-360`, long pauses. Evidence: Williams, for showing the triangle.
5. **`bend-path`, "One piece, again and again".** Five-sided slabs bend a path 36° left or right (180 − 2 × 72). Write a short piece with ↶ and ↷; it repeats until it comes home. Bet how many copies. ↶ needs ten. ↶↶↶↷ bends twice in all: five copies. ↶↷ never comes home. MAKE, PREDICT. Depth 2–3. For planners. All 113 left-bending pieces up to seven slabs long come home; 77 never overlap. Plain rings are [known](https://nrich.maths.org/11231); writing the piece is ours. Evidence: a guess.
6. **`ugly-tile`, "Nobody wants this tile".** A shop gives away crooked tiles: 75°, 95°, 85°, 105°. Bet: will they cover a floor? *Half turn* swings a copy about the middle of a side. Each swing brings another corner to the post; the four make 360. Dented ones work too (40 tried). Then a regular five-sided one: three leave 36° bare; four are 72° too wide. STORY, HANDS, PREDICT. Depth 2–4. For `neat-only`. Evidence: Scippo, weak.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. round-island: push the boat round a simple island / fog hides the last corner, work out the final turn from the others. any-loop: draw any loop / foretell how often two drawn loops wind the ribbon. two-cuts: cut two slabs, compare totals / slab under a cloth, find its sides from 1260° or 1440°. one-more-peg: watch one peg added / make a band whose corners total 720° or 900°. bend-path: how many 36° slabs until home / ten slabs already closed, how far does each bend. ugly-tile: will it cover a floor / tile with a dent, find the dent from the other three corners.

## 6. The game: Masons at Dawn

**Goal.** Fill the floor round every post: no gap, nothing left over.

**Rules.** The crate is nailed shut. Its label gives only each tile's number of sides. All are regular, with matching sides. Tap a number, then a post. No sums or pictures. At dawn the masons lay it.

**Checked board.** Three posts, one sharing. Label: **3, 3, 4, 4, 4, 6, 6, 10, 12, 15**. Corners: 60, 90, 120, 144, 150, 156.

- The 15 leaves 204: only 60 + 144. **3, 10, 15**.
- The 12 leaves 210: 90 + 120. **4, 6, 12**.
- Left: **3, 4, 4, 6**: 60+90+90+120 = 360.
- Traps: 3, 3, 4, 12 and 3, 3, 6, 6 fill a post, but strand the 15.

**Making boards.** Seventeen sets of regular tiles fill a point. Drop 3, 7, 42; take three different sets: 560 crates. 302 have one sharing; 91 of those hold a trap. List the 91 once and shuffle: always solvable, never a loop.

**Growth.** (1) One post, one tile missing: name it. (2) Two posts (95 of 120 crates have one sharing). (3) As above. (4) Three crooked stones, each with one corner unstamped. Turn them until three corners fill the post; every answer needs an unstamped one. (Built within 43 tries; random turning wins 2%.) (5) Which of five heaps cover a floor? (6) Write a label for Ella; the phone counts the sharings. A find for the strong: three tiles fit when `1/a+1/b+1/c = 1/2`.

**After dawn.** A bare wedge, "24° bare", or a tile sticking up, "6° too wide". Move one, lay again. Only the first laying is evidence.

**Why guessing fails.** Random sharing, three or more tiles a post, won 0.6% of tries. With tiles shown, an eye 10° out would win 11%, so the crate stays shut. [Polypad's lesson](https://polypad.amplify.com/lesson/shapes-around-a-vertex) asks for sets round one point; the shared crate is ours.

## 7. Problem families

A bracket is 1 if true; `tilt` is 0 to 1. Skip a wrong rule where it gives the truth. Difficulties are guesses, .10 to .80 in 20,000 draws each.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`inside-total` (2)|n 4–20; or total given, find n|`.10+.02(n−4)+.15(find n)+.10(no figure)+.10(dent)+.05tilt`|`180(n−2)`; `T÷180+2`|`middle-kept`, `counts-cuts`, `always-360`|
|`missing-corner` (2)|n 4–7, corners in fives, 45–165, dent 195–270|`.25+.07(n−4)+.10(dent)+.10(ask the dent)+.05tilt`|`180(n−2) − rest`|same three where above 0; `dent-small`|
|`turn-total` (1–2)|n 3–12: whole lap, a copy 2–5 times bigger, or the last turn (n 3–6)|lap `.10+.02(n−3)+.05(bigger)+.05tilt`; last `.25+.05(n−3)+.15(dent)+.05tilt`|360; `360 − rest`|`outside-grows`, `middle-kept`|
|`regular-corner` (2–3)|n from 3, 4, 5, 6, 8, 9, 10, 12, 15, 18, 20, 24, 30, 36|`.25+.10(not 3, 4, 6)+.10(n>12)+.20(find n)+.10(words only)`|`180 − 360÷n`; `360÷(180−c)`|`swap-in-out`, `middle-kept`|
|`round-a-post` (2–3)|one of the 16 sets, one tile out; ask its sides or the gap|`.35+.10(ask sides)+.10(others not only 3, 4, 6)+.10(answer not 3, 4, 6, 12)+.05tilt`|`360 − rest`, then as above|`swap-in-out`|
|`equal-sides` (2)|leaning four; triangle on a square; square between two triangles|`.30`, `.45`, `.50`; `+.10(no ticks)+.05tilt`|`180 − a`; 60 or 150|`equal-sides-enough` (90, 108, 120)|
|`will-it-pave` (2–3)|regular 3–12, any triangle, any four, dented four, house shape|`.30`, `.40`, `.45`, `.60`, `.65`; `+.10(say why)+.05tilt`|regular: only 3, 4, 6; the rest: yes|`neat-only`|

The game reports `round-a-post`; level 4, `missing-corner`.

**House shape:** two upright walls; pairs laid base to base cover a floor. Never ask about other uneven tiles of five or more sides: few work.

**Fair poses.** Any tilt, thin, dented. Ticks mark equal sides. `crowded` only in `round-a-post`. Always drawn true.

## 8. Parts of life

|Life|Thing|Inside corner|
|---|---|---|
|TRAVEL|stop sign, eight sides, 75 or 90 cm; a boat's courses|135°|
|MONEY|[₹20 coin](https://en.wikipedia.org/wiki/Indian_20-rupee_coin), 12 edges, 27 mm|150°|
|SCIENCE|[Webb mirror piece](https://science.nasa.gov/mission/webb/webbs-mirrors/), six sides, 1.32 m|120°|
|NATURE, BUILD|honeycomb cell 5–6 mm; nut 10–24 mm|120°|
|FARM|five-sided field, sides 30–80 m|95, 120, 88, 140, 97|
|COOKING|six-sided chikki slab, about 20 cm|120°|

Sign sizes are second-hand; field and slab are guesses.

**Misleading.** Rounded tiles leave holes. A football curves (section 10). A running track has no corners: only for `any-loop`. Bricks may meet at a *side*, where corners make 180°.

## 9. Hints

- **Depth 1.** "Point the way the boat faces. Go round." → "Where does it point at home?" → "Did longer shores change that?"
- **Depth 2.** "Do you want the corner inside, or the turn outside?" → "What do those two make together?" → "Cut from one corner. How many pieces?" Floors: "What must all the corners at one post make?"
- **Depth 3–4.** "Which corners were never the shape's own?" → "What do those make together?" → "Test your rule on a shape you know."

## 10. Proof of learning

1. **The guard's log (words only).** "He walks round a building, straight between turns: left 80°, left 100°, *right* 60°, left 110°, left 75°. One more turn, and he is home, facing as he began. How big was it? And the inside corner there?" **Left 55°; 125°.** (All six inside: 720.) Report `turn-total`.
2. **The flat football.** "Its patches are regular, five- and six-sided. At each corner one five and two sixes meet. Lay them flat. What happens?" **12° stays bare:** 108 + 120 + 120 = 348. "All sixes?" **No gap, so no ball.** Report `round-a-post`.

**A week later.** "Inside corners make 1,260°. How many sides?" **9.** "A regular rim has 20 sides. One inside corner?" **162°.** "A four-sided tile: 70°, 85°, 95°; the fourth broke off. What was it? Would whole ones cover a floor?" **110°; yes.**

## 11. For the app

- **Rule Book: "One turn takes you home."** "Outside corners make one full turn. Each inside corner and its outside make a half turn. Tiles fill a point when their corners make 360°." `n × 180° − 360° = (n−2) × 180°`. Example: their island.
- **Opening question:** "You walk round a block with four corners, then one with nine. Which turns you more?"
- **Words people type:** polygon, angle sum, interior, exterior, regular, pentagon, hexagon, octagon, tiles, tessellation, floor, honeycomb, 540, n-2, bahubhuj.
- **You can** find any corner of any straight-sided shape, and say why some tiles cover a floor and others never will.
