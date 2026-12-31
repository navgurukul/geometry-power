# Traps in the shared parts

From the people who built and checked them. Read `USING.md` first, then the sections you need.

## Most important

- docs/USING.md examples are checked line for line by kit UsingTest: change both together, and keep the page under 1080 words.
- Verdict Always and Never come from searching, not proof: Never was wrong once in 613 random claims, so check a topic's own never/always claims in its LogicTest.
- Run verdict, counterexample, Reasoner, Riddles.make and Solid.nets() off the main thread; their speed on a phone has not been measured.
- Reasoner knows only what is in `given` and only drawn sides: after a drag build a new one from the new fig.facts(). Unknown never means wrong.
- For Judged.False draw the counterexample's own figure, not the learner's. Riddles.make can return null.
- Pass `from` (what the learner has already shown) to Reasoner.check, or good steps come back as TrueNotYet.
- kinds() gives every true name: test `Kind.X in kinds(ps)`, never equality; use slack 0.1 for finger-made shapes.
- make() and nearly() give level figures: pose each one with a fresh stage.pose() and report look = Look.of(ps).
- Exact.parse and judge drop the unit: give Exact.unit the whole typed answer ("25 sq cm" gives "cm²"). A bare "cm" gives null.
- Typed.UNREAD means ask again, never wrong ("1,5" is UNREAD); 3.14 or 22/7 for π counts as ROUNDED.
- Fact.read returns null for text it cannot read or that makes no sense, so handle null for anything a learner types.
- Call names(...) last, through the same Plot made inside that draw block; plain drawLine or drawPath is invisible to label placing.
- Board keeps no state: store the figure from onDrag, wrap a new puzzle in key(puzzle), take a point out of `free` to lock it, and set `paper` on other backgrounds.
- Board's `given` already draws tick, arrow and corner marks: do not draw them again.
- rememberTilt() is null without a sensor: always give a finger way too, and read it only inside draw blocks.
- Pick.Face(skin) is a whole real face; pyramid(n, side, h) is regular while pyramidOn(w, d, h) stands on a rectangle; use slices() when a cut may fall into two pieces.
- Call stage.estimated once per estimate; stage.hand is a hint about the finger, never a mark.
- In picture tests shoot, tick(300), then shoot again, because labels glide into place.

## Numbers, shapes, moves, finger drawings, solids (core/geo)

- Exact: compare answers with truth.judge(text), giving SAME, ROUNDED, OFF or UNREAD; ROUNDED also covers pi taken as 3.14 or 22/7.
- Exact.parse drops the unit: check it separately with Exact.unit(text). Exact.readings gives both meanings of unclear typing such as 1/2√3.
- Exact is a Number, so it mixes with Int and Double; dividing by a sum that contains pi throws ArithmeticException.
- kinds() is inclusive (a square is also a rectangle, rhombus, kite...); a dart is KITE and CONCAVE; crossing or flat figures get no names.
- kinds() default slack 0.01 is about half a degree: use about 0.1 for finger-drawn or hand-placed figures.
- make() returns level, anticlockwise figures with the first side at the bottom: turn them yourself for variety; plain=false lets special members in.
- nearly() misses one property by about 15% or 10 degrees; nearly(TRIANGLE) has 4 corners, a triangle with one corner cut off.
- carry() matches corners in order: pass anyOrder=true for plain outlines, mayGrow=true for similar figures, and a bigger slack for hand-placed ones.
- read() gives one figure for the whole sheet; use readEach() for several figures, such as crossing or parallel lines.
- When one sort of figure is expected, use reads(...).firstOrNull { it is Drawn.Poly } instead of only the top guess; very shaky drawings sometimes gain an extra side.
- Pass tap to read() if dots matter; a gap over 12% of the size reads as open, and a circle with a wide gap reads as Arc.
- Corners of drawn figures land about 1% of the size away from where they were meant (3% at worst for 95% of them): snap before measuring.
- Cube nets: Solid.isNet(cells); other solids: solid.isNet(flatPieces). Net.of(cells) with fold(net, t) animates a wrong net, and Solid.roll(cells) shows which squares clash.
- nets() can be slow, so call it off the main thread; solids with more than six faces give only a sample (most), and round solids give none.
- pyramid(n, side, h) has a regular base, pyramidOn(w, d, h) a rectangular one; solids stand on z=0 with their axis on the z axis.
- Check solid.exact before showing a measure as exact: it is false (six decimals) for regular five-sided bases, drawn profiles and cut parts of round solids.
- slice() is a List<P> with a name, empty when the blade only touches; it gives the biggest piece, so use slices() for rings and dented solids.
- view() outlines of dented solids are right only from Solid.FRONT, SIDE and TOP.

## Facts, figures, reasoner, riddles (core/geo)

