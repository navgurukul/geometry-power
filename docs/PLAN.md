# Geometry Power: the plan

A free, offline Android app that takes someone from zero to strong in geometry. 38 sub-topics (`docs/topics.json`), each with
its own interactions, ways in, repairs and game. The phone works out, for this learner, what comes next and how to teach it.
It never feels like a course portal: no chapters, no progress bars, no scores.

**Who for:** anyone starting or restarting geometry on a phone, mostly in India, English first. Many will be children.
**Platform:** Android on Play. Kotlin + Compose, one module per sub-topic.
**Why plain Android modules, not Kotlin Multiplatform:** the engine, kit and test bench come from Algebra Power, where they
are proven; 38 modules are built side by side by many builders; Android is the first focus. `core/` has no Android in it, so
desktop or iPhone can follow. **No server:** see "Shared logs".

## What geometry needs that algebra did not

1. **People judge figures by how they look.** A square on its corner "is a diamond"; an upside-down triangle "isn't one".
   So the app models *which looks fool this learner* and chooses the next figure's pose from that.
2. **People think at different depths** (van Hiele: looks → properties → links between properties → proof), and talk above
   someone's depth is wasted. So the app keeps a depth for each topic and speaks and asks at that depth, or one step above.
3. **The hand is evidence.** How someone drags a figure (wandering, testing, aiming, stuck) says what they are looking for.
4. **Eyes have their own bias.** Each person misjudges angles and lengths in their own way, so tolerance is personal too.
5. **A claim about a figure can be tested by the phone** on thousands of figures, and a proof can be checked step by step.

## Algorithms on the phone

From Algebra Power (`core/learn`, evidence in `docs/research/algorithms.md`): skill with uncertainty and forgetting (`Skill`), wrong-rule
finder (`Diagnose`), placement (`Placement`), which way of teaching works for this learner (`Taste`, Thompson sampling judged by
later unaided answers), flow (`Mood`), sureness, the learner's world (`World`), and the `Director` that values each next moment.

New here:

| Name | What it believes | What it changes |
|---|---|---|
| `Sight` | Which looks fool this learner: tilt, thinness, upside down, no level base, size, unmarked, crowded. Bayesian logistic regression on every answer about a figure | The pose of the next figure: mostly just past what is comfortable; repairs for "looks" errors |
| `Depth` | Van Hiele stage per topic, as chances over four stages, moved by tasks that demand a stage, leaning on neighbour topics | Words used, kind of task, which ways in are open |
| `Gauge` | Bias and spread of this eye for angle, length, area (normal model on log error) | How close is "right" for an estimate, how far apart choices must be, "you see angles smaller than they are" |
| `Turning` | How much each degree of turning costs this learner in time and errors | How far figures are turned, whether tracing paper is offered |
| `Hand` | Reads a drag as wandering, testing, aiming or stuck, from its path alone | When to nudge, when to stay quiet |
| `Reasoner` | Every fact that follows from what is given, and why (forward chaining over a figure) | Checks any true route in a proof, gives the next useful hint, makes problems of a chosen depth |
| `Figure.holds` | Whether a claim is always, sometimes or never true, by shaking the figure; finds the plainest counterexample | "Always, sometimes, never" tasks; makes sure no true answer is marked wrong |
| `Stroke` | What someone drew with a finger: line, circle, polygon, and its measures | Drawing is an answer, not only tapping |

## Shared logs

Every answer adds one line to a log on the phone: no name, no id, no clock time, nothing typed. Lines stand alone, so better starting
numbers can be worked out from a heap of them. `tools/train.sh` turns shared logs into `params.json`: topic and family difficulty,
forgetting, how common each wrong rule is, which way of teaching works where, prerequisite strength, and (new) which looks fool people in
which topic, the usual eye bias, the cost of turning, and the depth each problem family really needs. It publishes only if it predicts
unseen answers better than today's numbers. Each phone's own evidence sits on top.

**Version 1 sends nothing by itself.** No internet permission. "Share what the app learned" hands the log file to any app the learner
picks. Reason: most learners may be under 18, and Indian and Play rules on children's data need care. Automatic
sending is a later release of its own: off by default, adults only, counts not lines. The number to improve: unaided success on a task
unlike the practice, at least a day later (`worked` lines). First experiment, built in: one choice in ten between ways of teaching is even.

## The screens

Opening (five minutes, a puzzle, no tour) → a table with three doors, each a living picture and a question → an activity that fills the
screen → one line on what just happened, and a page for the Rule Book. Also: "What I noticed about you", find a topic in your own words,
save and restore a file.

## Done means

All topics built, played by a critic and passing the bench; the joined app tried on a small emulator; listing, privacy page, forms; live on Play.
