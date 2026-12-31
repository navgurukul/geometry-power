# Learning algorithms on the phone, and how shared logs improve them

Links go to pages opened or seen in search results, some only as abstracts. **(A)** = our assumption; tune it in simulation. "Our simulation" is a throwaway run on 24 Dec 2026, not learner data. Costs are estimates, not measured on a 2 GB phone.

## The short version

1. **One learner model feeds everything**: a small logistic model with Elo-style updates.
2. **Placement can be exact.** The topic graph allows only 12,072 "what I know" sets.
3. **Judge teaching by later success on fresh problems**, never by taps, time or stars.
4. **One learner gives too little data to show which approach works.** Good shared starting values matter more than a clever bandit.
5. **Phones send small summaries, not histories.**

## A. On the phone

### 1. Learner model

**Decides:** next problem, support, when to move on. **Inputs:** right/wrong, skill, problem, choices, hints, speed.

```
p = g + (1−g)·R·σ(θ + s_k − d_i)     θ overall, s_k skill, d_i difficulty, R recall (section 3)
U(n) = 1/(1+0.05n)                   n = answers so far
s_k += U(n_k)·(r−p) + δ_k            δ_k = learning per try
θ   += 0.2·U(n)·(r−p)                (A)
```

Hinted success counts r = 0.5 (A). Rapid guesses update nothing.

**Start:** θ, s from placement; δ = 0.09; d from the author, −2 to 2; g = 1/choices, or 0.02 typed (A). **Cost:** a few operations. **Test:** recover known skills (correlation above 0.8); "70%" should mean 70%.

