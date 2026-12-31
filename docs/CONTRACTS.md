# Shared parts: what each one offers

38 topic builders lean on these, so names here are fixed. Add helpers freely; do not rename. Plain Kotlin unless it says kit.
Style: as in `Plane.kt` (short names, a one-line comment where meaning isn't obvious, no needless classes). Everything tested with
thousands of random cases, because "never mark a true thing wrong" rests on it. No Compose or Android in `core`.

## core/geo (package org.navgurukul.geometry.core.geo)

- `Plane.kt` (done): `P`, `Circle`, angles, crossings, area, corners, cutting.
- `Exact.kt`: `Exact` = sum of terms rational·√n·πᵏ. `+ − × ÷` (÷ by one term), `toDouble()`, `same(other)`, `show()` → "5√2", "9π", "3√3/2",
  `Exact.parse(String): Exact?` reading what learners type ("5√2", "√50", "25/2", "4.5", "9pi", "3 + 2√5"). `Exact.sin/cos/tan(deg)` for multiples of 15°
  that have simple forms (null else). `Exact.root(rat)`.
- `Shape.kt`: `enum Kind` (triangle kinds by side and by corner, kite, trapezium, parallelogram, rectangle, rhombus, square, regular, convex, concave).
  `kinds(ps, slack = 0.01): Set<Kind>`: every true name, so a square is also a rectangle. Trapezium means at least one parallel pair.
  `traits(ps)`: equal sides, parallel pairs, square corners, fold lines (as pairs of P), turn order, equal diagonals, diagonals square-on, diagonals halved.
  `make(kind, rng, plain = true): List<P>`: a random clean example, never accidentally a more special kind when `plain`; `nearly(kind, rng)`: one property short, off by enough to see.
- `Move.kt`: `Move` = slide, spin, flip, glide or grow. `apply(p)`, `then(m)`, `undo()`, `same(m)`, `Move.slide/spin/flip/grow(…)`, `name()` in plain words, `centre`, `mirror`, `by`.
  `carry(from, to, mayFlip, mayGrow): Move?`: the one move (corners matched in order, or any order with `anyOrder`) taking one figure onto another; null if none.
  `lineUp(a, b)`: matching corners of two congruent or similar polygons.
- `Figure.kt`: live figures. Built by steps: `free(name, p)`, `on(line or circle, t)`, `mid`, `meet(…, which)`, `foot`, `parallel(through, line)`, `square(through, line)`, `circle(centre, through)`, `spin`, `flip`, `grow`, `at(distance/angle)`.
  `fig["A"]`, `fig.drag("A", to): Figure` re-solves everything that rests on it (and slides points that live on a line), `fig.shake(rng): Figure` a different clean example of the same recipe,
  `fig.verdict(claim: Fact, rng): Verdict` → `Always | Sometimes(yes, no) | Never`, with `no` the plainest counterexample found (round numbers, not nearly true, easy to see).
- `Fact.kt`: `Fact` = SameLength, SameAngle, AngleIs, LengthIs, Parallel, SquareOn, InRow (with order), Midpoint, OnCircle, Congruent, Similar, SumIs, Ratio. Points by name. Two ways of writing the same fact are equal (∠ABC = ∠CBA).
  `holds(fig, slack)`, `say()` in plain words with ∠, △, ∥, ⟂, and `parts()` so a figure can glow the pieces it talks about.
- `Reasoner.kt`: `Reasoner(given: List<Fact>, figure: Figure)`. Forward chaining, each new fact with its `Reason` (id, plain name such as "corners across a crossing are equal") and the facts it used.
  Rules: straight angle, across a crossing, round a point, corresponding / alternate / co-interior and each one backwards, triangle sum, outside corner, equal sides ↔ equal corners, shared side, midpoint, SSS, SAS, ASA/AAS, RHS, matching parts, AA/SAS/SSS similar, side ratios, parallelogram facts and tests, mid-line, radii equal, angle at centre, same arc, half circle, cyclic four, tangent square to radius, equal tangents, Pythagoras, adding and taking equals.
  `follows(fact)`, `check(fact, because: Reason?, from: List<Fact>): Judged` = `Right | TrueNotYet(missing) | WrongReason(right ones) | False(counterexample) | Unknown`; `routes(goal, most = 5)`; `next(goal, known): Step` for hints; `depth(goal)`; `missing(goal)`: one extra given that would finish it.
  `Riddles.make(rng, steps, rules): Riddle?`: a figure, givens and a goal whose shortest proof has that many steps, no given wasted. Under 50 ms on a laptop for a schoolbook figure.
- `Stroke.kt`: `read(strokes: List<List<P>>): Drawn` → line, arc, circle, polygon (corners found), or scribble, each with how sure; closed or not; `tidy()`.
- `Solid.kt`: `V3`, `Solid` (corners, faces) for prism, pyramid, box, cylinder, cone, sphere (as fine meshes that know their true formula), `volume/surface: Exact`, `nets()` for polyhedra and
  `fold(net, t)` with t from 0 flat to 1 closed, `opened(folds)` along chosen edges, `stretched(x, y, z)`, `isNet(cells)` for cubes and boxes, `slice(plane): List<P>` in the cut plane, plus its name, `view(from)`, `spun(profile)`, `shortestWalk(a, b)` over a box.

## core/learn additions

- `Look(tilt, thin, upsideDown, noBase, small, unmarked, crowded)`, each 0..1. `Look.of(ps, …)` measures a drawn figure. `Look.pose(ps, rng)`: turns, squashes (only when allowed) and scales a figure into this look.
- `Sight`: `fooled(look): Double`, `after(evidence)`, `next(rng, stretch): Look`: a pose just past comfortable, `worst(): String?` the look that fools them most.
- `Depth`: four stages `LOOKS, PROPERTIES, LINKS, PROOF` with chances; `at`, `sureAtLeast(stage)`, `after(evidence)`; a topic with little evidence leans on its neighbours.
- `Gauge` per `Sense` (ANGLE, LENGTH, AREA, VOLUME): `bias`, for angles also `bend` (towards 90°), `lean(truth)`: both together at one size, `spread`, `after(said, truth)`, `slack(truth)`: how far an honest estimate may be, `gap(truth)`: how far apart choices must be, `note(): String?`.
- `Turning`: `cost(deg)`, `after(deg, ms, correct)`, `helps`: whether tracing paper should be offered.
- `Hand.read(trail: List<Triple of t, x, y>): Hand` with chances for `WANDERING, TESTING, AIMING, STUCK, STILL`.
- `Evidence` gains `look: Look?`, `stage: Int?` (the depth the question needs, 1..4), `turned: Double?`. `Learner` holds and saves the new beliefs; old saves still open. `Event` and `Trainer` carry them (new `Params` maps `looks`, `eye`, `turning`, `stage`).
- `Approach` gains `depth: IntRange = 1..4`; `Taste.choose` leaves out ways in that need a depth two above the learner's, and prefers the learner's depth or one above.

## kit

- `Stage` gains `depth` (1..4, talk at this depth), `pose(): Look`, `slack(sense, truth)`, `gap(sense, truth)`, `estimated(sense, said, truth)`, `offersTracing`, `knows(topicId)`, `hand(trail)`, and `answered(…, look, stage, turned)`.
- `kit/geo/Draw.kt`: `Plot(rect, bounds)`: `Offset ↔ P`, `Plot.fit(points, size, pad)`. DrawScope helpers taking a Plot: `side`, `line` (runs off the edges, with arrowheads when asked), `ray`, `dot`, `corner` (angle arc, square mark at 90°, 1 to 3 arcs), `ticks`, `arrows` (parallel marks), `area`, `ring`, `arc`, `measure`, `hatch`, `grid`. Crisp at 360dp. One look for all: ink lines 3dp, points 7dp.
  `names(...)`: places letters and measures where they touch no line, point or each other.
- `kit/geo/Board.kt`: `Board(figure, onDrag, free = setOf("A"), snap, …) { plot -> extra drawing }`: a live figure you can pull. Points have 48dp grips, a magnet to round places when wanted, a spoken name, arrow nudges for people who cannot drag, and a trail for `stage.hand`.
- `kit/geo/Tilt.kt`: `rememberTilt(): State<Tilt?>` from the gravity sensor (no permission): roll and pitch in degrees, smoothed; null when there is no sensor, so every use has a finger way too. `LocalTilt` lets tests set it.
- `kit/geo/Sketch.kt`: `SketchPad(onDrawn: (Drawn) -> Unit)`: draw with a finger, ink follows from the first pixel; undo.
- `kit/geo/Solid3.kt`: draws a `Solid` with shaded faces, orbit by finger, hidden edges dashed, picking a face, edge or corner.
- `kit/geo/Words.kt`: `Geo("∠ABC = 40°")` and `geo(...)` draw ∠ △ ∥ ⟂ ≅ ~ ° √ π and a bar over AB properly even where a font lacks them. `GEO_KEYS` for ° √ π.
