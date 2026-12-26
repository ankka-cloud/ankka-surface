# The surface over HTTP: what 003 changes

The living contract is `specs/001-surface/contracts/surface-http.md`; the build folds this into
it. Nothing is removed or renamed; every addition is optional, so a caller of v0.2.0 is still
correct.

## Records

```
RailEntry { ..., steerer: string | null }
Showing   { ..., steerer: string | null }
Surface   { ..., movedBy: string | null }
```

- `owner` is whoever or whatever the consumer says holds the surface: a person or a group. A name
  alone.
- A **steerer** is whoever or whatever makes a move, by a name the consumer gives. The surface
  records it and compares it with nothing: who may steer is the consumer's rule, in front of the
  endpoint.
- `movedBy` is the steerer of the last move, and `null` when that move named none or the surface
  has not been moved. Opening, showing and hiding do not change it.
- `RailEntry.steerer` is the steerer of the move that made the entry. A request from the head
  entry's utterance replaces the entry, steerer included.
- `Showing.steerer` is whose device it is, when the device said.

## Bodies

```
Move { ..., steerer?: string }
Say  { ..., steerer?: string }
Show { ..., steerer?: string }
```

The fold of a `Move` gains a last step: ..., then the request put on the rail with the surface as
it then stands and the move's steerer, then `movedBy` set to the move's steerer.

## Routes

| Route | Change |
|---|---|
| `POST /{id}/moves` | also refuses `400` a blank `steerer`; a move naming a `steerer` and no part still names nothing and is refused |
| `POST /{id}/say` | `Say.steerer` is told to the interpreter and kept on the move it makes, replacing any the interpreter set, and clearing it when the say names none, as `utterance` does; refuses `400` a blank `steerer` |
| `POST /{id}/hear` | `Say.steerer` is told to the interpreter; nothing persisted; refuses `400` a blank `steerer` |
| `POST /{id}/show` | `Show.steerer` is kept on the device's showing; refuses `400` a blank `steerer` |
| `GET /?owner=<owner>` | unchanged; the owner may be a group |

Moves by different steerers are applied one at a time in the order they arrive, each raising the
version by one. None is refused because another steerer moved first, and a move carries no
condition on the version its steerer saw.

## What a device does

- May be given its steerer once. It then names it on every move (unless the move names one
  itself), on what it says and hears, and on its showing.
- Applies its own move locally by the same fold, steerer included: the rail entry's `steerer` and
  the surface's `movedBy`.
