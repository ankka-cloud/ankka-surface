# Review: A shared surface (003)

**Verdict:** Approve with comments. The first two under "Should fix" are expected before merge; the rest are optional.

**What it does:** A move, the words said or heard, and a showing may each name a steerer. The journal, the rail entry and a new `movedBy` on the surface keep the name, and the library checks it against nothing. The device package takes its steerer once and names it on everything it sends. An owner may now be a group.

**Should it exist:** Yes. Decision 0001 left a second steerer undesigned and a consumer now needs one. The change is optional fields on existing records and one defaulted method, with no new component or event.

**Read:** In full: every changed file under `surface/src/main` and `device/src`, all test diffs, `docs/`, the living contract, `DECISIONS.md`, `GLOSSARY.md`, the READMEs, the feature file, the skill source, and this spec's `spec.md`, `plan.md`, `tasks.md`, `research.md`, `data-model.md` and contract delta. Not read line by line: `marketplace/` (generated; `docs check` holds it to its source), `quickstart.md`, `checklists/`. Opened outside the diff: the whole of `model.ts`, `SurfaceEntity.scala` and `SurfaceEndpoint.scala`, `device/test/example.test.ts`, `docs/contributing/documentation.md`, `mkdocs.yml`, `build.sbt`.

**Size:** 55 files, +1814 -179. Production code is 8 files, +148 -43; tests are 6 files, +407 -2; the rest is documents. The gather script asks for a split on the total; none is needed, since the code is small and already split by story in the commits.

## Should fix

- `device/src/model.ts:185` — issue (non-blocking): the answer to a device's own move is held without comparing versions, so on a shared surface it can overwrite a newer move by another steerer. Reproduced with fakes: `ana` posts a move, `ben`'s later move arrives on the stream as version 4, then `ana`'s answer arrives as version 3; the model goes back to version 3, `movedBy: "ana"`, and stays there until the next change. The refusal path at line 189 does the same: it put version 2 back over the streamed version 4. The two `#set` calls predate this branch, which is why this does not block. But the branch makes concurrent steerers a supported case, and there SC-002 ("a person looking at any device ... can tell who made the last change") is false, as is the contract's rule that a renderer ignores a lower version. Suggestion: take the answer unless a higher version is already held, restore only when nothing newer arrived, and add a test for each path:

  ```ts
  const surface = await this.#post<Surface>("moves", named);
  if (this.#surface === null || surface.version >= this.#surface.version) this.#set(surface, "answer");
  return surface;
  // in the catch:
  if (before !== null && this.#surface?.version === before.version) this.#set(before, "local");
  ```

  Decide in the same change what a `removed` event during the move should leave: the first condition above would hold a closed surface again, as the code does today.

  Resolved: the answer is held unless a higher version is; a refusal restores only when nothing newer came; a surface closed meanwhile stays gone under either. Three tests, each seen red first. 3bab5a3

- `docs/build/render-and-steer.md:109` — issue (non-blocking): the new TypeScript sample is typed into the page. `docs/contributing/documentation.md` says a TypeScript sample is a region of `device/test/example.test.ts`, run against the fakes, and that a block written by hand says so in the sentence before it. This one does neither, so nothing fails if the `steerer` option changes, and it is the only sample of the device half of this feature. `docs check` does not catch it. The rule does not call itself blocking. Suggestion: add a `docs:start steerer` region to `example.test.ts` that builds the model and asserts the steerer is sent, include it here, and run `just docs-sync`.

  Resolved: the sample is the `steerer` region of `example.test.ts`, which asserts the steerer is sent (region 3bab5a3, page 2e6ec07)