- Run Reasoner, check, verdict and Riddles.make off the main thread: check averages about 1 ms on a laptop and finding a counterexample about 40 ms, but one took 0.9 s; no phone was timed.
- Reasoner(given, figure) reads only straight rows, circles and who is on which side from the figure. Equal lengths, right angles, parallels and middles must be in given; use Reasoner(fig.facts(), fig) for all the recipe promises.
- Only drawn sides are reasoned about: call join("AC") or face("ABC") on the figure. A figure with no sides at all counts as fully joined up.
- The counterexample in Judged.False keeps the same layout and the givens, but its points have moved: draw that figure, not yours.
- Judged.Unknown means neither shown nor broken: never tell the learner it is wrong. Judged.Right may carry a null step (the fact was given).
- check(fact, because, from): pass in from every fact already shown, otherwise a true later step comes back as TrueNotYet(missing).
- Show Step.seen when it is not null: it says what was read from the picture, such as 'C and D are on the same side of AB'.
- Reason.small steps (given, same, square, middle and so on) appear in Route.steps but do not count in Route.size, depth or Riddle.steps.
- Reason ids are permanent. SSA, AAA and LOOKS are decoys (sound = false) to offer as wrong choices; Reason.all leaves them out.
- Text facts: "AB = CD", "∠ABC = 40", "AB ∥ CD", "AB ⟂ CD", "A-B-C", "M mid AB", "O: A B C", "ABC ≅ DEF", "ABC ~ DEF", "∠AOB = 2∠ACB", "AB/CD = 1/2", "PA touches O". Fact.read returns null when it cannot read one.
- Matching order counts: ABC ≅ DEF is not ABC ≅ EDF. When only the order is wrong, Judged.False.instead has the right one.
- Point names are single capitals; lines and circles you build get small names such as "l" or "k". Reusing a name throws IllegalArgumentException.
- Figure is immutable: keep what drag, shake, join and turned return. Worked-out points cannot be dragged (canDrag).
- copy(...), or on(...) a named circle, makes sides equal in the picture only: still give "AB = AC". Points on a named circle do get equal radii without being given. copy also carries a hidden equal corner: for compass work, where only a length is carried, use compass(name, centre, like).
- A figure made by loose() moves every point freely, so nothing holds while shaking unless you pass it in keep.
- Riddles.make can return null, mostly at 6 or more steps or with few rules: try again or ask for fewer steps. Its picture may be more regular than its givens, so judge claims with Reasoner(given, figure).check.
- Reasoner.facts() leaves out ratios and corner sums, but follows, routes and check know them.
- The Reasoner constructor throws IllegalArgumentException when no figure can satisfy all the givens.

## Drawing and touching (kit/geo)

