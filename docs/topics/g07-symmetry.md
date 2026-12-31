# g07 Fold it and see

"Extract": only an abstract or search extract was read. **Up** = ways a cut-out drops back into its hole face up in one full turn. **Down** = ways it drops in face down.

## 1. What the research says

- **"Two equal halves" is taken for a fold line.** Of 28 trainee maths teachers, 16 called a parallelogram symmetrical, with two or four lines ([Karadeniz](https://dergipark.org.tr/tr/download/article-file/201375)): weak, small. 21% of nine-year-olds gave it a line (Ryan and Williams, second hand in [Bütüner](https://dergipark.org.tr/en/download/article-file/500672)).
- **Folds and turns get mixed.** Of 757 Australians in Years 4–10, under 3% drew all fold lines correctly on five shapes. Of 296 studied closely, 3.5% placed both turn-only shapes rightly. The commonest wrong mark: an upright middle line ([Seah and Horne](https://merga.net.au/wp-content/uploads/DOCS/common/Uploaded%20files/Annual%20Conference%20Proceedings/2019%20Annual%20Conference%20Proceedings/RP_Seah_Horne.pdf)). Moderate: one task.
- **Finishing a figure is harder than spotting.** Of 147 Turkish Grade 8 pupils, 91% drew the twin across an upright line beside the figure, 53% when it cut the figure, 52–69% when it cut and slanted. Many *turned* the figure instead ([Köse](https://dergipark.org.tr/en/download/article-file/87283)). Moderate.
- **Eyes notice flips more easily than turns,** and upright flips more than level ones ([review](https://www.mdpi.com/2073-8994/6/4/975)). Strong, but only about noticing.
- **Predict, then see at once.** A confident wrong guess makes the answer surprising, so it sticks ([review](https://pmc.ncbi.nlm.nih.gov/articles/PMC8642250/)). Moderate; simple facts only.
- **Folding is not magic.** After six lessons, about 90 pupils rose from 42% to 50% on a folding test, with [no comparison group](https://pmc.ncbi.nlm.nih.gov/articles/PMC5318486). Weak.

**So:** start with the figure that fools people; test folds and turns on the *same* paper; make learners produce; tilt everything. The seed stays as one way in: it cannot show why a parallelogram fails.

## 2. The big idea

**A shape has symmetry when you can flip it over a line, or turn it, and it fits its own hole again.**

**The "oh!":** a parallelogram splits into two equal halves, yet no fold will ever match them. And **down is always 0 or equal to up.**

## 3. Wrong ideas

`F` = `traits(ps).folds.size`, `T` = `traits(ps).turns`, `n` = corners.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`halves-fold`|a line that makes two equal pieces is a fold line: `n` if `T` and `n` are even, else `F`|parallelogram: 4; truth 0|Fold it. Blue stays bare, orange hangs out.|
|`upright-only`|counts only folds within 10° of upright|square tilted 20°: 0; truth 4|Turn the page. The creases come too.|
|`sides-are-lines`|fold lines = sides: `n`|isosceles triangle: 3; truth 1|Try all three.|
|`turn-is-fold`|if it turns, it folds: `F := T` when `T > 1`|three-blade fan: 3; truth 0|Flip it over. The blades lean the other way.|
|`start-twice`|`T + 1`|five-point star: 6; truth 5|Ink the hole's notches. The last is the first.|
|`last-missed`|`T − 1`|star: 4|Same notches.|
|`half-turn-copy`|finishes a figure by `p → 2C − p`, C the middle of the fold|fold up the page through (0, 0), dot (2, 3): put at (−2, −3); truth (−2, 3)|Fold: wet ink prints elsewhere.|
|`fold-adds-one`|k folds give `k + 1` layers|3 folds, one loose snip: 4 holes; truth 8|Count the paper's edges.|

Rows 1, 2, 4, 7: section 1. Row 5: a [teaching note](https://www.thenational.academy/teachers/programmes/maths-secondary-ks3/units/geometrical-properties-similarity-and-pythagoras-theorem/lessons/rotational-symmetry). Rows 2 and 6: [test-bank notes](https://arbs.nzcer.org.nz/resources/star-symmetry). The rest: our guesses. When `T = 1`, accept "none" and "0", then say, "The full turn counts, so we write 1." A fan is a ring of 2k corners at radius 1 and 2.2 in turn, the outer ones 25° off midway.

**First question:** a tilted parallelogram with four faint lines (corners, side middles). "Tap every line that folds it into matching halves, or *none*." (None.) Next, a tilted isosceles triangle: 3 means `sides-are-lines`. A three-blade fan: 3 means `turn-is-fold`. Taps on the parallelogram but neither of these: `halves-fold`. A tilted square: 0 means `upright-only`.

## 4. The signature interaction: Where can this corner land?

**Place.** A paper-cutter's bench. The paper is **blue in front, orange behind**. Its sheet lies beneath, with the hole.

**On screen.** A 328 × 300dp bench. The parallelogram is 8 cm by 5 cm with a 60° corner, drawn at 20–23dp per cm, posed. Corners A–D have 48dp tabs. Below: a task line, two 48dp buttons.

1. **Bet.** "Could one straight fold make the halves match?" *Yes* or *No*.
2. **Pull a corner.** The paper folds as the finger moves. The crease lies halfway between the corner's old and new places, square-on to its path. Orange slides over blue. Near another corner it snaps (12dp).
3. **Look.** A sits on B, but C misses D by 5.0 cm. Bare blue and hanging orange are hatched. Let go: a pale crease stays.
4. **Try the rest.** A on D: B misses C by 8.0 cm. A on C: B and D should stay put, but each slips 3.4 cm (B would miss D by 6.1 cm, so the nearer partner is itself). Or A stays, so B must land on D: then A has moved 5.6 cm. "Is there anywhere else for A?" No: a matching fold carries corners to corners. **Four tries, and it is certain.**
5. **Mend it.** Pull D; C follows, and the four creases stay live. When A becomes a square corner, creases one and two close. When AD is 8 cm (equal sides), three and four close. Each becomes a dashed line: 'line of symmetry'.
6. **Into the hole.** Undo. Drag the paper's rim round over its hole. It drops twice in a full turn, inking a notch each time: 'turn symmetry of order 2'. Tap **Flip**: orange up. It never drops. A card fills: *up 2, down 0*.
7. **Change paper.** Isosceles triangle 1, 1. Square 4, 4. Fan 3, 0. Star: up 5, and one orange fit found. "How many orange in all?" **5: once it fits, every turn that worked before works again.**

**Without dragging:** tap a corner, then where it should land; arrows move D by 1 cm and turn the paper by 15°, or to the next near fit. Code: `Move.flip`, `Move.spin`, `cut`, `traits`.

## 5. Ways in

1. **`corner-home` "Where can this corner land?"**: HANDS, DISCOVER. Depth 1–3. Section 4. For people who trust their hands. Karadeniz and Seah show the need; the action is our guess.
2. **`snip-first` "Snip before you open"**: PREDICT, MAKE. Depth 1–2. Fold a sheet once, twice or three times. Cut any shape with a finger, or tap a ready one. Lay pale dots where holes will be; then it opens, fold by fold. Real paper is offered. For `fold-adds-one` and guessers. Evidence: the prediction review.
3. **`cut-on-fold` "Half a kurta"**: STORY, MAKE. Depth 1–2. A tailor has chalked half a neckline along a slanted fold. Draw the rest (`SketchPad`, or tap corner spots), then fold: gaps glow. Judge corners with `slack(LENGTH)`. For `half-turn-copy`, and good spotters who cannot produce. Evidence: Köse.
4. **`upside-words` "Words that survive"**: PLAY, SEE. Depth 1–2. Four words in capitals we draw ourselves (fonts are not exact). Bet which reads the same upside down, then turn the upright phone (`Tilt.turn` past 150°) or tap *Half turn*. NOON, SIS and SWIMS survive; MOM becomes WOW. DICE folds on a level line but does not survive the turn; HOH does both. For lovers of words. Our guess.
5. **`spoil-it` "One dot too many"**: COMPARE, DISCOVER. Depth 2–3. A square rangoli has up 4, down 4. Add one dot off the centre. Where must it go so *one* fold survives? On a fold line. For people who like breaking things. Our guess.
6. **`every-try` "Have we tried everything?"**: GUIDED, EXPLAIN. Depth 3–4. Ella settles the parallelogram: list where A can land, strike each out with a reason. Fill gaps for a scalene triangle, then do a kite alone: one crease lives. For people who say "it just doesn't". Evidence: worked examples showing the *search* helped 243 Grade 8 students prove ([extract](https://link.springer.com/article/10.1007/s11858-008-0105-0)).

**First task at each depth, as built (26 Dec 2026).** A return visit opens with another task, not the same one with new numbers. corner-home: 1 bet whether any fold matches a leaning parallelogram; 2 mark every landing first (answer: nowhere); 3 the same in your head for a rectangle or rhombus, where two work. snip-first: 1 fold, snip, say where the holes are; 2 reverse: cut so it opens with only 2 holes, then 1. cut-on-fold: 1 print the corners of half a pocket; 2 the print is given, find the fold. upside-words: 1 bet which words survive; 2 finish half a word so it reads the same upside down. spoil-it: 2 spoil a rangoli with one dot; 3 it is already spoiled, win one fold back with one more dot. every-try: 3 Ella gives the reasons for a parallelogram; 4 judge an almost-square alone (none work), then a rhombus.

## 6. The game: Any way up

**Goal.** A station gate reads square cards by their holes. Travellers push them in any way: four turns, either face. The boss orders how many must work, exactly: "**2 face up, 0 face down.**"

**Rules.** Punch more holes, never fewer. You get only the fewest punches that can do it. Plan with pale dots, then **Open the gate**. Eight travellers try, one for each way; blocked ones see which hole did it. Some orders are impossible: stamp them **"No such card"**.

**Checked board** (columns A–D, rows 1–4 from the top). Holes: **D1, B2, C4**. Order: 2 up, 0 down. Three punches.

- Send each hole through a half turn: D1 → **A4**, B2 → **C3**, C4 → **B1**. Every other three fail.
- Folding on the upright line (A1, C2, B4) gives 1 up, 1 down.
- 2 up, 2 down would need five.

**Making boards.** Spread 1–4 random holes by moves with the ordered up and down; keep the card if its counts are exact. Remove 2–4 holes, so it is always solvable. By search, keep boards where no fewer punches work and at most two answers exist. Over 1,500 boards the slowest took 101 tries; after 300, use the board above. Accept *any* card that meets the order.

**Growth.** (1) 1 up, 1 down. (2) 2 up, 2 down. (3) Turns only: 2, 0 and 4, 0. (4) Impossible orders mixed in: 2 up, 1 down; 3 up. (5) 5 × 5 card (62dp cells), with a centre hole. (6) Six-sided card of 24 triangles: 1, 2, 3 or 6 up. (7) You give Ella orders and catch her mistakes.

**Why guessing fails.** Random punches win 2% of 4 × 4 boards, 0.4% of larger ones. Always folding loses every turns-only order. Without "0 or equal" you cannot refuse.

## 7. Problem families

A bracket is 1 if true, else 0; `tilt` is `look.tilt`. Circles fold endlessly: never count them.

|Family|Parameters|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`count-folds`|`n` 3–8, from `make`, or fans|`0.10+0.20(F=0, T>1)+0.15(F<n)+0.15(no upright or level fold)+0.15tilt`|`F`|first four ids|
|`ways-round`|`T` 1–8|`0.15+0.15(F=0)+0.04(T−1)+0.15tilt`|`T`|`start-twice`, `last-missed` (not at T = 1), `turn-is-fold` (answers `F`)|
|`open-up`|k = 1–3 middle folds, the third slanted; one snip: loose, on one fold, or at the closed corner|`0.10+0.20(k−1)+0.15(on a fold)+0.10(slanted fold)+0.10(choose the picture)`|`2ᵏ`; `2ᵏ⁻¹` on a fold; 1 at the closed corner|`fold-adds-one` (loose, k > 1)|
|`other-half`|2–5 loose corners on a grid; fold upright, level or 45°|`0.10+0.05corners+0.25(slanted)+0.15(no grid)+0.10(freehand)`|`flip` of each|`half-turn-copy`|
|`lands-on`|`n` 3–8, a true fold line; which corner lands on X?|`0.15+0.15(slanted)+0.03n+0.15tilt`|corner `(k − i) mod n`|`half-turn-copy` (even `T` only)|
|`fewest-more`|a card and an order, 1–4 holes short|`0.30+0.08holes+0.10(turns only)+0.10(5 × 5)`|fewest added, by search|`turn-is-fold` (fewest for equal up and down)|
|`what-follows`|no picture; up or down given, m = 2–8|`0.45+0.15(can't tell)+0.03m`|"down is 5" → up 5; "up is 6" → down 0 or 6; "six sides" → can't tell|`turn-is-fold`, `sides-are-lines`|

**Fair poses:** any turn, any size. No squashing: it kills the symmetry. Near misses are 10° or 15% off. In `other-half`, leave out halves whose half-turn copy is also right.

## 8. Parts of life

- **BUILD:** cloth cut on the fold: 34 cm shoulders need 17 cm drawn (our estimate). A spanner fits a 10–24 mm nut 6 ways.
- **PHONE:** a USB-C plug fits [a socket about 8.3 × 2.6 mm](https://en.wikipedia.org/wiki/USB-C) two ways.
- **GAMES:** court cards, about [63 × 88 mm](https://en.wikipedia.org/wiki/Standard_52-card_deck), are double-headed: the picture has up 2, no fold line.
- **COOKING:** a square tin's lid goes on 4 ways, a lunch box's (16 × 11 cm) 2.
- **ART:** rangoli. **TRAVEL:** five-spoke wheels.

**Misleading.** Faces: the sides differ by [about 0.8 mm](https://pubmed.ncbi.nlm.nih.gov/30511968/) on average (extract). Say "nearly", for butterflies and snowflakes too. Avoid national and religious signs.

## 9. Hints

- **Depth 1.** "Pull one corner onto another." → "Is any blue left bare?" → "Turn the page until your crease stands up. Look again."
- **Depth 2.** "Equal halves, or matching halves?" → "Which corner should land on this one? Is it as far from the crease?" → "Ink one corner. Count only when the shape drops."
- **Depth 3–4.** "Where could this corner land? List every place." → "What must be equal for that landing to work?" → "If it fits face down once, what happens when you turn it?"

## 10. Proof of learning

No creases, no hole, new poses. Answers checked.

1. **Two twins.** Two identical paper triangles, sides 3, 4 and 5 cm. Join them along a matching side; you may flip one. "Make a shape that a half turn leaves the same but no fold does." **Turn one half round, unflipped, and join on the 3 or the 4: a parallelogram.** "Which join gives both?" **The 5, turned: a 3 by 4 rectangle.** Every flipped join has one fold line, up 1.
2. **The lazy painter.** An app copies a painted piece by every flip and turn the pattern allows. "Cut the smallest piece you must paint." Square tile: **one eighth**. Three-blade fan: **one third**. Parallelogram: **one half**. Always 1 ÷ (up + down). Accept any piece whose copies cover all, then ask, "Smaller?"

**A week later, words only.** "You fold a napkin in half, then in half again, and snip off the corner where both folds meet. What do you see when it opens?" (**One hole, in the middle.**) "A badge fits its hole exactly three ways face up. Could it have just one fold line?" (**No: none or three.**)

## 11. For the app

- **Rule Book:** "Fold on a line of symmetry and nothing sticks out. Equal halves are not enough. Order: how many ways a shape fits its hole in one full turn. Fold lines: none, or as many as the order." Symbols: `order n ⇒ 0 or n fold lines`.
- **Opening question:** "This shape cuts into two equal halves. So why can't you fold it in half?"
- **Search words:** symmetry, symmetric, mirror line, fold, matching halves, rotational symmetry, order, pattern, rangoli, butterfly, upside down, samamiti.
- **You can** tell whether a shape folds or turns onto itself, count the ways, and finish one from half.
