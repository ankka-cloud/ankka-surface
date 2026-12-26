# Quickstart: proving a shared surface

How to see the feature work once it is built. The records are in [data-model.md](data-model.md),
the wire in [contracts/surface-http-delta.md](contracts/surface-http-delta.md).

## Prerequisites

Docker running (the HTTP suite starts Postgres), sbt, Node with the device package's dependencies
(`cd device && npm ci`).

## The suites

```bash
just check                                   # 0 findings: the scenarios, the glossary, the spec
sbt test                                     # the entity, rows, vocabulary and HTTP suites
cd device && npm run typecheck && npm test   # the fold and the model
```

Expected: all green, and the nine scenarios the spec names each have a test whose name says its
rule.

## By hand, against a consumer's service or the first-surface example

With the endpoint mounted at `/surfaces` (see `docs/get-started/first-surface.md`):

1. Open a surface for a group: `POST /surfaces/s-1/open` with `{"owner":"the-group"}`. The answer
   has `owner` `the-group` and `movedBy` null.
2. Move it as one steerer: `POST /surfaces/s-1/moves` with `{"shape":"shelf","request":"anything
   about Newcastle","steerer":"ana"}`. The answer has `movedBy` `ana`, version 2, and a rail entry
   with `steerer` `ana`.
3. Move it as another, with no request: `{"modifiers":{"time":"this weekend"},"steerer":"ben"}`.
   `movedBy` is `ben`, version 3; the rail entry still says `ana`.
4. Move it naming nobody: `{"shape":"item"}`. `movedBy` is null.
5. Name a blank steerer: `{"shape":"home","steerer":""}`. `400`, and the version has not moved.
6. Show from two devices: `POST /surfaces/s-1/show` with
   `{"device":"phone-1","deviceClass":"phone","steerer":"ana"}`, then one with no steerer. The
   surface's `showing` has `ana` on the first and null on the second.
7. List the group's surfaces: `GET /surfaces/?owner=the-group` answers `s-1` (the listing may lag
   a moment).
8. Send a v0.2.0 body, with no steerer anywhere: everything answers as it did.

## What it proves

Steps 2 to 4: FR-001 to FR-004 and FR-010. Step 5: FR-005. Step 6: FR-009. Steps 1 and 7: FR-007.
Step 8: FR-013. The interpreter being told the steerer (FR-006) and the device package (FR-011,
FR-012) are proved by the suites.
