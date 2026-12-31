# What geometry adds to the algorithms

Extends `algorithms.md`. Code: `core/learn/Look.kt`, `Depth.kt`, `Gauge.kt`, `Hand.kt`, joined in `Learner.after`. **(G)** = our guess. Simulations use made-up learners: they show the sums work, **not** that real people learn more.

## One answer, shared blame

Wrong about a tilted square: the topic, the tilt, or too deep a question? In log-odds:

```
P(right) = g + (1−g)·σ(ability − difficulty − look − depth − turning)
```

Each belief moves by how unsure the app is of it. In simulation, someone fooled by tilt is misjudged by 0.41 logits, not 1.39.

An answer explained by a wrong rule teaches the other beliefs nothing. People also learn faster than the app dares believe, and that good news leaked into "looks cost nothing". So `Sight` and `Turning` learn only from how a figure *differs* from the usual one, `Depth` keeps a separate ability estimate for each stage, and the trainer fits a shared shift beside every new number.

## Sight: which looks fool this learner

`Look` measures a drawn figure, 0 to 1 each: tilt, thin, upside down, no level base, small, unmarked, crowded.

```
look = Σ w_i·x_i      w ~ Normal(start, 0.6)
```

**Decides:** the next pose: draw w at random, then scale the look until it should spoil about 3 to 25% of answers, by mood. Looks that don't fool come at full strength. When P(w > 0.5) > 0.95 and w > 1, the Director offers a repair for that look.

**Start:** tilt 0.8, thin 0.6, noBase, unmarked and crowded 0.5, upsideDown and small 0.4 (G). In [82 children aged 5 to 6](https://www.ejmste.com/download/young-childrens-conceptual-understanding-of-triangle-4480.pdf), 96% found the usual triangle, about 85% an upside-down one, 74% a small one, 57% one turned by 90° (last three worked out from their table): 1.5, 2.2 and 3 logits. We took about a quarter, for older learners.

**Simulation:** after 300 answers, weights match the truth at r = 0.76. The fooling look was named for 102 of 150 people, a wrong one for 1. Of 150 fooled by none, 5 were told something.

## Depth: how deep someone thinks

Chances over four stages after van Hiele: LOOKS, PROPERTIES, LINKS, PROOF. A question costs 1.5 logits (G) for each stage missing.

```
P(stage) ∝ P(stage)·P(answer | stage);   1% fades back to the start each answer
```

A topic with little evidence leans on its neighbours, and at 0.3 (G) on the rest.

**Decides:** `stage.depth` (the words used), which ways in are open (never two above), and whether Prove may be offered (at most one above).

**Start:** 45, 33, 16, 6% (G). Middle schoolers are mostly reported at [the first stage, or the second at most](https://files.eric.ed.gov/fulltext/EJ841566.pdf); we found no split. [Senk 1989](https://boch.sciencegate.app/works/W2047834104) (241 students; summaries only) tied stage to proof writing at about 0.6, and did *not* find that only the deepest can prove. Hence chances, not labels, and Prove one stage early.

**Simulation:** after 50 answers, exactly right for 70%, within one for 99%.

## Gauge: this eye's bias and spread

```
error = ln(said/truth)                              lengths, areas
error = (said − truth)/(10° + distance to nearest straight line)     angles
```

A normal model remembering about the last 20.

**Decides:** `slack = ½|bias| + 1.5·spread` (within limits), `gap = 2·slack` between choices, and what the learner hears about their eye, once bias passes 2.2 standard errors.

**Start:** bias 0; spread 0.08 angle, 0.15 length, 0.20 area (G). [Odic](https://odic.psych.ubc.ca/files/pdfs/Odic%20(2018)%20Number%20develops%20independently%20of%20area,%20length,%20density,%20time.pdf) found, for *comparing* two things, length 0.10 at age 9 and 0.05 in adults, area 0.10 and 0.08. *Naming* a size is harder, so we start higher. Acute angles tend to look bigger, obtuse ones smaller [than they are](https://pmc.ncbi.nlm.nih.gov/articles/PMC25873/) (abstract only, no size found); one bias number cannot hold that. Area seems to grow [more slowly than it does](https://en.wikipedia.org/wiki/Stevens%27s_power_law) (exponent 0.7); not modelled.

**Simulation:** after 40 guesses, bias off by 0.02, spread by 9%; 91% of honest guesses pass.

## Turning: what each degree costs

```
seconds = base + rate·degrees/100 (right answers only);   logits lost = slip·degrees/100
```

**Decides:** tracing paper, offered when 100° costs over 3.5 s or 120° over 0.8 logits (G).

**Start:** 2 s per 100°. A [review](https://hakuoh.repo.nii.ac.jp/record/933/files/KJ00002449315.pdf) gives 20 ms per degree for unfamiliar figures, about 2 after thousands of tries, and in one study 8 for high spatial ability, 55 for low. Base 5 s and slip 0.3 (G).

**Simulation:** after 80 turns, time per degree r = 0.89, slips r = 0.73. Paper went to 297 of 300 slow turners, 4 of 300 quick ones.

## Hand: what a drag is for

Five softmax scores from straightness, retracing, reach, pauses and slowing to land. WANDERING and TESTING follow [ways of dragging described by Arzarello and others](https://research-information.bris.ac.uk/en/publications/a-cognitive-analysis-of-dragging-practises-in-cabri-environments/) (summary only); AIMING, STUCK and STILL are ours. All weights (G), tuned on drags we made up, so 97% there proves little. **Decides:** nudge or stay quiet; never stored, never a mark.

## Does it help? (made-up learners)

Unaided exam two weeks after 45 days, any look, any depth. Same people each time:

| | Off | Looks | Depth | All |
|---|---|---|---|---|
| People as the app models them | 0.332 | 0.371 | 0.362 | **0.401** |
| People built on another model | 0.159 | 0.217 | 0.178 | **0.250** |

Every gain is above 4 standard errors. A fixed order scores 0.362 in the first world: *better* than the app with these beliefs off. Both worlds *assume* that teaching two stages too deep works a third as well, and that looks loosen their hold when met. If that is false for real people, so is the gain.

## How shared logs improve it

No line carries an id. New, all rounded: the look, its believed cost and doubt; stage needed and chances; degrees and seconds turned; error by eye.

| New numbers | Fitted from |
|---|---|
| `looks`, then extra by topic | answers by look, early ones counting most |
| `stage` a family really needs | families shallow thinkers miss and deep ones don't; if all miss it, it is just hard |
| `turning` | first turns of many people |
| `eye` | first guesses for bias, later ones for spread |

Each part must beat today's numbers on held-out lines by 2.5 standard errors (2 for difficulty) and leave answers overall no worse. Moves are capped (0.5 logits, one stage). What a look costs comes out of topic difficulty, or it counts twice.

**Simulation** (260 learners, 147,000 lines, all fooled more by tilt, leaning 0.12, turning slowly): every look moved towards the truth, tilt 0.80 → 1.14 (true 2.06, more rounds needed); lean found within 0.02; seconds per 100° 2.0 → 2.8 (true 3.6). Surprise at the same answers fell from 0.636 to 0.625, for 80 of 80 new learners. On pure noise, six of six tries changed nothing.

**Not shown:** `stage` is found when phones know people's depth well (marked 2, needs 3: found 3.0), but in simulated lives they don't, and it changed nothing. Nor did per-topic looks or turning slips.

**Weakest points:** every (G), the hand reader, and whether pose and depth change *real* later answers, which only shared logs can show.
