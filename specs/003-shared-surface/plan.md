# Implementation Plan: A shared surface

**Branch**: `003-shared-surface` | **Date**: 2026-12-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-shared-surface/spec.md`

## Summary

A move, the words said or heard, and a showing may each name a **steerer**; the surface keeps the
name and compares it with nothing. The journal's `Moved` event carries the move's steerer, a rail
entry carries the steerer of its request, the surface carries the steerer of its last move
(`movedBy`), and a showing carries the steerer whose device it is. The **owner** stays a name and
its meaning widens to a person or a group. Every new field is optional and absent by default, so
the journal, the rows, the wire and the earlier device package all read as before. The interpreter
seam gains a second method with a default, so an interpreter written before this feature compiles
and runs unchanged. The device package takes its steerer once, in its options, and names it on
every move, say, hear and show.

## Technical Context

**Language/Version**: Scala 3.9.0 (`surface/`); TypeScript, run by Node directly from `.ts` (`device/`)

**Primary Dependencies**: ankka SDK, runtime and HTTP at the version in `project/Dependencies.scala` (0.21.0); the device package has no runtime dependency

**Storage**: ankka's event journal and view rows (Postgres in the HTTP suite, in Docker); no schema of this library's own

**Testing**: munit with ankka's testkit (`sbt test`); Node's test runner (`cd device && npm run typecheck && npm test`); the living features through `just check`

**Target Platform**: a consumer's JVM service on ankka; browsers and Node for the device package

**Project Type**: a library with two halves and one HTTP contract between them

**Performance Goals**: none new; a move stays one event and one row write

**Constraints**: no wire break against v0.2.0 (FR-013); the fold reads no clock; the entity, the view and the device fold a move identically (FR-011); nothing names a product (FR-015)

**Scale/Scope**: four optional fields on existing records, one field on two bodies, one defaulted method on the seam, one option on the device model; about ten source files, six suites, the contract, the decision record and the documentation pages that describe an owner or a steerer

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

`.specify/memory/constitution.md` is the unfilled template, so the gates are the principles in
`CLAUDE.md`.

| Principle | Gate | Before design | After design |
|---|---|---|---|
| Nothing here names a product | Steerer and owner names in code, tests and documents are neutral (`ana`, `ben`, `the-group`) | pass | pass |
| Focus is not the surface | The focus lane is untouched; a steerer is never written by a finger | pass | pass |
| The surface never acts | A steerer is recorded, never enforced; nothing is committed by naming one | pass | pass |
| The fold is the contract | The steerer's place in the fold is stated in the contract and applied the same in `Surface.applyMove`, the view (which calls it) and `device/src/fold.ts` | pass | pass |
| Effects are inert data; the fold reads no clock | The steerer is data on the command; no clock, no lookup | pass | pass |
| Could this check pass while the thing it checks is false? | Each suite task names the break that turns it red | pass | pass |

No violations; Complexity Tracking is empty.

## Design

Decisions and their alternatives are in [research.md](research.md); the records are in
[data-model.md](data-model.md); the wire is [contracts/surface-http-delta.md](contracts/surface-http-delta.md),
which the build folds into the living contract `specs/001-surface/contracts/surface-http.md`.

1. **Records** (`Surface.scala`, `device/src/types.ts`): `Move.steerer`, `RailEntry.steerer`,
   `Showing.steerer`, `Show.steerer`, each `Option[String] = None`; `Surface.movedBy:
   Option[String] = None`. Last in each case class, defaulted, as `utterance` was added in 002.
   `Move.bySteerer(steerer)` sits beside `fromUtterance`; `Move.namesNothing` does not count the
   steerer.
2. **The fold** (`Surface.applyMove`, `fold.ts`): after the request is put on the rail (the entry
   carrying `move.steerer`), `movedBy` becomes `move.steerer`, absent included. No other event
   touches `movedBy`. `ShowingStarted` already carries the whole `Showing`.
3. **Refusals** (`SurfaceEntity`): a move or a show whose steerer is blank is refused as a bad
   request, after the opened check and before the vocabulary's. The endpoint refuses a blank
   steerer on `/say` and `/hear` before the interpreter is called.
4. **The seam** (`Interpreter.scala`): `def interpret(surface, text, steerer: Option[String]):
   Interpretation = interpret(surface, text)`. The endpoint calls the three-argument method.
5. **The endpoint** (`SurfaceEndpoint.scala`): `MoveBody.steerer`, `SayBody.steerer`,
   `ShowBody.steerer`; `/say` puts the say's steerer on the interpreter's move (the say's wins over
   one the interpreter set); `/hear` passes it to the interpreter and persists nothing.
6. **The device package** (`model.ts`, `fold.ts`, `types.ts`): `SurfaceModelOptions.steerer?`; the
   model names it on `move` (a steerer the move itself names wins), `say`, `hear` and `show`, and
   the local fold applies it as the server does.
7. **Documents**: the living contract; `DECISIONS.md` 0003 (recorded, not admitted; owner widened;
   presence on showing; no version guard), amending 0001's "one person, many devices"; the
   limitations page; the concept, build and reference pages; the READMEs; the rendered skill by
   `just docs-sync`.

## Project Structure

### Documentation (this feature)

```text
specs/003-shared-surface/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/surface-http-delta.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
surface/src/main/scala/ankka/surface/
├── Surface.scala            # records, the fold, Move/Show commands
├── SurfaceEntity.scala      # the blank-steerer refusals
├── SurfaceEndpoint.scala    # bodies, /say and /hear passing the steerer
└── Interpreter.scala        # the defaulted three-argument method
surface/src/test/scala/ankka/surface/
├── Fixtures.scala           # an interpreter that understands only one steerer
├── SurfaceEntitySuite.scala # fold, refusals, journal, old events
├── SurfaceRowsSuite.scala   # the row agrees with the entity
└── SurfaceHttpSuite.scala   # the wire, say/hear, show, by-owner, v0.2.0 bodies
device/src/                  # types.ts, fold.ts, model.ts
device/test/                 # fold.test.ts, model.test.ts
features/surface/surface.feature, GLOSSARY.md          # written by specify
specs/001-surface/contracts/surface-http.md            # the living contract
DECISIONS.md, README.md, device/README.md, docs/**     # what is now true
```

**Structure Decision**: The two existing halves, no new module, file or component. The living
contract stays where both halves already point (`specs/001-surface/contracts/`); this feature's
`contracts/` holds only what changes.

## Complexity Tracking

None.
