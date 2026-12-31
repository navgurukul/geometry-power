# Geometry Power

A free Android app by [NavGurukul](https://www.navgurukul.org), a non-profit, that takes someone from zero to strong in geometry. It works offline, asks for no permissions,
and has no ads, no sign-in and no tracking.

**No two topics work the same way.** There are 38 of them, and each is taught through interactions and a game made for that idea alone:
fold it, unroll it, slice it, pull it until it breaks. There is no shared lesson or quiz screen.

| World | Topics |
| --- | --- |
| Look | Points and straight lines · An angle is a turn · Read any angle · When lines cross · Lines that never meet |
| Shapes | What makes it a triangle · Fold it and see · Three corners of a triangle · Can three sticks close? · Two sides the same · The four-sided family · Push a rectangle over · Corners of any shape |
| Moves | Slide it, spin it · Flip it over · One move after another · How little do you need? · Bigger, same shape · Same shape, different size |
| Measure | Around and inside · Cut, slide, compare · The square on the long side · Shapes on a grid · Steepness has a name |
| Circles | The same distance all round · Unroll a circle · Mend the broken plate · The same view from everywhere · Just touching |
| Make | Only a compass and a straight edge · All the places that fit |
| Solids | Fold it up · Cut it open · How much fits inside · Twice as tall, how much heavier? |
| Reason | Always, sometimes, never · Make it certain · When the rules bend |

## How it fits each learner

All of this runs on the phone, in plain Kotlin (`core/.../learn`):

- **What they know:** a few minutes of play place them; every later answer updates each skill and each wrong idea they may hold.
- **What fools their eye:** tilted, stretched or tiny figures, and how far their guesses of angles, lengths and areas lean.
- **Which way of teaching stays with them:** judged only by answers given later without help, never by taps or time.
- **What comes next:** the `Director` weighs teaching, recall, mixing, repair, play and proof for each next moment, and never lets anyone wait long for a new idea.
- **What their day is like:** the worlds they care about, how long they are likely to stay this time, a shaking bus, large letters, less movement.

A learner can choose to share an anonymous log. `tools/train.sh` turns many logs into better starting numbers for the next release
(`app/src/main/assets/params.json`). Nothing leaves the phone by itself.

## Set it up on your computer

You need JDK 17 and the Android SDK, version 36 (`ANDROID_HOME`, or `sdk.dir` in `local.properties`).

```bash
bash tools/get_fonts.sh                       # the app's own font, once (see below)
./gradlew :app:assembleDebug                  # the app, in app/build/outputs/apk/debug/
tools/topic.sh g07                            # one topic's tests, with pictures of every screen in topics/g07/build/shots
./gradlew :core:test testDebugUnitTest        # every test (slow: 38 topics)
```

On Windows, run the first line in Git Bash, and `gradlew :topics:g07:testDebugUnitTest` in place of `tools/topic.sh g07`.

### The font

The app's text is set in **Synonym**, by the Indian Type Foundry. It is free to use, but its licence doesn't let us
pass the files on, so they aren't here. `tools/get_fonts.sh` downloads your own copy
[from Fontshare](https://www.fontshare.com/fonts/synonym) into `fonts/brand/`, under the
[ITF Free Font License](https://www.fontshare.com/licenses/itf-ffl), and the next build uses it. If the script can't
download it, get Synonym from that page and save the three OTF files as `fonts/brand/synonym_medium.otf`,
`synonym_semibold.otf` and `synonym_bold.otf`.

Git ignores these files: please never commit them. Without them the app still builds, with
[Fira Sans](https://github.com/google/fonts/tree/main/ofl/firasans), an open font, and looks a little different.
Release builds pass `-PrequireBrandFonts=true`, which stops the build if Synonym is missing.

## What is where

- `core/`: the geometry engine, what the phone believes about a learner, and the trainer. Plain Kotlin.
- `kit/`: the look, drawn figures and maths, and the contract every topic follows. `bench/`: the tests every topic must pass.
- `topics/gNN/`: one module per topic. Its design, with the evidence: [docs/topics](docs/topics). `app/`: the screens around them.
- Rules, and how to build a topic: [AGENTS.md](AGENTS.md). The plan and the learning algorithms: [docs/PLAN.md](docs/PLAN.md).
  The research, with sources: [docs/research](docs/research).

## Licence

Copyright © 2026 NavGurukul Foundation for Social Welfare.

Geometry Power is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License,
version 3, as published by the Free Software Foundation. It comes with no warranty. See [LICENSE](LICENSE).

These parts have their own licences:

| Part | Licence |
|---|---|
| Synonym (not in this repository) | ITF Free Font License. The GPL does not cover it |
| Baloo 2, Fira Sans | SIL Open Font License 1.1 |

The names "Geometry Power", "Ella" and "NavGurukul" and their logos are not covered by the licence.
