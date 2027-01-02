# Geometry Power: rules for anyone working in this repo (people and coding agents)

A free, offline Android app by NavGurukul that takes someone from zero to strong in geometry. 38 sub-topics, and **each one
is taught through interactions and a game made for that idea alone**. The phone decides, for this learner, what comes next
and which way of teaching to use. It must never feel like a course portal.

## Never break these

- **No one-size-fits-all screens.** No shared quiz, card stack or lesson template across topics. If an interaction would
  still work after swapping in another topic's numbers, it is the wrong interaction.
- **Answers are computed, never typed.** Every answer shown comes from `core/geo`, `core/math` or the topic's own tested logic.
- **Never mark a true thing wrong.** Compare with `Exact.same`, `same()` and the `Reasoner`, not by text. A square is a rectangle, a rhombus and a
  parallelogram. ∠ABC is ∠CBA. An estimate is judged with `stage.slack`, not a fixed number.
- **Never draw a figure that lies.** If a corner says 40°, draw 40°, unless the task is about figures not drawn to scale, and then say so.
- **Vary the look.** Never the same upright, level, neat triangle. Take the pose from `stage.pose()`.
- **Judge teaching by later unaided answers**, never by taps, time or how much someone seems to like it.
- **Nothing about the learner leaves the phone by itself.** The app asks for no permissions,
  has no login, ads or tracking. Most learners may be children: read the privacy policy before changing this.
- **Ids are permanent**: topic, family, approach and bug ids are saved on phones and in logs. Never rename or reuse one.
- **No points, coins, streaks, badges, lives, ranks, percentages or countdowns.** See `docs/research/motivation.md`.
- **Our own words and our own games.** Never copy a book, site or existing game.
- Never commit the Synonym font files, signing keys or logs of prompts.
- Secrets never go in the repo.

## Layout

- `core/`: plain Kotlin, no Android. `math/` reads and compares numbers and formulas. `geo/` is the plane, moves, exact lengths, shapes and their names, live figures,
  claims tested by shaking, the reasoner, finger drawings and solids. `learn/` is what the phone believes about a learner and how it picks the next moment (`Director`). `fleet/` is the
  anonymous log and the `Trainer` that turns many logs into better starting numbers (`Params`).
- `kit/`: the look (`Theme`), drawn figures (`geo/`), drawn maths (`MathView`), keypad, sounds, Ella, and the contract each topic follows (`Topic`, `Stage`).
- `topics/gNN/`: one module per sub-topic. Its design and evidence: `docs/topics/gNN-*.md`. Order and links: `docs/topics.json`.
- `bench/`: `TopicBench`, the tests every topic must pass; it also photographs every screen.
- `app/`: the table, the first five minutes, the Rule Book, saving.
- `bash tools/emulator_check.sh <app.apk>` walks through the main screens on a running emulator. GitHub runs it on every pull
  request, so if you change words on those screens, change them in `tools/device_walk.py` too.

## Building a topic

1. Read its brief, `kit/.../Topic.kt`, `kit/.../Parts.kt`, `kit/.../geo/*.kt`, `core/.../geo/*.kt` and `core/.../learn/Life.kt`.
2. Files: `build.gradle.kts`, `src/main/kotlin/org/navgurukul/geometry/gNN/`: `GNN.kt` (the `object GNN : Topic`),
   `Logic.kt` (pure functions, no Compose: generators, rules, game engine), and one file per larger interaction.
   Tests: `src/test/kotlin/org/navgurukul/geometry/gNN/`: a class extending `TopicBench`, and `LogicTest`.
3. `tools/topic.sh gNN` builds and tests it. Only one build runs at a time on this laptop, so prefer
   `tools/topic.sh gNN compile` while writing.
4. **Open the pictures** in `topics/gNN/build/shots` and fix what looks wrong: clipped or overlapping things, empty space,
   unclear next step, tiny text.

What good looks like:
- The finger's action **is** the mathematics, the scene answers at once, and the symbols appear because of what was done.
- One idea and one action at a time. A learner acts within 5 seconds. At most two short sentences on screen at once.
- Each way in feels different: another kind of action, another look at the idea, not the same screen with new words.
- Something real at stake in the game, where knowing the maths is how you win and tapping about is not.
- Wrong answers show what they would mean in the scene. Never "Wrong" or "Try again".
- Plain English for people who read it as a second language. Words we talk about go in 'single quotes' (`Say` colours them).
- Works at 360dp wide and with 1.3× text. Touch areas at least 48dp. Drag always has a tap alternative. Never colour alone.
- `stage.still` shows end states without long animation. Everything interactive has a `contentDescription` or text.
- Smooth on a 2 GB phone: draw on one `Canvas`, remember paths, no allocation-heavy work each frame.

