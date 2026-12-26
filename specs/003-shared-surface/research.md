# Research: A shared surface

Each decision the plan rests on. The three under `## Clarifications` in the spec's first session
and the three in its second are the person's; the rest are the plan's.

## R1. Steerers are recorded, not admitted

- **Decision**: The surface keeps the steerer each move names and compares it with nothing.
- **Rationale**: The person's answer. It matches how the owner is held (decision 0001: a name,
  authentication is the consumer's), and it leaves who may steer where the caller's identity is
  known: in front of the endpoint.
- **Alternatives**: A list of steerers on the surface with admit and remove commands, refusing
  others: lost, the library would enforce a rule it cannot check against the caller.

## R2. `owner` stays and widens

- **Decision**: The field and the word stay `owner`; it may name a person or a group. `holder` is
  refused as a synonym.
- **Rationale**: The person's answer. No wire break for the released consumer; the library never
  knew an owner was a person.
- **Alternatives**: Rename to `holder` (a break in the contract, the events and the device
  package); a `holder` beside `owner` (two words for one thing).

## R3. Presence rides on showing

- **Decision**: `Show` may name a steerer; `Showing` carries it.
- **Rationale**: The person's answer. A device already announces itself; one optional name says
  whose it is, with no new command or event.
- **Alternatives**: A presence record of its own: more than was asked.

## R4. The wire names

- **Decision**: `steerer` on `Move`, `Say`, `Show`, `RailEntry` and `Showing`; `movedBy` on
  `Surface`.
- **Rationale**: One word for one thing wherever a record names its own steerer. On the surface a
  bare `steerer` would read as "the surface's steerer", which is the idea this feature rejects (a
  surface has many); `movedBy` says it is the last move's.
- **Alternatives**: `by` everywhere (short, but not the glossary's word); `steerer` on the surface
  (misleading).

## R5. `movedBy` is the last move's steerer exactly

- **Decision**: Every move sets `movedBy` to the steerer it named, absent included. Opening,
  showing, hiding and closing leave it.
- **Rationale**: The person's answer: a renderer never credits a change to someone who did not
  make it.
- **Alternatives**: Keep the last steerer named: lost for that reason.

## R6. Where the steerer sits in the fold

- **Decision**: The contract's order gains a last step: the shape, the anchor, the modifiers, the
  pending, the request put on the rail with the move's steerer, then `movedBy` set. A request
  from the head entry's utterance replaces that entry whole, steerer included.
- **Rationale**: "The fold is the contract": the order is stated once and the entity, the view and
  the device apply it. `movedBy` last, because it describes the move and reads nothing of it.
- **Alternatives**: None considered worth recording; the step commutes with the others.

## R7. Old data and old callers

- **Decision**: Every new field is an `Option` defaulting to `None`, last in its case class. No
  event type, manifest or serializer name changes; no migration.
- **Rationale**: 002 added `utterance` to `Move` and `RailEntry` the same way and v0.1 journals
  read. An absent field and `null` read the same in the contract. A suite decodes a `Moved` event
  and a `Surface` row written without the fields, so the claim is tested and not assumed.
- **Alternatives**: A new event (`MovedBy`): lost, one move is one event (001 R1).
- **Verified in the build**: ankka's `docs/build/serialization.md` allows both adding an optional
  field and adding one with a default to a stored type: an old value lacks the field and reads as
  absent. The Scala SDK omits a field equal to its declared default, so a `None` steerer is absent
  from what is written, not `null`. `SurfaceEntitySuite` reads the JSON v0.2.0 wrote.

## R8. The interpreter is told the steerer without breaking the seam

- **Decision**: `Interpreter` keeps `interpret(surface, text)` abstract and gains
  `interpret(surface, text, steerer: Option[String])`, which calls it by default. The endpoint
  calls the three-argument method.
- **Rationale**: FR-006 and FR-013 together: an interpreter that wants the steerer overrides one
  method; one written before this feature needs no change.
- **Alternatives**: Change the one method's signature (breaks every consumer's source); put the
  steerer on the `Surface` handed in (it is not the surface's state).

## R9. A say's steerer wins over one the interpreter set

- **Decision**: `/say` applies the interpreter's move with the say's text as its request, the
  say's utterance, and the say's steerer, each replacing what the interpreter's move held; a say that names no steerer leaves the move with
  none.
- **Rationale**: The interpreter decides what is shown, not who asked; the same rule the request
  and the utterance already follow.

## R10. Blank steerers are refused where they arrive

- **Decision**: The entity refuses a blank steerer on a move and on a show, as a bad request; the
  endpoint refuses one on `/say` and `/hear` before calling the interpreter.
- **Rationale**: FR-005. The entity is the only place a move changes, so the rule holds for a
  consumer that calls it without the endpoint; `/hear` never reaches the entity's commands, so the
  endpoint checks there.

## R11. The device's steerer is an option; a move's own wins

- **Decision**: `SurfaceModelOptions.steerer?`. The model names it on `move`, `say`, `hear` and
  `show`; a `Move` that names a steerer itself keeps it.
- **Rationale**: FR-012: one place. The exception serves a device that steers for more than one
  (a consumer's agent relaying a person's tap) without a second model.

## R12. No version guard, no focus change, no listing by steerer

- **Decision**: None of the three is in this feature.
- **Rationale**: The person's answer on the guard; the spec's assumptions on the others. Each can
  be added later as an optional field or a query, without a break.

## R13. Nothing is asked of ankka

- **Decision**: The feature uses only what the library already uses: an event sourced entity, a
  view, an HTTP endpoint.
- **Rationale**: No new component kind; the version in `project/Dependencies.scala` stands.

## Design finished

2026-12-26: analyze reported nothing above LOW.
