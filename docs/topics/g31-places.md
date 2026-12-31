# g31 All the places that fit

Numbers checked by script. * our estimate. 'Fair': equally far. 'Fair line': all places fair to two things.

## 1. What the research says

- **Learned as a recipe, not as places.** Two London 15-year-olds knew the two-point line but not why it works. Hunting for places, they marked [one side only](https://bsrlm.org.uk/wp-content/uploads/2016/02/BSRLM-IP-21-3-16.pdf). Weak. *So: test places first; the line comes last.*
- **The line is not seen as a tool.** Six pairs of Turkish tenth graders drew it. Five couldn't say why it fits; four never used it [for three points](https://dergipark.org.tr/en/download/article-file/258716). Weak. *So: cross two lines early.*
- **"Only one such place":** pupils may [think so](https://www.thenational.academy/teachers/programmes/maths-secondary-ks4-higher/units/loci-and-construction/lessons/applying-constructions-to-loci-problems). For two walls, they [join a room's far corners](https://thirdspacelearning.com/gcse-maths/geometry-and-measure/loci/). Weak: teaching notes.
- **Balance is read as equal halves.** In two physics classes 80–85% wrongly said a balanced bat [weighs the same on both sides](https://www.compadre.org/IPLS/abstracts/files/Fischer-CoG-IPLS2014.pdf). Moderate: students, not triangles.
- **Live figures helped guessing and explaining, not drawing:** 80 trainee teachers, [four weeks](https://dergipark.org.tr/en/pub/auebfd/issue/38409/445484). Weak to moderate: groups not random.
- **"Best place for three towns" often misleads.** The cheapest roads usually meet at [none of the school centres](https://jwilson.coe.uga.edu/CntrTriLrngTsk/CenTriLrngTsks.html). Opinion.

We found no trial on triangle centres. **Seed changed:** g01 has the wells; the villages return in section 5.

## 2. The big idea

**One rule gives a whole line of places; a second rule cuts it to a spot or two; each centre of a triangle is such a crossing.**

**The "oh!":** you only asked who is nearer, and a dead-straight line came out of the grass.

## 3. Wrong ideas

A (−20, 0), D (20, 0), M (0, 10), in metres.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`one-spot`|only the middle of AD is fair|(0, 15): no (yes: 25, 25)|A second bump.|
|`one-side`|fair only on the side already found|(0, −15): no (yes: 25, 25)|Rub the other side.|
|`slant-to-wall`|distance to a line = straight up the page|a road climbs 3 for every 4; you are 10 m along the level one: 7.5 (6)|Swing a string. It touches sooner.|
|`to-far-corner`|fair to two walls = the line to the far corner|room 12 × 6, place (8, 4): fair (no: 4, 8)|Let water in (section 5).|
|`always-inside`|the place fair to three corners is inside, or there is none|A, D, M: none ((0, −15))|Pull Meena close.|
|`one-centre`|every "middle" is the average of the corners|A, D, M: (0, 3.3) ((0, −15))|They run: 20.3, 20.3, 6.7.|
|`balance-halves`|a balancing line cuts equal amounts|"half, half" (4 to 5)|Weigh the pieces.|
|`equal-is-least`|the fair place is the kindest|A, D, M: longest run 25 at best (20, from the middle of AD)|Walk both.|

Rows 1, 2, 4, 7, 8: section 1. Row 3: [g15's mirror study](../research/mistakes.md). The rest are guesses.

**First question.** "Tap *every* place equally far from A and D": (0, 0), (0, 15), (0, −25), (10, 15), (−12, −6). Truth: the first three; `one-spot` taps one, `one-side` two. **Then** "Where are all three equally far?" `one-centre` taps inside; `always-inside` says nowhere.

## 4. The signature interaction: Whose catch?

**On screen (360dp).** A cricket ground at dusk, from above. Task line, 56dp. Grass, 328 × 328dp, 4dp a metre, turned by `stage.pose()`. Asha and Dev, 32dp, stand 160dp (40 m) apart. Asha's pattern: orange stripes. Dev's: blue dots. Plate and buttons, 48dp.

1. **Bet.** "The ball is high. Both run equally fast, looking up. Tap where they would bump." `Asha 30 m | Dev 24 m`: Dev catches it. Within `slack(LENGTH)`: bump! A star stays. "Is that the only place?"
2. **Rub the grass.** Each blade takes the pattern of **whoever is nearer**: a 40dp band, stripes here, dots there. The border appears by itself, dead straight. If one side is bare, Ella asks: "And over there?"
3. **Ride the border.** Slide the ball along it: `20 | 20`, `25 | 25`, `32 | 32`. Two equal sides (g10), so the border halves AD, square-on. Tug the ball off: `31 | 21`. Now the words: "all places equally far from A and D", 'perpendicular bisector'.
4. **Meena walks in,** 40 m out, wearing waves. "Where could all three bump?" Rub. Three borders meet in one spot: `25 | 25 | 25`.
5. **Pull Meena.** The grass repaints. With her at 40 m, the spot is 15 m on her side; at 20, exactly between Asha and Dev; at 10, 15 m *behind* them; in their row, nowhere. A ring round the spot always touches all three: 'circumcentre'.
6. **Why? (depth 3–4)** Tiles: `PA = PD`, `PD = PM`, so `PA = PM`. The third border has no choice. Why nothing off the border? Asha's run to a ball on Dev's side crosses it at X. `XA = XD`, so her run equals Dev's bent way through X; his straight way is shorter.

First visit: 1–3. **Without dragging:** a tap splashes 48dp; *Ten balls* drops a row; arrows move ball and Meena 5 m.

**Builder.** Make whole patterned areas with `cut`, clipped to the rubbed path. The ball settles gently onto the border. With Meena m metres out, the spot is at `(m² − 400) ÷ 2m`.

## 5. Ways in

1. **`whose-catch`, "Whose catch is it?"** Section 4. HANDS, PREDICT, DISCOVER. Depth 1–4. First meetings; `one-spot`, `one-side`. Evidence: London, weak; the brush is ours.
2. **`one-beat`, "Two drums, one beat".** A dark screen. Two drums, 160dp apart, beat together every 2 seconds. Your finger is the ear: the nearer drum sounds first. Move until two beats are one: a lamp. Find five; lights on: a straight row. (Half the speed of sound, 1dp a metre: 5 m is 29 ms.) Sound off: two rings of light must reach you together. Or tap. HANDS, PLAY. Depth 1–2. For tired eyes. A guess. *Builder:* write both strikes into one sound (a new `Sounds` helper).
3. **`last-dry`, "The last dry spot".** A yard with walls 13, 14 and 15 m, 20dp a metre. Water creeps in under all three at one pace. "Put the kitten where it stays dry longest." Slide the water (or +1 m). The dry patch keeps its shape; its corners chalk the yard's halving lines. After 4 m, one dry spot, 4 m from *every* wall: 'incentre'. PREDICT, SEE. Depth 1–3. For `slant-to-wall`, `to-far-corner`. A guess. Say that real water is less even.
4. **`fingertip`, "Carry it on one fingertip".** Use the screen's triangle, or real card. Bet where it will balance. Slide a ruler's edge under it (or arrows): many lines balance, all through one spot. Why corner to middle? Slice the card along the far side: each strip balances at its own middle, on that line. It is a third of the way up. "Cut along the level line. Which piece is heavier?" The wide one, 5 to 4. 'Median', 'centroid'. HANDS, EXPLAIN. Depth 1–3; weighing after g21. For makers, `balance-halves`. Evidence: the bat, for the trouble only.
5. **`all-and-only`, "Draw every place".** Draw (`SketchPad`): "every place 2 cm from this stick"; "as far from this road as from that one". Grains of rice fall; those that fit shine. Ink with no shine: *too much*. Shine with no ink: *missed*. The stick needs round ends. Two crossing roads need **two** lines, square to each other. Or pick pieces from a tray. MAKE, COMPARE. Depth 2–3. For `one-side`. A guess.
6. **`fair-how`, "Fair in what way?"** Villages at (−4, 0), (4, 0), (0, 2) km, open ground. A flag for each job. *All hear one siren together:* (0, −3), 5 km from each. *Shortest longest walk:* halfway along the long side, 4 km. *Least walking in all:* the third village, 8.9 km; the siren's place, 15. STORY, COMPARE. Depth 2–4. For "what is it for?", `equal-is-least`, `one-centre`. Evidence: Wilson, opinion.

## 6. The game: The Big Tent

**Goal.** Pitch the circus's widest round tent. Cut no tree.

**Rules.** A fenced field, 20 × 20 steps, 16dp (2 m) a step. *Chalk:* tap two trees; their whole fair line appears. Three lines at most. Tap a crossing. *Pitch:* the canvas opens until it meets a tree or the fence. No size shows before.

**The thinking.** Touching one tree, step away and grow. Touching two, slide along their fair line and grow. Only three trees *around* you hold you still: a crossing. The third line is a test: on whose side does your crossing lie?

**Checked field.** A (0, 10), B (0, 14), C (4, 19), D (6, 14), E (10, 6), F (18, 6), G (18, 14).

- D, F, G: (12, 10), 7.2 steps from each. Tempting, but E is only 4.5 away.
- E, F, G: (14, 10), 5.7 steps: 23 m wide.
- **D, E, G: (12, 12)**, 6.3 steps from each; F is 8.5 away. **25 m wide.** No round tent in this field is wider.

**Making fields.** Scatter trees on whole steps, 3 or more apart. Keep the field if the widest tent's centre lies inside its three trees, it beats the next by half a step, and a half-step search proves nothing is wider. So an answer always exists. Slowest of 1,600: 581 tries. After 20,000, use the field above.

**Growth.** (1) Four trees, one line drawn. (2) Five trees. (3) Seven; a tempting ring hides one tree. (4) Eight, two such rings. (5) No trees, five straight walls: tap corners for halving lines. (6) Plant one tree that shrinks the widest tent most. (5, 6: play untested.)

**After a miss** the canvas stops at the forgotten tree: "E was nearer." Pitch again; only first pitches are evidence.

**Why guessing fails.** Random lines win 40% at level 1, then 6.7%, 1.4%, 0.8%. From level 3 the widest-looking triangle never wins. A quick search found no such game.

## 7. Problem families

A bracket is 1 if true. Difficulties: guesses. Redraw if a wrong rule fits.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`nearer` (1–2)|two people 30–60 m apart, one ball; a third are ties|`.05+.20(tie)+.15(ball beyond them)+.10tilt`|smaller distance, or both|`one-spot`, `one-side`|
|`tick-all` (1–2)|6 dots, 2–4 fit, on both sides|`.15+.10(fits−2)+.15(AD not drawn)+.10tilt`|dots with `PA = PD`|same two|
|`to-the-line` (2–3)|3-4-5, 5-12-13, 8-15-17; `kc` along one road, 5–60|`.30+.10(not 3-4-5)+.10tilt`|`ka`|`slant-to-wall`: `kca ÷ b`|
|`split-corner` (2)|room w × h, 4–20, w > h; or a corner, even, 40–140|`.25+.10(corner)+.10tilt`|the same from both walls; half the corner|`to-far-corner`: `y·w ÷ h`|
|`three-fair` (2–4)|centre on whole steps, R² 25, 50, 65 or 85; or three in a row|`.45+.15(centre outside)+.10(in a row)+.15(addresses only)`|the centre, or none|`always-inside`, `one-centre`|
|`widest-round` (3)|16 whole-number triangles, such as 13-14-15; r 1–6|`.50+.10(no square corner)+.15(area not given)`|`2 × area ÷ edge`|`one-centre`: a third of a height|
|`balance` (2–3)|median m 9–60, in threes; or a level cut|`.25+.10(from the corner)+.20(compare pieces)`|`m÷3`, `2m÷3`; 4 to 5|`balance-halves`: `m÷2`, equal|
|`how-many` (3)|gap d, distance r from both; 10% clear unless equal|`.45+.15(2r = d)+.15(2r < d)`|2, 1 or 0 as `2r` >, =, < d|`one-spot`, `one-side`: 1|
|`which-job` (2–3)|a job in words|`.40+.20(none fits)`|corners, walls, balance or none|`equal-is-least`, `one-centre`|

The game reports `three-fair`. **Fair poses:** any turn; AD level at most one time in four. By eye, misses differ by `gap(LENGTH)`; else numbers. Make half of `three-fair` wide or square-cornered.

## 8. Parts of life

- **SPORT:** a high catch, fielders 20–60 m apart*.
- **BUILD:** the widest round tank in a yard with walls 13, 14, 15 m: 8 m.
- **SCIENCE:** a quake is found where [three stations' rings meet](https://www.mtu.edu/geo/community/seismology/learn/earthquake-epicenter/).
- **TRAVEL:** sea borders may follow the [line equally far from both coasts](https://en.wikipedia.org/wiki/Equidistance_principle).
- **FARM:** a 1993 Maharashtra law bars [new wells within 500 m](https://www.ielrc.org/content/e9301.pdf) of a public drinking source in the same watershed, without permission: places *outside* a ring. (In force today: unverified.)

**Misleading.** Walks along streets; unequal runners (the border bends); "cheapest road"; a town "centre".

## 9. Hints

- **Depth 1.** "Who gets there first?" → "Move the ball towards the late one." → "Is there another, far from this one?"
- **Depth 2.** "Fair to *which* two?" → "What is true at every place on that line?" → "Which way to the wall is shortest?"
- **Depth 3–4.** "Forget the third. Where are the first two happy?" → "Which two facts share a letter?" → "Does the straight way cross the border?"

## 10. Proof of learning (never practised)

1. **Two dosas (depth 3, after g22).** "Two equal drops of batter land together on a hot plate, 12 cm apart, and spread equally fast. How does the edge between them look, and how long is it, when each reaches 6.5 cm from its middle?" **Straight, square-on, halfway; 5 cm.** "If one landed sooner?" **It bends round the later one.** Reports `how-many`.
2. **Three endless roads (depth 3–4).** "Three straight, endless roads make a triangle. How many places are equally far from all three?" **Four:** one inside, one beyond each side. Reports `widest-round`.

**A week later, words only.** "I stand on a field's fence, equally far from its three corners. What do you know about the field?" (**One corner is square; I am halfway along the longest side.**) "A card balances on a ruler's edge. Must both sides weigh the same?" (**No.**)

## 11. For the app

- **Rule Book: "One rule, a line. Two rules, a place."** "Fair to two points: the square-on line through the middle. Fair to two crossing lines: the lines that halve the corners. In a triangle, three such lines meet." Corners: 'circumcentre', perhaps outside. Sides: 'incentre'. Balance: 'centroid'. Heights: 'orthocentre' (we know no everyday job).
- **Opening question:** "A ball is high in the air. You and a friend run for it, equally fast. Where will you bump? Is that the only place?"
- **Words people type:** locus, loci, equidistant, perpendicular bisector, angle bisector, circumcentre, incentre, centroid, orthocentre, centre of gravity, bindupath, parikendra, antahkendra, kendrak.
- **You can** find every place equally far from two things, pin one by crossing two lines, and say which centre a job needs.
