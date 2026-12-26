# Tasks: A shared surface

**Input**: `specs/003-shared-surface/` (plan.md, spec.md, research.md, data-model.md,
contracts/surface-http-delta.md, quickstart.md)

**Tests**: included. Every scenario the spec names gets a test whose name says its rule, and each
test task names the break that must turn it red (`CLAUDE.md`: "Could this check pass while the
thing it checks is false?"). Break the behaviour once, watch it go red, put it back.

**Names in tests and documents**: `ana`, `ben`, `the-group`. Nothing names a product (FR-015).

## Phase 1: Setup

- [X] T001 Confirm the baseline is green before any change: `just check`, `sbt test`, and `cd device && npm ci && npm run typecheck && npm test`; record any failure that predates this feature in `specs/003-shared-surface/research.md` under a `## Baseline` heading
- [X] T002 Read ankka's rules for changing a stored event or state type (the `ankka-entities` skill or `../ankka/docs/`, at the version in `project/Dependencies.scala`) and record under research.md R7 in `specs/003-shared-surface/research.md` whether `Codecs.serializer` reads an object lacking a defaulted field and what it writes for `None` (absent or `null`)

## Phase 2: Foundational (the records every story reads)

- [X] T003 Add the optional fields, last and defaulted to `None`, in `surface/src/main/scala/ankka/surface/Surface.scala`: `Move.steerer`, `RailEntry.steerer`, `Showing.steerer`, `Show.steerer` (each `Option[String]`) and `Surface.movedBy: Option[String]`; add `Move.bySteerer(steerer: Option[String]): Move`; keep `Surface.empty` and every existing call site compiling; update the scaladoc of `Surface` and `Move` to say owner (a person or a group) and steerer
- [X] T004 [P] Add the same fields to `device/src/types.ts`: `Move.steerer?`, `Say.steerer?`, `Show.steerer?`, `RailEntry.steerer?: string | null`, `Showing.steerer?: string | null`, `Surface.movedBy?: string | null`, each read as absent-or-null
- [X] T005 Add to `surface/src/test/scala/ankka/surface/SurfaceEntitySuite.scala` a test that a `Moved` event, a `ShowingStarted` event and a `Surface` state serialized without the new fields (literal JSON as v0.2.0 wrote it, through the companion's serializers) still decode and fold to a surface with `movedBy` empty and no steerer on its rail or showings (FR-013); red if a new field is made required

**Checkpoint**: both halves compile with the new fields and nothing behaves differently.

## Phase 3: User Story 1 - Every move is kept with who made it (P1)

**Goal**: a move, and words said or heard, name a steerer; the journal, the rail and the surface keep it.

**Independent test**: open a surface, move it naming two steerers, read the surface, its rail and its journal.

### Tests

- [X] T006 [P] [US1] In `surface/src/test/scala/ankka/surface/SurfaceEntitySuite.scala`, one test per scenario, named by its rule: "A move is kept with the steerer who made it" (`movedBy`, version 2); "A move naming no steerer is kept with none" (`movedBy` cleared at version 3; red if the fold keeps the last named); "A move naming a blank steerer is refused and changes nothing" (bad request, version 1); "Each request on the rail names the steerer who made it"; "The journal keeps every move with its steerer" (the persisted `Moved` events, in order: `ana`, `ben`, none); "Moves by two steerers are both kept, in the order they were made" (version 3, `movedBy` `ben`); plus the edge cases that a request from the head entry's utterance replaces the entry with the later steerer, and that a move naming a steerer and no part is refused as naming nothing
- [X] T007 [P] [US1] In `surface/src/test/scala/ankka/surface/SurfaceRowsSuite.scala`, a test that the row after moves by two steerers equals what the entity answers, `movedBy` and rail steerers included (FR-011); red if the view folds apart from `Surface.applyEvent`
- [X] T008 [P] [US1] In `device/test/fold.test.ts`, tests that `applyMove` sets `movedBy` to the move's steerer and to null when it names none, puts the steerer on the rail entry, and replaces a same-utterance head entry steerer included; the expected values are the same literals T006 asserts, so the two folds are held to one answer
- [X] T009 [US1] In `surface/src/test/scala/ankka/surface/Fixtures.scala` add an interpreter that understands only what one named steerer says (overriding the three-argument `interpret`), and in `surface/src/test/scala/ankka/surface/SurfaceHttpSuite.scala` add: "What was said is kept with the steerer who said it, and the interpreter is told who" (`ben` not understood at version 1, then `ana` understood with the rail entry's steerer `ana`); `/moves` with a steerer answers `movedBy` and a blank one is a 400; `/hear` with a steerer reaches the interpreter and persists nothing; `/say` and `/hear` with a blank steerer are 400 before the interpreter is called; the existing two-argument `NewcastleInterpreter` still answers a say that names a steerer (FR-013)

### Implementation

- [X] T010 [US1] In `Surface.applyMove` (`surface/src/main/scala/ankka/surface/Surface.scala`) put `move.steerer` on the rail entry and, as the fold's last step, set `movedBy = move.steerer`; update the method's scaladoc to the contract's new order
- [X] T011 [US1] In `surface/src/main/scala/ankka/surface/SurfaceEntity.scala` refuse a move whose steerer is present and blank as `ErrorCode.BadRequest` ("a steerer needs a name"), after the opened check and before the vocabulary's; leave `Move.namesNothing` not counting the steerer, so a move naming only a steerer is still refused
- [X] T012 [US1] In `surface/src/main/scala/ankka/surface/Interpreter.scala` add `def interpret(surface: Surface, text: String, steerer: Option[String]): Interpretation = interpret(surface, text)` and say in the scaladoc that an interpreter overrides it to know who spoke
- [X] T013 [US1] In `surface/src/main/scala/ankka/surface/SurfaceEndpoint.scala` add `steerer: Option[String] = None` to `MoveBody` (passed by `toMove`) and to `SayBody`; `/say` and `/hear` refuse a blank steerer with `HttpProblem.badRequest`, call the three-argument `interpret`, and `/say` applies the move with `.bySteerer(body.steerer)` so the say's steerer replaces any the interpreter set
- [X] T014 [P] [US1] In `device/src/fold.ts` apply the steerer as the server does: the rail entry's `steerer` (null when absent) and `movedBy` set last on every move

**Checkpoint**: T006 to T009 green; `sbt test` and the device fold tests pass.

## Phase 4: User Story 2 - A surface is held by something other than one person (P2)

**Goal**: the owner may be a group; its surfaces are found by its name; steerers who are not the owner move it.

**Independent test**: open a surface for `the-group`, list that owner's surfaces, move it as `ana`.

- [X] T015 [US2] In `surface/src/test/scala/ankka/surface/SurfaceHttpSuite.scala` add "The owner of a surface need not be a person, and its surfaces are found by its name": `s-1` opened for `the-group`, `s-2` for another owner, `s-1` moved by `ana`; the listing for `the-group` is `s-1` only (awaiting the view) and it reads owner `the-group`, `movedBy` `ana`; red if the listing ignores its `owner` parameter
- [X] T016 [P] [US2] In `surface/src/test/scala/ankka/surface/SurfaceEntitySuite.scala` add a test that a move whose steerer differs from the owner, and one whose steerer equals it, are both accepted: the library compares a steerer with nothing (FR-008); red if any comparison is added
- [X] T017 [US2] Reword every scaladoc and comment that calls the owner a person in `surface/src/main/scala/ankka/surface/Surface.scala`, `SurfaceRows.scala` and `SurfaceEndpoint.scala` ("a person's surfaces" becomes "an owner's surfaces"; `OpenBody` and `Open` say a person or a group); no behaviour changes

**Checkpoint**: T015 and T016 green with no change to the entity's logic.

## Phase 5: User Story 3 - A renderer sees whose devices are showing the surface (P3)

**Goal**: a showing names the steerer whose device it is; the device package names its steerer everywhere.

**Independent test**: two devices show one surface, one naming a steerer; read the surface.

### Tests

- [X] T018 [P] [US3] In `surface/src/test/scala/ankka/surface/SurfaceEntitySuite.scala` add "A device showing a surface names the steerer whose device it is" (`phone-1` for `ana`, `tv-lounge` for none), that showing again under the same device id with another steerer replaces the showing, and that a blank steerer on a show is refused and changes nothing
- [X] T019 [P] [US3] In `surface/src/test/scala/ankka/surface/SurfaceHttpSuite.scala` add that `/show` with a steerer answers a showing carrying it, without one answers as before, and with a blank one is a 400
- [X] T020 [P] [US3] In `device/test/model.test.ts` (with `device/test/fakes.ts`) add that a model given `steerer: "ana"` sends it on `move`, `say`, `hear` and `show` and applies it locally before the answer; that a move naming its own steerer keeps it; and that a model given no steerer sends none, byte for byte what v0.2.0 sent (FR-012, FR-013)

### Implementation

- [X] T021 [US3] In `surface/src/main/scala/ankka/surface/SurfaceEntity.scala` refuse a show whose steerer is present and blank and carry `show.steerer` into the `Showing`; in `surface/src/main/scala/ankka/surface/SurfaceEndpoint.scala` add `steerer: Option[String] = None` to `ShowBody` and pass it
- [X] T022 [US3] In `device/src/model.ts` add `steerer?: string` to `SurfaceModelOptions`; name it on `move` (the move's own wins), `say`, `hear` and `show`; pass the stamped move to the local fold; export nothing new from `device/src/index.ts` beyond the changed types

**Checkpoint**: all suites green on both halves.

## Phase 6: Documents and polish

- [ ] T023 Fold `specs/003-shared-surface/contracts/surface-http-delta.md` into the living contract `specs/001-surface/contracts/surface-http.md`: the records, the bodies, the fold's last step, the routes' new refusals, the owner's meaning, the paragraph on moves by different steerers, and what a device does; say in its opening that spec 003 added the steerer
- [ ] T024 [P] Add decision `0003 — A surface may be shared: steerers are recorded, not admitted` to `DECISIONS.md` (context, decision, alternatives, consequences, from research.md R1 to R5, R8 and R12), written without naming any product, and amend 0001's consequence "A second person steering one surface is not designed. One person, many devices." with a pointer to 0003
- [ ] T025 [P] Rewrite "One person, many devices" and "The owner is a name" in `docs/reference/limitations.md` to what is now true (moves by several steerers are recorded with who made them; the library still does not decide who may steer; no version guard; one focus per surface) and update the page's `description`
- [ ] T026 [P] Update the pages that describe the records or the owner: `docs/reference/http-api.md`, `docs/reference/scala-api.md`, `docs/reference/device-package.md`, `docs/reference/glossary.md`, `docs/concepts/the-surface.md`, `docs/concepts/devices.md`, `docs/build/serve-surfaces.md` (who may steer is the consumer's rule), `docs/build/render-and-steer.md` (the `steerer` option), `docs/build/write-an-interpreter.md` (the three-argument method), `README.md` and `device/README.md`
- [ ] T027 Run `just docs-sync` then `just docs` so the included samples and `marketplace/plugins/ankka-surface/` are regenerated from their sources; commit what they change and nothing edited by hand under `marketplace/`
- [ ] T028 [P] Check each of the nine scenarios the spec names in `specs/003-shared-surface/spec.md` against the suites: every one has a test in `surface/src/test/scala/ankka/surface/` (and, for the fold, `device/test/`) whose name carries the scenario's rule; add or rename where one is missing, then run `just check` and confirm `0 findings`
- [ ] T029 Search the repository for what FR-014, FR-015 and SC-006 forbid: `grep -rniE "one person|a second person|single person" --include='*.md' --include='*.scala' --include='*.ts' .` outside `specs/001-surface/spec.md`, `specs/002-hear-and-focus/spec.md` and decision 0001's own text (history, left as written) must find nothing that states it as true today; and nothing added on this branch (`git diff main...HEAD`) names a product
- [ ] T030 Run the whole of `specs/003-shared-surface/quickstart.md`: `just check`, `sbt scalafmtAll scalafmtSbt`, `sbt test`, `cd device && npm run typecheck && npm test`; all green

## Dependencies

- Phase 1 before everything. T003 before every Scala task; T004 before every device task; T005 after T003.
- US1 (T006 to T014) needs only Phase 2. T009 needs T012 and T013 to compile; write it first and see it fail to compile, or red, then implement.
- US2 (T015 to T017) needs T010 for `movedBy` in its assertions; otherwise independent.
- US3 (T018 to T022): T020 and T022 need T014 (the local fold); T018, T019 and T021 need only T003.
- Phase 6 after the stories; T027 after T025 and T026; T029 and T030 last.

## Parallel opportunities

- T003 (Scala) with T004 (TypeScript).
- Within US1: T006, T007, T008 are different files; T014 (device) beside T010 to T013 (Scala).
- Within US3: T018, T019, T020.
- T024, T025, T026 are different documents.

## Implementation strategy

MVP is Phase 1 to Phase 3: a move kept with its steerer, end to end on the server and in the
device's fold. US2 adds no behaviour, only tests and words. US3 adds presence and the device
option. The documents come last so they describe what was built.
