# g37 Make it certain

"Extract": only an abstract was read. Geometry checked with our `Reasoner`.

## 1. What the research says

- **Most never get there.** After a year's US course, 30% of 1,520 students mastered proof; 29% could not write one ([Senk, reported here](https://cadrek12.org/sites/default/files/Cirillo%20%26%20Hummer_2019.pdf)). Strong, but old, second-hand.
- **The picture decides.** Told only that a line halves a corner, 28% of 389 students gave just what follows; 56% added four things that only looked true (same article). Moderate. Some then trust nothing in it.
- **Good provers use what is given and name reasons.** Of 20 with good grades, those who solved both proofs used the givens well 100% of the time, the rest 23%. Proper reasons: 86% against 8% ([interviews](https://cadrek12.org/sites/default/files/Cirillo___Hummer_2021.pdf)). Weak: small.
- **Charts with free choice may help.** After such lessons, students chose reasons about 10% better than expected ([Miyazaki](https://files.eric.ed.gov/fulltext/ED599924.pdf)). Weak. In one lesson, two of five proofs [used the ending to prove the ending](https://link.springer.com/article/10.1007/s10649-016-9720-9).
- **Show the searching.** Examples of how a proof is *found* beat usual lessons with [243 pupils](https://link.springer.com/article/10.1007/s11858-008-0105-0), not in every group (extract). Moderate.
- **Certain, yet they check.** Told a rule was true, 47% of 2,663 pupils still wanted the numbers ([Hoyles](https://discovery.ucl.ac.uk/id/eprint/1515594/1/Hoyles2002students193%28text%29.pdf)). Strong; numbers, not shapes.

**So:** make "looks true" and "follows" *feel* different; let reasons show what they need; ask for a second way.

Seed changed: a stepping stone follows one other; a proof step rests on several. Joining facts on a chart exists (Miyazaki; [Incredible Proof Machine](https://www.joachim-breitner.de/publications/Incredible_ITP2016_preprint.pdf)). The weight, paint and borrowed stone are ours: untested.

## 2. The big idea

**A claim is certain when everything it stands on is certain, all the way down to what you were given.**

The "oh!": the leg looked perfect, and it was only painted on the wall. Later: a stone goes, yet the top stands, by a second road.

## 3. Wrong ideas

`R(g)` is `Reasoner(given = g, figure)`. Kite ABCD, drawn even; AC joined.

|id|Wrong rule|Example (truth)|What breaks it|
|---|---|---|---|
|`looks-so`|certain if `fact.holds(figure)`|given only `∠BAC = ∠DAC`: `CB = CD` certain (no)|The bag falls through paint|
|`nothing-seen`|certain only if in the given list|"can't use `AC = AC`" (you can)|Lift one triangle off: both have that side|
|`holds-itself`|step fine if `R(given + goal)` allows it|SSS, using `CB = CD`, to show `CB = CD`: fine (no)|Two planks sink together|
|`right-so-proved`|step fine if its fact follows, whatever reason is named|"all three corners match, so the same": fine (no)|The bracket slides off|
|`wrong-way-round`|a reason and its reverse are one|to *show* `AB ∥ CD`: "parallel lines make equal corners" (reverse needed)|Its socket asks for the parallel you lack|
|`every-stone`|take any given away and it falls|`AB = AD`, `CB = CD`, `∠BAC = ∠DAC`; without the corner, `∠ABC = ∠ADC` falls (stands)|Take it. Rebuild|
|`check-again`|a new figure must be measured|new kite, same stones: "measure `CB`, `CD`" (no need)|Pull it about; the top never moves|

Rows 1–2: Cirillo. 3: Miyazaki. 5: g05's sources. 7: Hoyles. 4, 6: guesses.

**First questions.** Given: `∠BAC = ∠DAC`. "Which are certain now?" (a) that; (b) `AC` is the same in both; (c) `CB = CD`; (d) `∠ABC = ∠ADC`. Truth: a, b. `looks-so`: all. `nothing-seen`: a. Add `AB = AD`. Dev: "`CB = CD`, so three sides match, so the triangles do, so `CB = CD`." Asha: "All corners match, so the triangles match." Has either shown it? (No.) "Dev": `holds-itself`. "Both": `right-so-proved`.

## 4. The signature interaction: What is it standing on?

**Place.** A film set with a painted wall.

**On screen (360 × 600dp).** Task line, 56dp. Wall, 328 × 170dp: the figure, turned by `stage.pose()`. Set, 328 × 262dp: a floor with carved **stones** (what is given, 96 × 48dp); **planks** (claims, 150 × 48dp) hang on threads. Sandbag, brackets and buttons, 48dp.

1. **Paint.** One stone: `∠BAC = ∠DAC`. The plank `CB = CD` has a fine leg. "Will it hold the bag?" Bet. Drop it. Straight through: the leg is paint. Above, the kite leans: the stone still true, `CB` now twice `CD`.
2. **A second stone**, `AB = AD`. Pull B about: `CB` and `CD` always match. "Nothing breaks it. *Why?*"
3. **A bracket.** For the plank `△ABC ≅ △ADC`, choose a reason. Each is a bracket whose sockets show what it needs: *side, corner, side*; *side, side, side*; *corner, side, corner*. SAS clicks on.
4. **Legs.** Drag **up** from a stone to a socket. A leg grows; its pieces glow on the wall. For the third, tap `AC` in the picture: one side, both triangles. Read from the picture what is shared or on one line, never sizes.
5. **It holds.** A line writes itself: `AB = AD, ∠BAC = ∠DAC, AC = AC, so △ABC ≅ △ADC (SAS)`. Pull a leg from this plank up to `CB = CD`. Bag: *thud*. Forty kites flash by; nothing moves.
6. **Two that hold each other.** SSS asks for `CB = CD`, the very plank above. Join them. Looks solid. Bag: both sink.
7. **Take a stone away.** New floor: `AB = AD`, `CB = CD`, `∠BAC = ∠DAC`; top `∠ABC = ∠ADC`. "Which can we spare?" Either of the last two.

First visit: 1–5. **Without dragging:** tap stone, tap socket; *Drop the bag*. Past three storeys, fold finished ones to 28dp.

**For the builder.**

- Sockets full? Judge a plank by its own legs: `Reasoner(legs, fig).check(fact, reason)`. `Right`: the joint holds. A spare leg is not wrong; it "carries nothing".
- A good joint is not enough: in beat 6 both are `Right`. A plank stands only if a walk down its legs ends on stones, never on itself.
- `WrongReason`: "True, but not for this reason." `False`: the wall shows the broken figure. `Unknown`: "I can't tell. Can you build under it?"
- Claims that only happen to be true in the drawing come back as `False` with a picture, also when a point sits on a drawn side (a fault there is fixed). It can take most of a second: off the main thread.

## 5. Ways in

1. **`stand-on`, "What is it standing on?"** Section 4. HANDS, DISCOVER, GUIDED. Depth 2–4. First meetings. Evidence: charts, weak.
2. **`painted-legs`, "Which legs are paint?"** A finished set, two legs false. Tap those you doubt: given? shared? or just looks right? Then **tilt the phone**: real legs slide against the wall, 1dp a degree, up to 14; painted ones stay. Or drag the wall. SEE, PREDICT. Depth 1–3. For `looks-so`, `nothing-seen`. Evidence: the 28%.
3. **`who-says`, "Says who?"** "This shop is honest." *Says who?* "Asha." *Why trust Asha?* "The shop says so." Step down stairs, leaving footprints. Meet your own: no ground. Then Dev's kite. STORY, EXPLAIN. Depth 1–3. For `holds-itself`. Evidence: feedback [helped a few learners, some only with a teacher](https://link.springer.com/article/10.1007/s11858-018-0950-4). Weak.
4. **`from-the-top`, "What would settle it?"** Ella thinks aloud, top down: "I want two sides equal. What gives that? Matching triangles. Which?" One try fails. Watch, fill one gap, do all. GUIDED. Depth 3–4. For long pauses. Evidence: the 243; of 102 college students, those taught to work backwards [did better, even six weeks later in another subject](https://arxiv.org/pdf/2303.11960). Moderate.
5. **`open-floor`, "Lay your own stones".** Top: `∠ABC = ∠ADC`. Floor: empty. Take two of `AB = AD`, `CB = CD`, `∠BAC = ∠DAC`, `∠ACB = ∠ACD`. How many floors work? (Four of six; in the others the corner is not *between*: g17.) MAKE, PLAY. Depth 3–4. For quick people. Evidence: Miyazaki.
6. **`eyes-shut`, "Tell it to someone who can't see".** Ella shuts her eyes. Send sentences, one by one. She nods, or asks "Who told you that?" Accept every order that works. EXPLAIN. Depth 3–4. Writing [may stay hard after charts](https://eprints.soton.ac.uk/445740) (extract). A guess.

## 6. The game: One Goes Tonight

**Goal.** The lamp must stand all night. The crew will borrow **one** stone. Nobody knows which.

**Rules.** A figure, a top plank, six true stones. Fill every place on the floor. Tapped, a stone's pieces glow. Press *Goodnight*. Each stone is lifted in turn: the set rebuilds another way, or falls, and the wall shows a figure that keeps the rest but breaks the top.

**Checked board.** Two straight sticks, AD and BC, cross at M. Top: `AB = CD`. Places: 3.

1. `AM = MD`
2. `BM = MC`
3. `AB ∥ CD`
4. `AD = BC`
5. `AM = BM`
6. `∠AMB = ∠CMD`

Only **1, 2, 3** wins. Lose 1: `∠ABC = ∠BCD` (alternate), `BM = MC`, corners across: ASA. Lose 2: the same from A and D. Lose 3: SAS. Stone 6 is true in any crossing: it adds nothing. Stones 4 and 5 help only together, with 1 or 2. The other 19 all fall.

**Making boards.** List the true facts of a `Riddles.figure`; drop those that follow from nothing. Pick a top and stones. Ask `follows` for every set. Keep the board if a choice wins (so it is always solvable), no smaller one does, at most 1 in 9 wins at level 4, and every losing choice has a broken figure to show. That took at most 232 tries a board (40 made). Ship 60 a level.

**Growth.** (1) Three stones lie there: which one may go? (2) Choose 3 of 4. (3) 3 of 5. (4) 3 of 6. (5) 4 of 6. (6) 4 of 7. (7) Make a board; the phone hunts for wins you missed.

**Why guessing fails.** A random choice wins 25%, 10%, 7%, 10% and 5% at levels 2 to 6. One that at least stands before bedtime wins 9% at level 4. Only first tries are evidence.

## 7. Problem families

A bracket is 1 if true. Difficulties: guesses. `Riddles.make` never failed up to 4 steps (240 tries); at 5, 7 of 60 did.

|Family (depth)|Limits|Difficulty|Answer|Reveals|
|---|---|---|---|---|
|`what-stands` (2)|1–2 stones; 5 facts: given, seen, looking so|`.15+.1(two look so)+.1(seen one)+.15(crowded)`|each with `R(given).follows`|`looks-so`, `nothing-seen`|
|`which-legs` (3)|a plank, its bracket, 4–6 standing facts; tap its legs|`.25+.08(legs−1)+.05(facts−4)+.15(words only)`|any smallest set where `check` is `Right`|`right-so-proved`, `wrong-way-round`|
|`find-paint` (3)|3–6 lines; one spoiled (looks, loop or reason), or none|`.35+.05(n−3)+.1(loop)+.1(none)`|first line where `check(…, from = lines above)` is not `Right`|`looks-so`, `holds-itself`, `right-so-proved`|
|`build-up` (4)|`Riddles`, 1–5 steps|`.3+.1(steps−1)+.1(needs a seen fact)+.1(no brackets)`|any order, every line `Right`, top reached|`holds-itself`, `wrong-way-round`|
|`may-go` (3)|3–4 stones; which can we spare?|`.4+.1(n−3)+.1(none or two)+.1(no set)`|each g with `R(given − g).follows(top)`|`every-stone`|
|`new-one` (2)|a proof; a new figure keeps all stones or lacks one|`.25+.15(lacks one)+.1(very different look)`|keeps all: certain. Else: can't tell|`check-again`, `looks-so`|

**Fair poses.** Any turn or flip; thin only in `new-one`. Mark only what is given. A fact must be exactly true in the drawing, or off by over 15%. Name each corner one way.

## 8. Parts of life

|Life|Stones, then top|Size|
|---|---|---|
|BUILD|a door frame's opposite sides match, and its corner-to-corner lines; so its corners are square|90 × 200, both 219 cm|
|GAMES|sudoku: printed numbers, then "this must be 7, because…"|9 × 9|
|SCIENCE|sunbeams are parallel, so a shadow's angle is the angle at the Earth's centre: [Eratosthenes](https://en.wikipedia.org/wiki/Eratosthenes)|7.2°, 1/50 of a turn|

**Misleading.** In court, 'proof' is strong evidence. A real table may stand on three of four legs; our planks cannot.

## 9. Hints

||Depth 1–2|Depth 3|Depth 4|
|---|---|---|---|
|1|"Who told you that?"|"What would give you the top?"|"Which two triangles hold both pieces?"|
|2|"Cover the picture. Which do you still know?"|"Read the bracket. Which socket is empty?"|"Is there a piece they share?"|
|3|"Could it lean, and keep the stones?"|"Is that leg from below, or from above?"|"Now pretend one stone is gone."|

## 10. Proof of learning

No set, bag or brackets.

1. **The odd stool (depth 3).** "A folding stool has two straight legs, 52 cm and 44 cm. One bolt goes through the middle of each. Floor flat. Is the seat level? Why?" **Yes:** halves match, corners across match: SAS. So alternate corners are equal: seat ∥ floor. "The bolt is off the middle of one leg. Still certain?" **No.** Reports `build-up`.
2. **The impossible proof (depth 4).** A sketch, marked "not to scale", with five lines "showing" that *every* triangle has two equal sides, an [old trick](https://en.wikipedia.org/wiki/Mathematical_fallacy). From O, where the line halving corner A meets the square-on line through BC's middle, drop square-on lines to E on AB and F on AC. Then `AE = AF` and `EB = FC` (both true). "So AB = AE + EB = AF + FC = AC." Which line is paint? **The last:** only the sketch puts both E and F *between* the ends. With AB 8, AC 5, BC 7: 6.5 + 1.5 = 8, but 6.5 − 1.5 = 5. (One is always outside: 10,000 tried.) Reports `find-paint`.

**A week later, words only.** "ABCD: `AB = AD`, `CB = CD`. Dev: 'Corners B and D match, so triangles ABC and ADC match. So corners B and D match.' Is his ending true?" **Yes.** "Has he shown it?" **No: it holds itself up.** "Mend it." **AC is shared: SSS.**

## 11. The page and the words

**Rule Book: "What does it stand on?"** Start from what is given. From an honest picture, read only what is shared or on one line. Every step needs a reason, and all it asks for. Never use the ending itself. Then it holds for every such figure, unmeasured. ('Given', 'proof', 'theorem'.)
Symbols: `AB = AD, ∠BAC = ∠DAC, AC = AC ⇒ △ABC ≅ △ADC (SAS) ⇒ CB = CD`. Example: their own first set.

**Opening question:** "How can you be certain of a length nobody has measured?"

**Words people type:** proof, prove that, given, theorem, statement and reason, two column proof, hence proved, QED, sabit karo, siddh karo, upapatti, pramey.

**You can** build a reason from what you were given, spot a leg that is only paint, and find a second way.
