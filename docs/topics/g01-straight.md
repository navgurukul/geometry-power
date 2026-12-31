# g01 Two posts are enough

## 1. What the research says

- **"Without end" is the weak part.** Of 220 Korean third graders, only 33.5% said a line never ends. Some thought of lines only as level ([Jung 2024](https://www.kci.go.kr/kciportal/ci/sereArticleSearch/ciSereArtiView.kci?sereArticleSearchBean.artiId=ART003135824)). Moderate; abstract only.
- **Yet it is within reach.** After a short story of endless flat land and straight paths, Mundurucu people with no geometry lessons answered very well; US children of five and six did worse ([Izard](https://www.idi.ntnu.no/emner/it3105/oberlin/mathcog/geometry/dahaene-2011.pdf)). Moderate; [30 Mundurucu](https://www.sciencedaily.com/releases/2011/05/110525115902.htm).
- **Looking along a row goes with building it straight.** Children of about 5 to 9 set fence posts between two others. In the last round 62% managed a row along the table edge, 42% a slanted one. In the oldest group, success went with looking along ([Abravanel](https://files.eric.ed.gov/fulltext/ED080573.pdf)). Moderate; 72 children, old, not a cause.
- **"Straight is shortest" is already there.** On pictures of a ball, 48 children chose the straight-looking but longer path 78% of the time ([Huey](https://hollyhuey.github.io/assets/studies/HueyJordan_etal_2023.pdf)). Moderate, indirect.
- **Drawing or line?** A 14-year-old decided in class that drawings are like photographs of lines ([Paasonen](https://ncm.gu.se/wp-content/uploads/2020/06/2_34_047056_paasonen.pdf)). Weak: one lesson.
- **Lengths are read off the end mark** by 49.5% of class 5 in [Haryana](https://cdnbbsr.s3waas.gov.in/s323d2e1578544b172cca332ff74bddf5f/uploads/2020/10/2020102019.pdf). 23% of US Grade 4 gave one too many ([Drake](https://files.eric.ed.gov/fulltext/EJ1093323.pdf)). Strong that it happens.

We found no trial of ways to teach this sub-topic. **So:** tell one short story, look *along* the row, dwell on what lies past the last post, and slant everything. We dropped the seed's light, which g15 and g18 use.

## 2. The big idea

**Two points fix one straight line; it runs on past both without end, and segments and rays are pieces of it.**

Discovery: move a pole until three are in a row, and two of them *vanish*.

## 3. Wrong ideas

Posts Q, A, R, B, P stand in one row at t = −1, 0, ½, 1, 2 (A is 0, B is 1).

| id | Wrong rule | Example | What breaks it |
|---|---|---|---|
| `ends-at-ink` | Rays and lines stop at the last named post (0 ≤ t ≤ 1) | "P is not on line AB." It is | Send your friend past B. She still vanishes |
| `start-either` | Ray BA is read as ray AB | Ray BA: R, P. Truth: R, Q | Tie the rope at B, pull towards A. P stays dry |
| `both-ways` | A ray is the whole line | Ray BA: Q, R, P | Pull the rope back past its knot. It will not go |
| `new-name` | Another name, another thing | Lines AB, BA, AR: 3. Truth: 1 | Lay each rope. One covers the next |
| `level-only` | Straight means within 10° of level or upright | Slanted AB "is not straight" | Turn the phone until AB lies level. Did AB change? |
| `looks-in-row` | Off by under 5% of the length is in a row | (0,0), (5,2), (10,5): 4% off, so yes. Truth: no | Squash the picture (way 4). The bend jumps out |
| `end-mark` | Length is the end number | 3 to 8: 8. Truth: 5 | Slide the stick back to 0 |
| `counts-posts` | Counts marks, not gaps | 3 to 8: 6 | Walk it. The first post costs no step |

Rows 1, 5, 7 and 8 follow section 1; `both-ways` is [second hand](https://iojet.org/index.php/IOJET/article/download/1777/874). The rest, 10° and 5% are guesses.

**First probe:** "Tap every post on ray BA." Truth {Q, R}; `start-either` {R, P}; `both-ways` {Q, R, P}; `ends-at-ink` {R}.

## 4. The signature interaction: The pole that vanishes

**On screen (360 × 600dp).** A white plain with bamboo poles. Task line, 56dp. *Eye view*, 360 × 260dp, horizon 145dp down. *Map*, 328 × 200dp, tilted by `stage.pose()`, blank at first.

True sizes: eye 0.6 m up, 10 m behind pole A; poles 1.4 m tall, 10 cm thick; 30dp a degree. So A is 17 × 241dp, C at 20 m 9 × 120dp, B at 40 m 4 × 60dp.

1. **Vanish.** Red A stands in front, blue B behind it, unseen. Your friend holds yellow C to one side. Drag anywhere: she walks 1dp for 1dp. C becomes a sliver, then is gone. *Tok.* (It hides within 5 cm; on letting go, settle it exactly.)
2. **Rise.** "Where is she?" Tap the blank map. It fills in: A, C, B are 'in a row', and a thin line draws itself.
3. **Farther.** Hide her again at 80 m: same line. Now push the map along. The line keeps coming, both ways. "Is there a last place?" After "No, never", arrowheads grow and the word 'line' arrives.
4. **Try to move it.** Pull the line aside. Held by one post, it swings. Held by two, it cannot. (Nobody proves this; it is where geometry starts. So nothing here needs depth 4.)
5. **Stop, or run past?** One stroke lays a rope between A and B, at least 76dp apart. Each end is a choice:

| Finger | Rope | Sign over the letters |
|---|---|---|
| starts on A, stops on B | 'segment' AB | bar |
| starts on A, runs past B | 'ray' AB | arrow |
| starts on B, runs past A | 'ray' BA | arrow |
| runs past both | 'line' AB | double arrow |

A post catches a finger within 24dp; "past" is 20dp beyond. Then the rope shoots off the edge and that arrowhead grows. Come back, and it shrinks. The signs are [NCERT's](https://ncert.nic.in/textbook/pdf/fegp102.pdf).

**Without dragging:** ‹ and › move her 80 cm, halving at each turn back, down to 5 cm. For ropes, tap two posts, then an end, to switch 'stops' and 'goes on'.

**Builder:** the kit's `bar()` is spoken "line A B". Say "segment A B", and draw both arrow signs yourself.

## 5. Ways in

1. **`vanish` "Make it disappear".** DISCOVER HANDS SEE, depth 1–2. Beats 1 to 4. For people who try before asking. Evidence: Abravanel, moderate.
2. **`stop-or-run` "Stop, or run past?"** GUIDED MAKE, depth 2. Beat 5: trace a rope, finish half a rope, then only a note: "Ray CA". Last: "Lay the same line using other posts." For the first three wrong ideas. Evidence: fading helps in general (`pedagogy.md`); here, unverified.
3. **`free-stop` "The tea stall that costs nothing".** PREDICT COMPARE STORY, depth 2–3. Villages A and B are 900 m apart. Tap where a stall would add no walking, then drag it. Thread A–stall–B lies pulled flat below thread AB; the extra shows in metres. 300 m aside at halfway adds 182 m; 100 m past B adds 200 m. It is 0 exactly on the segment. For story lovers. Evidence: Huey, indirect.
4. **`edge-eye` "Put your eye to the glass".** SEE PLAY PREDICT, depth 1–2. Five dots over 300dp, the middle one perhaps 4dp out. "In a row?" Then lift the phone flat to your eye and look along them (no sensor). Or slide to squash the row to a tenth: a 1.5° bend becomes 15°, and a true row stays true. For `looks-in-row`. Evidence: an old workshop habit; unverified.
5. **`only-a-picture` "Where is the line, really?"** EXPLAIN COMPARE, depth 3. Press ×10 on Ella's line: 3dp of ink is a 30dp band. Which part is the line? Take a thinner pen, press again. Then ÷10: too short. Add more, press again. After three rounds, tiles: "The drawing has … . The line has … ." For people who ask why. Evidence: Izard, Paasonen. Weak.

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. vanish: 1 walk her sideways until her pole is gone; 2 draw her walk on a map, then watch whether the pole stays hidden. stop-or-run: 2 draw from A to B and stop; 3 lay ray AB although post B has fallen. free-stop: 2 one stall for one walk; 3 one stall free for two walks, then one walk ends sooner and no place works. edge-eye: 1 are four beads in a row; 2 which bead beyond a cloth is in the row of A and B. only-a-picture: has a single depth (3), so one opening.

## 6. The game: Sweet Water

**Goal.** Thirsty travellers are coming. One well is sweet, the rest are salt. Dig the sweet one.

**Rules.** A 324dp square, 54dp a step, holds lettered posts and numbered wells. Lay a rope with one stroke: segment, ray or line. Until you press "Ask" it shows only between its two posts; then it runs its full way. The answer: "The sweet well is on it", or "not on it". Three ropes, then dig.

**Checked field** (steps across, up). Posts A (4, 1), B (1, 4), C (2, 5). Wells 1 (0, 3), 2 (3, 6), 3 (5, 0), 4 (6, 3), 5 (2, 3), 6 (3, 3). Sweet: 3.

- Line BC holds 1 and 2. *Not on it.* Left: 3, 4, 5, 6.
- Ray BA holds 5 and 3. *On it.* Left: 3, 5.
- Segment AB holds only 5. *Not on it.* Dig 3.

Two ropes cannot settle six wells. Only ray BA, line AB or line BC works first. Someone who stops ray BA at A digs well 5: salt.

**Making fields.** Posts come from the inner 5 × 5 places, at least 1.4 steps apart. All wells but one lie on lines through posts; none is nearer than 0.3 steps (16dp) without being on. Try all plans; keep fields that need exactly the ropes given and that segments alone, or lines alone, cannot settle. Our 200 test fields took at most 158 tries.

**Growth** (posts, wells, ropes). 2-3-2, 2-4-2, 3-5-3, 3-6-3, 4-7-4, 4-7-3. Last, make a field; the phone says how many ropes it needs.

**End.** After a lucky dig: "Sweet. But well 5 fitted too." After salt, light the wells that still fitted.

**Why guessing fails.** By script at 4-7-3, random ropes found the well 34% of the time and were sure 11%; good play was always sure. At 3-6-3, `ends-at-ink` found it 35%.

## 7. Problem families

t as in section 3, from first letter to second. A bracketed condition counts 1 if true.

| Family (depth) | Parameters | Difficulty | Answer | Reveals |
|---|---|---|---|---|
| `straight` (1) | 4–6 strokes, any slant; bulge b = 0 or 4–12% | 0.05 + 0.2(slanted) + 0.02(12 − least b) | those with b = 0 | `level-only` |
| `on-it` (2) | 4–5 posts in a row, 0–2 off it by 8–20%; one name | 0.15 + 0.1(not segment) + 0.15(ray read leftwards) + 0.15(some off) | segment 0 ≤ t ≤ 1; ray t ≥ 0; line all t | first three |
| `who-is-out` (2) | 4–6 posts over 300dp; one off by s = 1–4%, or none | 0.25 + 0.1(4 − s) + 0.1(6 posts) | that post, or "none" | `looks-in-row` |
| `cut-tape` (2) | start a 1–60, length 2–40, step 1, 5, 10 | 0.15 + 0.15(step ≠ 1) + 0.1(a > 20) | end − a | `end-mark`; `counts-posts` if step 1 |
| `fence` (2) | n posts 2–20, gap g 1–10 m; or find n | 0.2 + 0.2(find n) + 0.01n | (n − 1)g; length ÷ g + 1 | `counts-posts` |
| `same-rope` (3) | m = 2–5 names from one row of 3–4 letters | 0.3 + 0.05m + 0.15(rays) + 0.1(kinds mixed) | count unlike ones: segment by ends, ray by start and side, line by row | `new-name`, `start-either`, `both-ways` |
| `detour` (3) | A at 0, B at d = 2–20, stop c = −10 to 30 | 0.45 + 0.2(c outside) + 0.1(c < 0) | 2 × the largest of 0, c − d, −c | depth |
| `how-many` lines (3) | n = 3–6 posts; k in a row: 0, or 3 to n − 1 | 0.5 + 0.05n + 0.1(k > 0) | n(n−1)/2, less k(k−1)/2 − 1 if k > 0 | `new-name`: n(n−1)/2 |

The last two are checked by brute force. Difficulties are guesses.

**Fair poses:** every tilt, up to two extra ropes, posts 48dp apart or more. `who-is-out` always offers the squash. Tape may slant; its numbers stay upright.

## 8. Parts of life

| Life | Real use (our estimates, except the pitch) |
|---|---|
| FARM | Fence posts 2–3 m apart, 10–40 of them |
| BUILD | A mason's thread, 3–15 m |
| SPORT | Wickets 20.12 m apart; from exactly side-on, three stumps look like one |
| TRAVEL | Kilometre stones: from 20 to 65 is 45 km |
| PHONE | An unlock stroke from corner to corner takes the middle dot too |
| SCIENCE | Sun, Moon and Earth in a row: an eclipse |

**Misleading:** sagging wires; a queue called a "line"; rails that seem to meet; flight paths on flat maps (g38); torch beams, which fade.

## 9. Hints

| | Depth 1–2 | Depth 3 |
|---|---|---|
| 1 | "Stand behind the first post. What can you still see?" | "Touch one post. Which names could it belong to?" |
| 2 | "Say the first letter. Does the rope start there?" | "Do these two names cover the same places?" |
| 3 | "Now the other end: stop, or run past?" | "Try fewer posts. Then add one." |

For lengths: "Start at the first mark. How many steps to the end?"

## 10. Proof of learning

No ropes or hints. Both report to `on-it`.

1. **The torn map.** Paper runs from 0 to 6 across, 0 to 8 up. One straight road passes (0, 1) and (4, 3), another (0, 7) and (4, 6). Both run off the right edge. Do they meet? Pin where. **At (8, 5)**, judged with `stage.slack`. "Never" suggests `ends-at-ink`.
2. **The camera.** A map shows three stumps in a slanted row; a photo shows *one*. Tap every spot where the camera could be: W and X on the row, beyond each end; Y beside the middle stump; Z a little off the row. **W and X.**

**A week later:** "K, M, N are in a row, in that order. Is K on ray MN? On line MN? Name the ray from M that holds K." **No; yes; ray MK.** "A 30 m fence has a post every 3 m. How many posts?" **11.**

## 11. For the app

**Rule Book: Two posts are enough**

- A 'point' is a place. It has no size.
- 'Segment' AB: from A to B, the shortest way. It has a length.
- 'Ray' AB: starts at A, goes through B, never ends.
- 'Line' AB: never ends either way, has no width. Any two of its points can name it.
- Through two points goes one line, and only one.
- Your example: "You hid C behind A. A, C, B are in a row."

**Opening question:** "How can three poles look like one?"

**Words people might type:** point, line, segment, ray, straight, in a row, collinear, endpoints, arrow over letters, never ends, shortest way, ruler, fence, bindu, rekha, rekhakhand, kiran.

**You can** tell a segment, a ray and a line apart, name each one, and check whether points are in a row.