- `docs/build/serve-surfaces.md:114` — suggestion (if-minor): the page tells a consumer who relies on who made a move to put its own route in front and set `steerer` from the signed-in caller, and three other places send the reader here for it. No sample shows it. It is the one step that makes the recorded name trustworthy, and it is not obvious: a say needs the interpreter as well as the entity. Suggestion: a tested Scala region showing a consumer's route that calls the entity with `Move(...).at(now).bySteerer(Some(caller))`, and a sentence on what to do for a say.

  Resolved: `SteeredEndpointSuite` holds and tests a consumer's route for a move and for a say; the page includes it and says the library's own endpoint must not admit those callers, 396cc9f

## Nits

- `docs/build/write-an-interpreter.md:24` — nitpick (non-blocking): the seam is shown with `@unused`, whose import is not on the page. It silences a compiler warning and is not part of the contract; `docs/reference/scala-api.md` leaves it out. Show the same signature in both.
  Resolved: `@unused` removed from the page, 2e6ec07
- `docs/contributing/documentation.md:66` — nitpick (non-blocking): this lists the one example vocabulary every page uses, with the owner `ada`. The pages now also use the steerer `ana`, which is not listed and reads like a misspelling of `ada`. Add it to the list.
  Resolved: `ana` and `ben` listed, 2e6ec07
- `mkdocs.yml:7` — nitpick (non-blocking): the site description still speaks only of "every device a person has". `README.md` and `docs/index.md` keep that phrase but add a sentence on groups; this one was not in T029's search, which covers `.md`, `.scala` and `.ts` only. SC-006 is about documents, so a few words here would finish it.
  Resolved: the description names a group, 2e6ec07
- `docs/concepts/the-surface.md:56` — nitpick (non-blocking): several edited paragraphs were not rewrapped and now run well past the width of their neighbours (also in `write-an-interpreter.md`, `how-it-works.md`, `README.md` and the skill source).
  Resolved: wrapped, 2e6ec07

## Praise

- `surface/src/main/scala/ankka/surface/Interpreter.scala:21` — praise: a second method that hands on to the first tells an interpreter who spoke without breaking one already written, and the HTTP suite proves it with the unchanged `NewcastleInterpreter`.
- `surface/src/test/scala/ankka/surface/SurfaceEntitySuite.scala:228` — praise: old data is tested from literal JSON without the new fields, for both events and state, so making a field required would turn it red.
- `surface/src/main/scala/ankka/surface/Surface.scala:101` — praise: `movedBy` is set on every move, absent included, and the entity, the row and the device fold each have a test that a move naming no steerer clears it or that the folds agree.

## Checks applied

- **General groups applied:** correctness, design and scope, error handling, concurrency and state, security (the steerer is caller-supplied and unverified; the documents say so), data (stored events and state), tests, API and compatibility, documentation, commit hygiene.
- **Skipped:** performance, observability, dependencies and build: nothing in the diff touches them.
- **Language skills:** `pr-review-scala` (serialization, types, error handling, tests, API design) and `pr-review-typescript` (promises, types, nullability, public API, tests).
- **Against the spec:** FR-001 to FR-015 were each traced to code or documents. The gap found is SC-002 under concurrent moves, first finding. All nine scenarios have a test carrying their rule. Commit headers follow Conventional Commits.
- **Documentation in every supported language:** the library has a Scala half and a TypeScript half, and each half's part of the feature is documented. The gaps are the second and third findings. The limitations page is updated.
- **Project rules read:** `CLAUDE.md`, `docs/contributing/documentation.md`, `.githooks/commit-msg`. There is no `REVIEW.md` and no `.claude/rules/`.
- **Enforced by tooling, not reviewed:** formatting (scalafmt), unused code and warnings (`-Wunused:all -Werror`), drift of included samples and the rendered skill (`docs check`).
- **Run:** `sbt scalafmtCheckAll test`, 58 passed, Postgres in Docker included; `npm run typecheck` clean and `npm test`, 33 passed; `just check`, 0 findings; `docs check`, no problems. The first finding was reproduced with a throwaway script outside the repository. The tests were not mutated to see each go red; that they can fail was judged by reading.
