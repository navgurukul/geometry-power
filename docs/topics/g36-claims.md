# g36 Always, sometimes, never

"Extract": we read only an abstract, search summary or second-hand report. Counts checked by script.

## 1. What the research says

- **Most think a claim and its reverse say the same.** 71% of 2,663 stronger English pupils, about 13, did. Another 15% changed to "no" along the way. 18% called a false claim true because some cases fitted ([Hoyles](https://discovery.ucl.ac.uk/id/eprint/1515594/1/Hoyles2002students193%28text%29.pdf)). Strong; numbers, not shapes.
- **A breaker that breaks nothing.** "Equal diagonals, so a rectangle": of 150 strong pupils, 63 offered a wrong breaker, 23 a right one. Some broke the reverse ([Zaslavsky](https://files.eric.ed.gov/fulltext/ED427972.pdf), p. 4-229). Moderate; geometry.
- **One is not felt to be enough.** 18% in a 1981 study ([reported here](https://arxiv.org/pdf/2108.07393)). Weak, extract. Many expect a breaker even after a proof ([review](https://opencourses.uoa.gr/modules/document/file.php/MATH128/%CE%94%CE%B9%CE%B4%CE%B1%CE%BA%CF%84%CE%B9%CE%BA%CF%8C%20%CF%80%CE%B1%CE%BA%CE%AD%CF%84%CE%BF/%CE%86%CF%81%CE%B8%CF%81%CE%B1%20%CE%B3%CE%B9%CE%B1%20%CE%BC%CE%B5%CE%BB%CE%AD%CF%84%CE%B7/Do%20Theorems%20Admit%20Exceptions.%20Solid%20Findings%20in%20Mathematics%20Education%20on.pdf)). Moderate.
- **Describe the breaker, then rule it out.** Taught this, nine of ten pupils of 13 used it, four firmly ([Yopp](https://cadrek12.org/sites/default/files/Yopp%20et%20al%202020%20JMB.pdf)). Weak: no comparison.
- **Rules about people are easier.** 24 students got 75% right on "to take this, you must pay that", 25% on letters and numbers ([Cosmides](https://cep.ucsb.edu/wp-content/uploads/2023/05/socexcog89.pdf)). Moderate. For shapes: unverified.

No trial of "always, sometimes, never" [alone](../research/pedagogy.md).

**So:** make "every case" visible; keep 'if' and 'then' apart; test both directions, then ask "same?". We changed the seed: pulling one figure hides all the others.

## 2. The big idea

**A claim speaks about every case its 'if' lets in: one case that fails ends it, and no number of cases that fit can finish it.**

The "oh!": a thousand triangles agree. Then one hair-thin dark line.

## 3. Wrong ideas

P is the 'if', Q the 'then'. A breaker has P, not Q.

|id|Wrong rule|Example|What breaks it|
|---|---|---|---|
|`few-fit`|"always" if five neat triangles fit: all sides the same; half a square; 70°, 70°, 40°; sides 3, 4, 5; sides 5, 6, 7. Skip if none has P|K, below: "always" (sometimes)|A thousand dots; one line|
|`one-fit-some`|"sometimes" once one fits|"wide, so the other two are sharp": "sometimes" (always)|Hunt the dark. None. Why?|
|`one-not-enough`|one breaker among fits: "still true"|K after 100°, 40°, 40°: "not finished"|'Every' cracks at the first dark spot|
|`if-ignored`|breaker = not Q|K: takes 110°, 45°, 25°|The spot is outside the tape|
|`fit-as-breaker`|breaker = P and Q|K: offers half a square|Two lamps: both lit, nothing broken|
|`reverse-same`|reverse gets the claim's verdict|"two sharp corners, so the third is wide": "always" (sometimes)|Swap the tiles|
|`named-only`|checks only the cards named: P, Q|"wide, so two the same": those two (truth: wide, all different)|Turn it. Could it have broken the rule?|
|`true-is-enough`|a definition only has to be true|square = "four sides, all the same": "yes" (lets others in)|A leaning tile obeys|

Rows 1, 3–6: section 1. Row 7: Cosmides. The rest: guesses.

**First probe.** K: "If two sides are the same, no corner is wide." Always, sometimes, never? (Row 1: always.) "Tap each breaker": (a) 45°, 45°, 90°; (b) 100°, 40°, 40°; (c) 110°, 45°, 25°; (d) 75°, 60°, 45°. Truth: b. Row 4: b, c. Row 5: a. "Is K finished?" (Row 3: no.) "Turned round, does it say the same?" (Row 6: yes.)

## 4. The signature interaction: One sheet holds every triangle

**The sheet.** Lay a triangle on its longest side; zoom that to 280dp. The third corner is then at most 280dp from either end. So every triangle has a place inside two crossing arcs, 242dp tall. Lewis Carroll [used this region](https://math.mit.edu/~edelman/publications/random_triangle.pdf) in 1884. The rubbing is ours.

**On screen (360 × 600dp).** Task line, 56dp. Claim, 56dp: two word tiles, 'if' and 'then'. Scene, 328 × 328dp: a brass plate under paper, turned by `stage.pose()` (at any turn it needs only 280dp). A wax stick, its tip 36dp above the finger. Three 48dp stamps: *always, sometimes, never*.

1. **Land yours.** "Draw any triangle" (`SketchPad`, or three taps). It turns, zooms and pins its place. "Another, very different."
2. **A loud claim.** A parrot: "Every triangle has a wide corner!" Rub. Each spot *is* one triangle, drawn live from base to tip. Gold where the parrot is right, dark cross-hatching where wrong. A gold hill grows. At the first dark spot 'every' cracks into 'some'.
3. **The thin line.** "The three sides are always different." Tap *Throw 1,000*: all gold. Bet. Rub across: a hair-thin dark line up the middle, two along the edges. "A thousand for, one against. Which decides?"
4. **Tape.** "If one corner is wide, the other two are sharp." Tape closes round the hill; `wide → two sharp` prints. Outside, plain dots: "He never spoke about these." Inside, all gold.
5. **Turn it round.** Swap the tiles. Every triangle has two sharp corners, so the tape jumps to the whole sheet. Only the hill is gold. Same words, new claim.
6. **Why can't you?** "No triangle has two square corners." No dark anywhere. Stand both sides up straight: they run side by side and never meet. *That* earns 'always', not the rubbing.

First visit: beats 1–3. **Without dragging:** tap a place; arrows move the tip 4dp; `Next edge` jumps to a colour change.

**Builder.** Colour by formula, never by `verdict`. Tip C, base AB: *wide* is within 140dp of AB's middle; *two the same* is the middle line or an arc; *lanky* (one side more than twice another) is within 140dp of A or B. Thin lines catch the tip within 3dp.

## 5. Ways in

1. **`rub-sheet`, "One sheet holds every triangle".** Section 4. HANDS, SEE, DISCOVER. Depth 1–4. First meetings; `few-fit`. Evidence: one undergraduate, thinking in sets, [rebuilt the logic](https://par.nsf.gov/servlets/purl/10463933), weak; this sheet, unverified.
2. **`draw-breaker`, "Draw the one that spoils it".** Hear a claim. Draw (`SketchPad`, or tap dots). Two lamps: *if*, *then*. Both lit: it fits. *If* only: broken. *If* dark: "He never spoke about that." MAKE, PLAY. Depth 1–2. For `fit-as-breaker`, `if-ignored`. Evidence: Zaslavsky, Yopp.
3. **`must-turn`, "Which must you turn over?"** A train guard: "If she has no ticket, she must be under 5." Cards: *no ticket; ticket; age 4; age 9*. Turn as few as you can: **no ticket, age 9**. Then triangle cards. STORY, PREDICT. Depth 2–3. For `named-only`. Evidence: Cosmides.
4. **`across-table`, "Turn the phone round".** One claim is printed twice, the second upside down and reversed. Lay the phone between two people, or turn it round. Each end stamps a verdict. "Must you two agree?" COMPARE, SEE. Depth 2–3. No sensor; lock rotation. Or tap *Turn*. For `reverse-same`. Evidence: Hoyles's 15%; the turning is a guess.
5. **`worked-five`, "It worked five times".** Tap dots on a ring; threads join them all. Pieces: 1, 2, 4, 8, 16. Bet on six dots. They light one by one: **31**. PREDICT, DISCOVER. Depth 2–3. For `few-fit`. Evidence: it raised doubt in [one class](https://nrich.maths.org/6664), weak. Let no three threads meet: even spacing gives 30.
6. **`two-books`, "Two books, one word".** Euclid's 'isosceles' has [only two](https://sites.pitt.edu/~jdnorton/teaching/HPS_0410/chapters/non_Euclid_fifth_postulate/Elements.html) equal sides; newer books say at least two. Make a shape one book takes and the other refuses. Watch one, finish one, do one. Can't? They say the same. COMPARE, GUIDED, EXPLAIN. Depth 3. For `true-is-enough`. A guess.

## 6. The game: Tale Night

**Goal.** Six people on a rooftop tell tales about triangles. One is honest. Silence the rest with three drawings.

**Rules.** Tales are 48dp picture strips in two columns; tap one for its sentence. Below, a cloth of 7 × 6 dots, 48dp apart. Tap three corners; lengths and square corners show. Make three, then *Show them*; no tale moves before. A tale falls if a drawing has its 'if', not its 'then'. 'Lanky' means one side is more than twice another.

**Checked night.**

1. If two sides are the same, it is not lanky.
2. If it is not lanky, two sides are the same.
3. If a corner is wide, two sides are the same.
4. If two sides are the same, no corner is square.
5. Every triangle has two sides the same.
6. If one corner is wide, the other two are sharp.

Tale 1 falls only to *same, lanky*: (0,0), (2,0), (1,5). Tale 4 only to *same, square*: (0,0), (3,0), (0,3). Neither touches 2, 3 or 5; one drawing must break all three: *wide, all different, not lanky*: (0,0), (5,0), (6,4), sides 5, 4.1, 7.2. Tale 6 is honest (beat 6).

**Making nights.** Triangles on dots come in ten sorts (same or different; square, wide or all sharp; lanky or not). The other two cannot exist: two equal sides together beat the third, so *same and lanky* is all sharp. Take five false tales of 52, with an 'every' and a tale beside its reverse. Keep them if three sorts break all five, in at most two ways, and two cannot: 736 of 150,000 tries. Add an honest one: at least two sharp corners; wide (or square), so the other two sharp; same and wide, so not lanky; same and lanky, so all sharp. These held on 130,922 triangles, exactly.

**Growth.** (1) Three 'every' tales, one drawing. (2) Add 'if'. (3) As above. (4) First say which will fall. (5) Four-sided tales. (6) You tell one, from tiles; Ella gets three drawings. She fails: is it true, or was she unlucky?

**After a miss.** A standing tale shows its lamps for each drawing. Change one. Only the first showing is evidence.

**Why guessing fails.** Three random triangles win this night 0.1% of the time; ignoring 'if', 1%; one tale at a time, 17%. Over all 736: 1%, 5%, 28%.

## 7. Problem families

`sorts`: the ten, plus all sides the same. A bracket is 1 if true. Difficulties: guesses.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`verdict` (3)|P (or 'every') and Q from: two same, three same, all different, square, wide, all sharp, no wide, lanky, not lanky; or an honest tale. Choose the verdict first|`.25+.15(if)+.2(always)+.15(one sort breaks)+.1(no sheet)`|every sort in P has Q: always; none: never; else sometimes|`few-fit`, `one-fit-some`, `if-ignored`|
|`tap-breakers` (2)|false claim; 4–6 triangles; at least one breaks, one fits, one lacks P|`.2+.05(n−4)+.15(if)+.1(two break)`|P and not Q|`if-ignored`, `fit-as-breaker`|
|`draw-breaker` (2)|false claim, breakable on dots|`.25+.4(1−s/11)`, s = sorts that break|any such drawing|same two|
|`both-ways` (3)|a claim and its reverse|`.4+.15(both always)+.1(words only)`|two verdicts|`reverse-same`|
|`must-turn` (3)|four cards: P, not P, Q, not Q|`.45+.2(shapes)`|P and not Q|`named-only`|
|`what-now` (2)|n tried, 1–500; f failed, 0–2; N cases in all: a number, or no end|`.2+.15(f=0)+.15(N known)+.15(n>50, no end)`|f>0: broken. f=0, n=N: always. Else: not settled|`few-fit`, `one-not-enough`|
|`same-word` (3)|two sentences for one word|`.45+.15(same)`|same, or a shape only one lets in|`true-is-enough`|

Of 81 plain claims, 55 are sometimes, 20 never, 6 always. `few-fit` is wrong on 20.

`same-word`, checked on 7,398 four-sided shapes: three square corners say the same as four; two do not (1,080 fail). With four equal sides, one is enough.

**Fair poses.** Any. Mark equal sides and square corners. Nothing may *almost* fit: from 80° to 100°, only 90°; unequal sides differ by 15%. Judge finger drawings with `slack` 0.1.

## 8. Parts of life

|Life|Claim|Truth|
|---|---|---|
|MONEY|"A note worth more is longer." [₹10 to ₹500](https://paisaboltahai.rbi.org.in/rupees-ten.aspx): 123, 129, 135, 142, 146, 150 mm|always, for these six|
|BUILD|"Four 20 cm sides, so it fits a 20 cm square hole"|sometimes. Leaning to 80°: 25.7 and 30.6 cm corner to corner, not 28.3|
|FARM|"Longer fence, bigger field"|sometimes. 100×10 m: 220 m, 1,000 m². 40×40 m: 160 m, 1,600 m²|
|GAMES|"A chess bishop stays on its colour"|always: each slanting step keeps it|
|NATURE|"If it is a bird, it flies"|sometimes: ostrich|
|TRAVEL|the ticket rule ([under 5 free, no seat](https://www.deccanherald.com/india/railways-says-no-change-in-rules-ticket-fare-still-not-charged-for-children-under-5-1136995.html), extract)|for `must-turn` only|

**Misleading.** Breaking a rule does not make it false. "If you finish, you may play" often means "only if". In talk, "always" is "nearly always". Here, 'every' means every.

## 9. Hints

- **Depth 1.** "Make a strange one." → "Is he right here?" → "Rub near the edges."
- **Depth 2.** "Does it have the 'if'?" → "Say what a breaker needs: two things." → "Keep the first. Spoil the second."
- **Depth 3–4.** "Which shapes is he talking about?" → "Turn the words round. Test." → "What stops you breaking it?"

## 10. Proof of learning

No sheet, tape or lamps.

1. **One straight cut (depth 3).** "'Cut a straight-sided shape once, straight across: two pieces.' Break it. Add an 'if' that saves it. Does it work backwards?" **A dented shape:** (0,0), (4,0), (4,3), (2,1), (0,3), cut level at height 2, gives three. **"If it has no dent"** ("a triangle" also holds, but says less). **Yes:** at any dent, some cut goes in twice. Reports `both-ways`.
2. **Six notes (depth 2).** Sizes given: ₹10 and ₹20 are 63 mm wide, the rest 66. "'Worth more, so longer.' Certain, for these six?" **Yes: all checked.** "'Longer, so wider'?" **No: ₹10 and ₹20.** "A claim fitted all 500 triangles you drew. Certain?" **No.** Reports `what-now`.

**A week later, words only.** "'If all three sides are the same, all three corners are sharp.' Asha shows sides 5, 6, 7: all sharp, all different. Did she break it?" **No:** the 'if' is missing. "What did she break?" **The reverse.**

## 11. For the app

- **Rule Book: "One is enough."** "A claim covers every case its 'if' lets in. One breaker, with the 'if' but not the 'then', ends it. Fits never finish it; a reason does. Turned round, it is a new claim. A definition works both ways." `A → B`; breaker: `A, not B`; reverse: `B → A`; definition: `A ↔ B`. ('Counterexample', 'converse'; 'acute' is sharp, 'obtuse' wide.) `Geo` draws → but not ↔. Example: the learner's own breaker.
- **Opening question:** "A thousand triangles say you are right. Could you still be wrong?"
- **Words people type:** always sometimes never, true or false, if then, converse, counterexample, prove wrong, logic, reasoning, statement, definition, kathan, vilom, pratyudaharan.
- **You can** break a false claim with one drawing, and tell "if this, then that" from its reverse.
