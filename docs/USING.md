# Using the shared parts

Names: `docs/CONTRACTS.md`. `kit/.../geo/UsingTest.kt` runs every code line here: change both together.

## A screen

`Room("Pull the corner.", pad = { MainButton("Next", next) }) { Board(…, Modifier.square()) }`: words on top, work in the middle, buttons in reach. Give scenes right inside it `Modifier.square()` or `Modifier.tall(300)`: they shrink on short phones and grow on tall ones, so no big empty band. `Buttons { … }`: side by side, or stacked when their words don't fit.

## Shapes and poses

```kotlin
val ps = stage.pose().pose(make(Kind.KITE, stage.rng), stage.rng)
val names = kinds(ps)
val short = nearly(Kind.SQUARE, stage.rng)
val why = lacks(Kind.SQUARE, short)
val move = carry(ps, ps.map { spin(it, P.O, 90.0) }, anyOrder = true)?.name()
```

- `make` and `nearly` give level figures. Take a fresh `stage.pose()` for each one.
- `kinds` gives every true name: a square is also a rhombus. Ask `Kind.RHOMBUS in names`, never `==`. For finger-made shapes use `slack = 0.1`.
- y goes up. Degrees go anticlockwise.

## Exact answers

```kotlin
val truth = Exact.root(50)
val typed = truth.judge("7.07")
val unit = Exact.unit("7.07 sq cm")
```

- SAME, ROUNDED (also 3.14 or 22/7 for π), OFF or UNREAD. UNREAD means "ask again", never wrong.
- `parse` and `judge` drop the unit. If it matters, check `Exact.unit`: give it the whole typed answer; "cm²", or null.

## Figures and facts

```kotlin
val tri = Figure().free("A", 0, 0).free("B", 8, 0).free("C", 3, 6).face("ABC").mid("M", "AB").mid("N", "AC").join("MN")
val fact = Fact.read("MN ∥ BC")!!
val pulled = tri.drag("C", P(5, 7))
val fresh = tri.shake(stage.rng)
val verdict = tri.verdict(fact, stage.rng)
```

- More steps: `on`, `at`, `meet`, `foot`, `parallel`, `square`, `halve`, `circle`, `around`, `inside`, `touch`, `spin`, `flip`, `grow`, `copy`. `compass("k", "A", "BC")`: a circle as wide as BC, carrying only the length. `Figure.of("ABC", a, b, c)` when nothing depends on anything.
- `Fact.read` reads "AB = CD", "∠ABC = 40", "AB ⟂ CD", "M mid AB", "ABC ≅ DEF", "∠ABC + ∠CBD = 180", "AB = 2CD"; null when it can't. Compare facts with `==`.
- `fact.holds(fig)`, `fact.say()` for words, `fact.parts()` for `glow`.
- Verdicts are `Always`, `Sometimes(yes, no)`, `Never(no)`. They come from searching, not proof. Check yours in LogicTest.

## Reasoner

```kotlin
val r = Reasoner(tri.facts(), tri)
val hint = r.next(fact)
val said = when (val j = r.check(fact, Reason.MIDLINE, from = emptyList())) {
    is Judged.Right -> "yes"
    is Judged.TrueNotYet -> "first show ${j.missing.first().say()}"
    is Judged.WrongReason -> "true, because ${j.right.first().plain}"
    is Judged.False -> "look at this picture"
    is Judged.Unknown -> "not sure"
}
val riddle = Riddles.make(stage.rng, steps = 3)
```

- Run it, `verdict`, `counterexample` and `Riddles` off the main thread: `withContext(Dispatchers.Default)`.
- It knows only `given` and drawn sides. After a drag, make a new one.
- `Unknown` never means wrong.
- For `False`, draw the counterexample's own figure, not yours.
- Pass `from`: what the learner has already shown. `Riddles.make` can return null.

## Estimates and answers

```kotlin
val close = stage.estimated(Sense.ANGLE, said = 47.0, truth = 50.0)
stage.answered(problem, "50", correct = close, look = Look.of(ps), stage = 2, turned = 0.0)
```