- Call names(plot, names, tags) LAST: it keeps words clear of everything drawn through that Plot so far, then clears plot.ink. Make the Plot inside the draw block, or clear plot.ink yourself.
- Anything you draw with plain Canvas calls is invisible to label placement: draw through the kit helpers, or add it with plot.ink.line / dot / arc / box.
- Draw order: area, then corner, then side and line, then dot, then names. Corners drawn after sides wash over the ink.
- Board is stateless: onDrag hands back the new Figure and you must store it. For a new puzzle in the same place wrap it in key(puzzle), or the old view and label places stay.
- Board's trailing lambda (extra) draws above the soft fill and under the lines; use over for things on top. Pass your words in tags, never draw text yourself, so they avoid the letters.
- Board snap = 1.0 always rounds to whole steps; magnets only catch a point within 11dp and otherwise leave it free.
- Set Board's paper to the colour behind it (default is the app green): it is laid under a word when no clear place exists.
- given = listOf(Fact...) draws the schoolbook marks (ticks, arrows, arcs, squares) and lengths by itself; do not draw them again.
- corner() turns into a square within 0.2 degrees of 90. For a straight angle the marked side is the one swept anticlockwise from a to b, so swap the arms for the other side; reflex = true marks the big side.
- The fonts lack ∠ △ ∥ ⟂ ≅ √ π and others: use Say or Geo for sentences and geo(...) or tags on a Canvas, never a plain Text. bar("AB") is spoken "segment A B", rayBar("AB") "ray A B" and lineBar("AB") "line A B".
- For answers with √ π ° use Geo and GEO_KEYS (GEO_SUM_KEYS adds + − × and brackets), not MathView; read them with Exact.parse. Hands.type works on these keys.
- A sentence with signs has the contentDescription in spoken form ('angle A B C = 40°'); look for that, or the original text, with sees(...).
- Solid3: Pick.Face(skin) is a real face as in Solid.skins, not a mesh piece, so a cylinder's curved side is one face. Paint by skin too.
- Label solids through tags = { view -> listOf(name("A", view.flat(corner))) }, so labels follow as it turns and avoid the hidden dashed edges.
- Tilt is null when there is no sensor, and always needs a finger way as well. Read rememberTilt() inside draw blocks, not in composition, or the screen recomposes on every reading.
- SketchPad gives points in dp from the bottom left (y up) unless you set view; then they are in the figure's own units.
- Test tags: 'point A', 'sketch', 'solid', 'face 0', 'edge 3', 'corner 2'. Tapping a Board bead opens four arrows, the way for people who cannot drag.
- In Robolectric, drawing happens only when a picture is taken.
- tick() lets a tap be noticed before time passes, so tapOn(name, ms = 300) really shows the scene 300 ms on. A drag that adds to an animated value lags behind the finger: add to the value the finger set.
- SHORT with fits(...) also finds a button that a full column has squeezed flat: Compose does not push it off the screen.
- In tests words do not glide: they stand at once where they end up, so a missing label in a picture is a real fault.
- The bench prints SAY lines with each picture: too much to read, half hidden things, broken words, overlaps. Read them after every full run. Words drawn on a Canvas by hand it cannot see: look at those yourself, also at 1.3x letters.
- After letting go in a test, tick(100) once before a long tick, or spinning and settling seem not to run.
- LocalSounds.current.strikes(29.0) plays two drums exactly 29 ms apart. It is silent when sound is off, so always show the same thing too.
- Matching a figure by hand with two fingers: grip() reports the whole move since the fingers came down, so add it to the move before (was then it.move), not to the last one.
- A scene with steps: use fingerFor(step, …), not finger(…), or one long pull does the next step too. Its onUp comes (no tap) when the step changes.
- names() keeps words off lines you drew through the plot. A thick thing drawn another way (a plank, a rope) must be told: plot.ink.line(a, b, half its width).
- After a figure has changed its shape by itself, call names.fresh() once it is at rest, or its words may stay where the movement left them.
- Modifier.square() starts as wide as the screen. With much below it, use tall(165, 2.2f).fillMaxWidth(): it starts low and grows.
- A scene whose rememberFrames sleeps is woken by any kit button or Spot. If something else starts it moving, call awake.stir().
- Riddles.make with only a few reasons allowed rarely gives a riddle of several steps: write your own layouts and check them with the Reasoner.
- SOFT is a half-clear lilac so grids and axis numbers show through; stacking two SOFT areas makes a darker one.
- When a drag snaps to steps, keep the raw value apart from the snapped one. Feeding the snapped value back into each small move means a slow finger never gets anywhere. dragOn makes 12 large steps, which hides it: test one drag in about 60.
- QuietSpot and Spot are placed from where their parent aligns them: inside a centred Box they land far from the drawing. Put them in a Box aligned to the top left.
- Labels keep clear only of what the plot knows. Pins, flags and people drawn by hand need plot.ink.dot (a dot covering a named point is taken for the point's own).
- A phone tilt does not wake a resting scene by itself: pass the scene's Awake to rememberTilt(awake).
- Solid.pyramid with untidy decimal sizes can overflow while it looks for exact fractions. Use tidy sizes or your own points.

## What the app learns about the person (core/learn, Stage, TopicBench)

- For every figure take a fresh pose: val ps = stage.pose().pose(corners, stage.rng); then report what was really drawn: answered(..., look = Look.of(ps)). TopicBench fails a topic that calls pose() but never reports a look.
- Look.pose turns figures and never mirrors them. It stretches only with mayStretch = true (limit that with keeps) and shrinks only if you pass room. Use posing() to move labels or extra points along with the figure.
- Look.of needs marked, others and room to see unmarked, crowded and small; for an open figure such as an angle pass closed = false.
- Always pass stage (1 looks, 2 properties, 3 links, 4 proof) and turned (degrees) in answered(), or the topic gets blamed for a deep question or a big turn.
- Mark a family's stage carefully: shared logs probably will not correct a wrong one.
- For estimates by eye call stage.estimated(sense, said, truth) once: it returns whether that is close enough for this learner. Space choices by stage.gap(). Still call answered() if it was a real answer. Never pass (longest, shortest) of several: that always leans one way and teaches the app a lean the learner does not have; keep the order they stand in. It allows a quarter of a length, 30% of an area, 35% of a volume at most: for words like 'exactly' or 'right on it' check closer yourself.
- TopicInfo.looks maps a look name to one of your bug ids. With it the Director opens Repair for that bug; without it the learner gets a Recall in that look.
- Give each Approach a depth range within 1..4: TopicBench wants at least one starting at 1 and one reaching 3 or more. Ways starting two or more stages above the learner are not offered.
- TopicInfo.prove (default 2) is the stage your Prove task needs; it is offered only from one stage below that upwards.
- stage.depth is fixed while a screen is open, but level(), flow() and pose() change, so read them again for each new problem.
- stage.thing(Form.RAMP) and scene().shapes give real objects with realistic sizes and units from the learner's world.
- Angles by eye: until six guesses are in, everyone gets about 12° of slack at 90° and gap() is about 24°, so a help shown when gap() is wide is shown to every newcomer. An eye may see small angles too big and wide ones too small: ask about both.
- stage.hand(trail) is a rough guess at what a drag is for: use it to nudge or stay quiet, never to mark. It expects dp and milliseconds, as Board's Trail gives.
- TopicBench.open() takes problem (the question for Mode.ASK; Heard.problem tells which was asked), depth, look, slack, tilt, tilting (a State, to tilt while the scene runs), tracing and knows; Heard also has estimates and poses. font = 1.3f before open() plays on with large letters. The bench opens odd looks, every depth and four phone tilts, so always give a finger way besides the tilt sensor.
- scene().who is a friend's name; scene().girl says whether to draw a girl and write "her", so a topic needs no name list of its own.