**Why.** On nine datasets logistic models did best at moderate size and [BKT-type models trailed](https://jedm.educationaldatamining.org/index.php/JEDM/article/view/451) (strong for prediction, not learning). Pelánek recommends [this U(n), the guessing correction, and separate right/wrong steps](https://www.fi.muni.cz/~xpelanek/publications/CAE-elo.pdf) as in PFA (`logit = β + γ·successes + ρ·failures`). U(n) stands in for Glicko's uncertainty; full IRT stays on the server. Students across 27 datasets gained a median [0.09 log-odds per try, at similar rates but from different starting points](https://www.ebi.ac.uk/europepmc/webservices/rest/PMC10068755/fullTextXML); a [2026 preprint disputes the similarity](https://arxiv.org/abs/2605.01690).

**BKT, for simulated learners only:**
```
P(L|right) = L(1−S)/[L(1−S)+(1−L)G]    P(L|wrong) = LS/[LS+(1−L)(1−G)]
L' = P(L|·) + (1−P(L|·))·T             L0 .3, T .12, G .2, S .1 (A)
```
Keep [G < 0.3 and S < 0.1](https://learninganalytics.upenn.edu/MOOT/slides/W004V002.pdf).

**Moving on:** p ≥ 0.85 on unaided problems of two types, then a delayed check. "Three right in a row" is weak: someone right half the time manages it within ten tries 51% of the time.

### 2. Placement

**Decides:** where to start. **Inputs:** 8–12 short problems and the prerequisites in `docs/topics.json`.

A *state* is a set of known topics including all their prerequisites.

```
right: P(state) ×= 0.9 if topic in state, else 0.1;   wrong: the reverse;   then normalise
ask the topic with P(known) nearest 0.5, at most twice each
```

**Start:** a spread of ability levels; deeper topics less likely. Then offer unknown topics whose prerequisites are known. **Cost:** 100 KB; 0.2 ms a question on a Mac. **Test:** our simulation, 3,000 learners, 15% guess and slip, 5% odd gaps:

| Questions | Topics labelled correctly | Known, not credited | Unknown, skipped |
|---|---|---|---|
| 0 | 70% | 13.5 | 0 |
| 8 | 88% | 3.9 | 1.0 |
| 12 | 91% | 2.7 | 0.9 |
| 20 | 93% | 2.0 | 0.6 |
| 12, random topics | 87% | 4.6 | 0.8 |

Stop at 8–12, make it play, and quick-check each skipped topic when first needed. Recount states when prerequisites change. This is [knowledge space theory](https://arxiv.org/pdf/1511.06757); one commercial test uses [at most 16 questions](https://educationaldatamining.org/edm2024/proceedings/2024.EDM-industry.61/index.html).

### 3. Memory

**Decides:** review day and mix. **Inputs:** days since success, result, hints.

[FSRS-6 defaults](https://github.com/open-spaced-repetition/awesome-fsrs/wiki/The-Algorithm) ([code](https://raw.githubusercontent.com/open-spaced-repetition/py-fsrs/main/fsrs/scheduler.py)), one memory per skill, always a new problem:

```
R(t) = (1 + F·t/(c_k·S))^(−0.1542)       F ≈ 0.98
success: S ×= 1 + e^w8·(11−D)·S^(−w9)·(e^(w10(1−R))−1)·(w15 if hinted)
miss:    S = min(S, w11·D^(−w12)·((S+1)^w13−1)·e^(w14(1−R)))
next review = c_k·S/F·(target^(−1/0.1542)−1)
```

**Start:** S = 2.3 days if right, 1.3 hinted, 0.2 wrong; c_k = 1; target 0.85, so first review at about 4 days. **Cost:** two numbers per skill. **Test:** simulated forgetters with S half or double ours; misses settle near 15% once c_k is learned.

These weights come from flashcards; their fit to algebra is **unverified**, hence topic factor c_k. [Half-life regression](https://aclanthology.org/P16-1174/), `p = 2^(−Δ/h), h = 2^(Θ·x)`, is a simpler server baseline.

**Spacing and mixing.** Spacing helps maths modestly ([g = 0.28, 27 studies](https://eric.ed.gov/?id=EJ1478558)). Mixing helped a lot in one 54-class trial ([d = 0.83, delayed test](https://ies.ed.gov/use-work/awards/efficacy-study-interleaved-mathematics-practice?ID=1790)), less overall ([g = 0.34 for maths](https://pubmed.ncbi.nlm.nih.gov/31556629/)), and more for similar-looking types. So: 4–6 of one kind when new (A), then mix with *look-alikes* (expand/factorise, one-step/two-step).

### 4. Which mistake is this?

**Decides:** which repair scene; which problem separates two mistakes. **Inputs:** answer and steps.

Each topic has 4–12 *buggy rules* as code (`3x+2 → 5x`). Keep `u_b ~ Beta(α_b, β_b)`, how often this learner uses rule b.

```
weight_b    = E[u_b]·(0.9 if rule b gives this exact answer, else 0.02)
weight_slip = 0.1·(0.3 if one sign or number fact away, else 0.02)
share_b = weight_b / Σ weights;   α_b += share_b;   β_b += 1−share_b where b could have shown
each new day: move α, β 10% back to their starting values
```

**Act** when two answers with different numbers match and E[u_b] > 0.35 (A); otherwise ask a problem on which the top two rules disagree. **Start:** Beta(1, 6) (A). **Cost:** under 5 ms. **Test:** learners using a rule 30–70% of the time; true rule in the top two after three errors; false alarms on careless learners under 10%. Build check: reject problems where a buggy rule gives the right answer.

**Why.** [Repair Theory](https://aitopics.org/doc/classics:C7F530A5) sees errors as patches to a half-known procedure, so one gap can cause changing errors. In algebra, wrong rules were reportedly [used very irregularly and differed between schools](https://researchr.org/publication/PayneS90/bibtex) (seen in a search summary only). So store a *rate*, never a label.

### 5. Which teaching approach?

**Decides:** which of the topic's 3–5 approaches to use. **Inputs:** topic, readiness (low/middle/high), past rewards.

```
value(a) = M[topic, a, readiness] + L[a]      M from the fleet, L this learner's tilt
draw 200 samples; w_a = share won;  P(a) = (1−0.04K)·w_a + 0.04;  log P(a)
y = mean of (r − p̂) over 2 delayed + 2 transfer problems;  p̂ frozen BEFORE teaching
k = v_a/(v_a+σ²+v_M);  L[a] += k·(y−M−L[a]);  v_a *= 1−k
```

Delayed: two or more days later, unaided. Transfer: a new look or story.

**Start (A):** M = small research-based guesses, sd 0.07; L = 0, sd 0.03; σ² = 0.055. **Cost:** 1,000 random draws. **Test:** our simulation (5 approaches, 36 topics, 3 choices each, tilt sd 0.05); gain in success rate, perfect choice being 0.08–0.14:

| True learner difference (sd) | Learner data only | Shared start only | Both |
|---|---|---|---|
| 0 | 0.011 | **0.056** | 0.048 |
| 0.05 | 0.025 | **0.057** | 0.055 |
| 0.10 | 0.061 | 0.057 | **0.075** |

Personal tilt pays only if learners differ a lot, so start small.

**Warnings from studies:**
- With about a million learners, only [4 of 7,548 help actions improved significantly when personalised](https://arxiv.org/html/2508.00270v1). There, fixing the current question correlated just 0.04 with getting the next right: hence a delayed reward.
- Unneeded learner features [slow learning and can disadvantage less common learners](https://arxiv.org/abs/2309.02856v1). Use readiness only.
- Thompson sampling cut a test's power [from 80% to 56%](https://arxiv.org/abs/2103.12198v2); bandits need [at least twice the participants](https://jedm.educationaldatamining.org/index.php/JEDM/article/download/357/104).
- Automated sequencing works best [when learning theory limits it](https://dx.doi.org/10.1007/s40593-019-00187-x). Authors decide the allowed approaches.

If the top two are within 0.05, choose evenly (simplified from [TS-PostDiff](https://arxiv.org/html/2112.08507v4)). Declared learning style is never an input: [no adequate evidence](https://digitalcommons.usf.edu/psy_facpub/1765/). Learners may always switch; log that as *chosen* and exclude it from estimates.

### 6. Struggling, stuck, guessing or gaming?

**Decides:** wait, switch, step back. **Inputs:** time, steps, error types, hint reading time.

| State | Signal (A) | App does |
|---|---|---|
| Productive | errors change or steps get further | wait or nudge |
| Stuck | 6+ tries, s_k up under 0.3, same error | switch approach |
| Wheel-spinning | 10 tries, never three right in a row | weakest prerequisite; return tomorrow |
| Rapid guess | under 10% of usual time, or 1.5 s | ignore answer; slow the scene |
| Gaming | 3 rapid guesses, or all hints under 1 s each | activity where guessing can't win |

**Start:** author's time guess, then running median. **Cost:** counters. **Test:** five scripted learner types; slow, careful learners flagged under 2%.

**Why:** the ten-tries rule is [Beck and Gong's, but another good rule often disagrees](https://files.eric.ed.gov/fulltext/ED594575.pdf), so combine signals. Gaming goes with poor learning [more than other off-task behaviour](https://hci.rwth-aachen.de/materials/conferences/CHI2004/1p383.pdf) (correlation). The 10% threshold is **unverified**. Never accuse; second-language readers may be slow.

### 7. How hard next?

**Decides:** the next problem. **Inputs:** p for each candidate. Pick with chance ∝ `exp(−(p_i−p*)²/0.01)`. **Start (A):** p* = 0.85 when new or after two misses, 0.75 in practice, 0.60 for a chosen challenge. **Cost:** under 1 ms. **Test:** real success within 5 points of p*.

No best rate is proven. The ["85% rule"](https://pmc.ncbi.nlm.nih.gov/articles/PMC6831579/) covers simple two-choice tasks; its author [does not extend it to school](https://news.arizona.edu/news/learning-optimized-when-we-fail-15-time).

### 8. Fading support

**Decides:** level 0–4: worked example, last step missing, half the steps, first hint, none. **Input:** p, recent results.

```
start: 0 if p < .35; 1 if < .50; 2 if < .65; 3 if < .80; else 4   (A)
two unaided successes → up;  one error → stay;  two errors → down
```

**Cost:** none. **Test:** simulated beginners reach level 4 in 6–12 problems.

**Why (strong):** beginners learn more with high support ([d = 0.505](https://d-nb.info/1398457086/34)), advanced learners with low (d = 0.428). [Adaptive fading](https://link.springer.com/doi/10.1007/s11251-009-9107-8) beat fixed fading in small studies. Trying before teaching helps overall ([g = 0.36](https://ouci.dntb.gov.ua/works/4KnMgZq7)) but reversed for grades 2–5; use it only when prerequisites are at p ≥ 0.7 (A).

### 9. Confidence

**Decides:** slip or firm belief; early reviews. **Input:** "How sure?" (0.4, 0.65, 0.9) on one problem in four.

`bias ← 0.9·bias + 0.1·(confidence − r)`, start 0. Sure but wrong: double the rule weights in section 4, review in 2 and 7 days (A). Right but unsure: one more like it. **Cost:** none. **Test:** right sign of bias within 15 answers.

Confident errors are [easier to correct but likelier to return](https://pubmed.ncbi.nlm.nih.gov/21989771/). Calibration is [hard to improve](https://www.lboro.ac.uk/research/cmc/research/students'-confidence-in-mathematics): use it as a signal only.

### 10. The learner's world

**Decides:** story settings, session length, text length. **Inputs:** scenes picked from three, session times, reading speed.

`like_c ~ Beta(1+picked, 1+passed over)`, counts halved every 30 days; offer two Thompson picks and one random scene. Session plan = median of the last five. Slow reading compared with their own wordless problems → shorter text. **Start:** broad scenes, no country assumed. **Cost:** none. **Test:** two hidden interests appear in half the offers within 15 choices.

Interests choose the *setting*, never the approach. Personalised algebra helped interest and exams in [one study of 150](https://oasis.library.unlv.edu/edpsych_fac_articles/190), but may need [numbers used the way the learner really uses them](https://link.springer.com/10.1007/s40593-018-0168-1), so ask that too. Never read location, contacts or installed apps.

## B. The fleet loop

### What a phone shares

Each record carries the phone's own estimate, so the server needs **no learner id and no linked history**.

| Record | Fields |
|---|---|
| Problem | id, logit rounded to 0.5, r, hint level, time band, rapid flag |
| Episode | topic, approach, **P(a)**, approaches allowed, readiness, chosen/assigned, p̂, y, days waited, or **"check never happened"** |
| Memory | topic, days since, rounded S, r |
| Mistake | topic, rule id or "none matched", confidence |
| Edge | topic, first-try r, each prerequisite known or not, logit |
| Tilt | approach, rounded L and v |

All carry version numbers. Without "check never happened", an approach that drives learners away would look good.

### Server job, run per batch

```
difficulty    d ← d0 − Σ(r−p)/(Σp(1−p)+1/τ²), τ = 0.7, repeat 5 times
learning rate δ_k: slope of success by try, pulled towards the overall mean
forgetting    c_k: least log-loss, log c_k ~ N(0, 0.3²)
approach      M ← (n·ȳ/σ² + m0/τ²)/(n/σ² + 1/τ²), τ = 0.06, ȳ weighted by 1/P(a)
mistakes      π_b ← (count_b + 50·π0_b)/(N + 50); sets the Beta starts
prerequisite  logit(r) = logit + w_e·known, w_e ~ N(0.5, 0.5²)
```

(Prior widths are (A).) This is *hierarchical shrinkage*: problem → topic → everything. Small samples stay near the group. An approach's own data counts half after about 15 episodes; an error of 0.03 takes about 46. So 5 approaches × 36 topics needs **about 8,300 finished episodes**, three times that split by readiness. Elo difficulties need [about 100 learners](https://www.fi.muni.cz/~xpelanek/publications/CAE-elo.pdf). Never use raw percent correct: adaptive choice distorts it.

Prerequisite weights show association only; a person reviews them, and [randomised trials](https://digital.wpi.edu/downloads/bz60cw54g?locale=en) are the clean test. Many "none matched" records mean a missing buggy rule.

### Testing a policy on old logs

`V(π) = mean[ q̂(x,π) + min(π(a|x)/P(a), 10)·(y − q̂(x,a)) ]`

This [doubly robust estimate](https://www.arxiv.org/abs/1103.4601) works if either the reward model or the logged chances are right. If effective sample size `(Σw)²/Σw²` is under 200 (A), do not decide. Assign 10% of episodes evenly as clean evidence.

### Gates before new values reach phones (A)

1. **Limits:** d ±0.5, M ±0.05, c_k ×0.8–1.25; every approach keeps its 0.04 floor.
2. **Simulation:** pass all tests with learners built on a *different* model (BKT, other forgetting).
3. **Old logs:** log-loss no worse; lower 90% bound of V(π) above current −0.01, in every readiness band.
4. **Slow release:** 5%, 25%, 100%, watching delayed success and missing checks.
5. **Phone guard:** each phone scores old and new values on its next 50 answers and keeps the better predictor.
6. Packs are signed, versioned and optional.

### Privacy

- **Never log** names, any install or device id, location, IP address, clock times, typed text, raw answers, school, age, or interests linked to results.
- Nothing leaves by itself: `AGENTS.md` allows no permissions, so a person must export the file. Google says children's apps [must not send device identifiers and must disclose collection](https://support.google.com/googleplay/android-developer/answer/9893335?hl=en). Consent law: **unverified, needs legal review**.
- Shuffle records, cap at 200 per export, no common id.
- **k-anonymity:** use a cell only with 20+ uploads (A). Alone it is weak: it [fails when releases are combined](https://arxiv.org/abs/0803.0032v2).
- **Randomised response** for interests: truth with chance 0.75 gives [ε = ln 3](https://alphaxiv.org/abs/1407.6981). Estimate `(count − 0.25N)/0.5`; at N = 1,000 the error is about 2.7 points. Fix each noisy answer once, or repeats weaken it. Not for teaching results: effects of 0.05 would drown.

## Build order

Learner model, placement, fading, difficulty; then buggy rules, memory, struggle; then the bandit, logging P(a) from day one. Simulator tests come before any server job.

**Weakest points:** flashcard weights used for algebra, every (A) value, and whether learners truly differ in what suits them. That last one is the app's central bet; these logs can test it.
