# Data model: A shared surface

What changes on each record. Everything else is as `specs/001-surface/contracts/surface-http.md`
gives it. Every new field is optional; absent and `null` read the same.

| Record | Field | Type | Meaning | Set by |
|---|---|---|---|---|
| `Move` | `steerer` | string, optional | who makes the move | the caller; the device model's option |
| `RailEntry` | `steerer` | string or null | the steerer of the move that made the entry | the fold |
| `Surface` | `movedBy` | string or null | the steerer of the last move; null when it named none or no move was made | the fold, on every move |
| `Showing` | `steerer` | string or null | whose device it is | `Show.steerer` |
| `Show` | `steerer` | string, optional | whose device is showing | the caller; the device model's option |
| `Say` | `steerer` | string, optional | who said or typed the words | the caller; the device model's option |
| `Surface` | `owner` | string (unchanged) | whoever or whatever holds the surface: a person or a group | `Open.owner` |

## Rules

- A steerer is a name and nothing else: never compared with the owner, a list or the caller
  (FR-008).
- A steerer that is present and blank is refused as a bad request and records nothing (FR-005).
- A steerer is not a part of a move: a move naming a steerer and no part is refused as naming
  nothing.
- A move with no steerer is accepted as before and sets `movedBy` to null (FR-003, FR-004).
- A request whose utterance is the head rail entry's replaces that entry, steerer included
  (FR-002).
- One device has one showing: showing again under the same device id replaces it, steerer
  included.
- `Focus` is unchanged.

## Events

The set is closed and unchanged: opened, moved, showing started, showing stopped, closed. `Moved`
carries the `Move`, so it carries its steerer; `ShowingStarted` carries the `Showing`, so it
carries its. No new event, no new manifest. An event written before this feature has neither field
and folds to a surface with `movedBy` null and rail entries and showings with no steerer.

## The fold of a move

The shape; the anchor (`clearAnchor` wins); each `clearModifiers` key removed and each `modifiers`
entry set; the pending (`clearPending` wins); the request put on the rail with the surface as it
then stands and the move's steerer; `movedBy` set to the move's steerer. The version is the
event's.

## The seam

`Interpreter.interpret(surface, text, steerer)`, defaulting to `interpret(surface, text)`.