- Call `estimated` once per estimate. Choices must differ by at least `stage.gap(sense, truth)`.
- `asked()` when the question appears. `look`, `stage` and `turned` keep the blame off the topic.
- `stage.hand(trail)` is a hint about the finger, never a mark.
- `stage.knows("g22")`: hold back what leans on another topic until this is true.
- `stage.thing(Form.TRIANGLE)` is truly a triangle; `rough = true` gives a samosa.

## Dragging and drawing

```kotlin
var fig by remember { mutableStateOf(tri) }
Board(fig, { fig = it }, free = setOf("C"), given = listOf(fact), tags = listOf(onSide("8 cm", fig["A"], fig["B"], away = fig["C"]))) { plot -> side(plot, fig["C"], fig["M"], dash = true) }
```

- Keep the new figure yourself. New puzzle: wrap in `key(puzzle)`. Take a point out of `free` to lock it.
- `given` draws marks: don't draw them again.

By hand, on one Canvas:

```kotlin
val names = rememberNames()
Canvas(Modifier.fillMaxSize()) {
    val plot = Plot.fit(ps, size, 40.dp.toPx())
    area(plot, ps)
    corner(plot, ps[1], ps[0], ps[3])
    shape(plot, ps, fill = null)
    names(plot, names, name("A", ps[0]), onSide("5√2", ps[0], ps[1], away = ps[2]))
}
```

- `names` goes last: it avoids what these helpers drew through the same `plot`. Make the `Plot` inside the draw block.
- Signs (∠ △ ∥ ⟂ ↔) need `Geo`, `geo` or `Say`, not `Text`. Segment `bar("AB")`, ray `rayBar("AB")`, endless line `lineBar("AB")`.
- `sharp = true` on `shape`, `path`, `figure` or `Board`: true corners, no dots.
- `Modifier.finger` follows one finger; `fingerFor(step, …)` ends the stroke when the step changes.
- `Spot` takes the touch. Over a dial use `QuietSpot`: fingers pass through it.

## Two fingers

```kotlin
Box(Modifier.fillMaxSize().grip({ plot }, onEnd = { was = film }) { film = was then it.move }) {
    GripHandle(plot, P.O, film.apply(P(3, 0)), "the sheet", onEnd = { was = film }) { film = was then it.move }
}
```

`film` and `was` start as `Move.STAY`. `it` also has `turn`, `grow`, `slide`, `about`. The handle or `GripKeys` is the one-finger way.

## Finger drawings

```kotlin
SketchPad({ d -> if (d is Drawn.Poly && d.closed) found = called(d.ps, slack = 0.1) })
```

`Drawn` is Dot, Line, Arc, Round, Poly or Scribble, with `sure`. For several figures on one sheet use `readEach(strokes)`. `enabled = false` locks it once handed in.

## Tilt

```kotlin
val tilt = rememberTilt()
Canvas(Modifier.fillMaxSize()) { val roll = tilt.value?.roll ?: 0.0; side(Plot.fit(ps, size, 40f), P.O, P.polar(3.0, -roll)) }
```

Null without a sensor: give a finger way too. Read it only while drawing.

## Solids

```kotlin
val box = Solid.box(2, 3, 4)
val eye = rememberEye()
Solid3(box, eye = eye, kinds = setOf(Pick.Kind.FACE), onPick = { picked = it }, chosen = listOfNotNull(picked))
val volume = box.volume.show()
val cut = box.slice(Blade.level(2.0)).name
val flat = box.opened(folds)?.let { fold(it, 0.5) }
val giant = box.stretched(2, 1, 3)
```

- `Pick.Face(skin)` is a whole real face, also on round solids. `nets()` is slow: off the main thread.
- Use `slices` when a cut may fall in two.
- `folds`: edges left uncut. When `opened` is null, `pieces(folds)` and `ring(folds)` say why.

## In tests

Tags: "point A", "sketch", "solid", "handle", "face 0", "edge 3", "corner 2". `offers("Go on")`: a button called just that. Hands: `roundOn` for dials, `twistOn` for two fingers. For a short phone put `@Config(qualifiers = SHORT)` on your test and call `fits("after the cut")` after each step.