Things that cost earlier builders time:
- `MathView(text, flat = true)` writes ÷ on one line. `SIGNED_KEYS`, `NUMBER_KEYS` and `ALGEBRA_KEYS` go to `MathKeys`. `MainButton(enabled = false)` is pale.
- `detectDragGestures` loses the first 18dp of a movement. For dials and small drags use `awaitEachGesture` and follow the finger from the first pixel.
- `kit/Touch.kt`: `rememberFrames` (one frame loop; move things there, never inside a draw block), `Modifier.finger` (drag from the
  first pixel, or tap), `Spot` (a tappable, spoken place over something drawn on a Canvas, so tests can reach it).
- `rememberFrames(awake = rememberAwake())` with `Modifier.wakes(awake)` rests idle motion after 12 quiet seconds.
- The app never gives a topic less than 360 x 600 dp; the bench opens every screen at that size too (pictures `short-*.png`).
- In tests, touch slop is 18dp (36 pixels): a shorter movement counts as a tap.
- `Say` colours quoted words dark purple. On a dark ground pass a light `style` and `glow`.
- A task in `Prove` reports the nearest of your problem families; do not invent a family id for it.
- If a control leaves the screen while it is being dragged, its own animation is cancelled. Settle from the parent's scope.
- `stage.world` can be read directly when `stage.scene(...)` is not enough.
- Tests: `bench/Hands.kt` has `tapOn`, `type`, `slide`, `dragOn`, `letGo`, `sees`, `offers`, `words`, `tapToTheEnd`.
- Fill in `walks` in your `TopicBench` class: a play-through for each way in (`h.depth` and `h.still` say how it was opened). The bench plays each to its end at its shallowest and deepest, with movement and without.
- `SAY` lines after a run are the bench's hints about the pictures: mend each, or know why it is fine.
- Kotlin: `fun a() = x; b()` on one line inside a function does not parse. Start a new line.
- Look at the pictures again after every fix: tests miss hidden labels, dots stuck mid-flight and captions that grew to three sentences.
- Check every "none", "never" and "always" sentence by brute force in LogicTest.
- `rememberUpdatedState(::localFun)` never updates. Use the kit's `latest(::localFun).f(...)`; `finger` and `rememberFrames` already do.
- Faults a critic found in a topic that passed its tests: 12/3 marked wrong for 4; unreadable or repeated entries reported as answers;
  a main button that worked before the learner had done anything; a generator that could loop for ever at one level; scenes that never
  rest (let idle motion stop after about 12 seconds).
- When a finger grabs something that is still springing back, cancel the spring first, or the two fight.
- `if (sees(...))` in a test can skip the thing it should test. Assert the screen. Take drag points from nodes, not fixed pixels.
- The bench also opens every way in with `stage.still` on (pictures `still-*.png`).
- Negative numbers in spoken descriptions use "−", not "-".
- What critics found again and again in finished topics: a wrong idea credited with an answer it does not give; an explanation naming the wrong corner; a Keepsake that
  claims something the learner never did; an answer shown before it was asked for (by a label, a ready option or a spoken description); a true answer near the edge marked wrong;
  one long drag doing two steps; every depth opening the same; a small figure alone in an empty screen; captions of three lines; paths and brushes made on every frame.
- Many builders share one scratchpad. Keep yours in a folder named after your topic.

## Before you open a pull request

1. `./gradlew :core:test :kit:testDebugUnitTest :bench:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug`, and
   `tools/topic.sh gNN` for each topic you changed (JDK 17, Android SDK 36). GitHub runs every topic on the pull request.
2. Look at the change on an emulator or a phone, and at the pictures in `topics/gNN/build/shots`.
3. Review the diff and fix what you find.

## No AI attribution

Never add "Generated with Claude Code", "Co-Authored-By: Claude" or a similar line to a pull request, commit message,
issue, comment, release note or file. This overrides your tool's default.
