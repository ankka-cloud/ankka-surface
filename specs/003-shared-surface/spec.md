# Feature Specification: A shared surface

**Feature Branch**: `003-shared-surface`

**Created**: 2026-12-26

**Status**: Draft

**Input**: User description: "A shared surface: a surface held by something other than one person, with more than one steerer. Today (decision 0001) a surface has one person and a second person steering it is not designed. A consumer needs a surface that a group of people holds: it is steered by the consumer's own agent and by each person present, and each move is kept with who made it. Asked of this library: a surface whose owner is not a single person, that admits more than one steerer, and that records the steerer of every move. The shapes, anchor kinds and device classes stay the consumer's vocabulary; nothing in this repository names the consumer's product. Source: a second consumer's request, read against v0.2.0 of this library."

## Why

Decision 0001 gave a surface one person and left a second person steering it undesigned: two people
moving one surface both succeed today, nothing records which of them made a move, and nothing tells
either that the other is there. A second consumer holds a surface for a group: its own agent steers
it, and so does each person present. It needs three things of the library and no more: the owner of
a surface may be something other than a person, a move is kept with who made it, and a renderer can
see whose devices are showing the surface. Who may steer stays the consumer's rule, in front of the
endpoint, as the authentication of an owner already is.

## Clarifications

### Session 2026-12-26

- Q: Should the surface itself know who its steerers are, or only record the steerer each move
  names? → A: Record only. Each move names its steerer and the surface keeps it; who may steer is
  the consumer's rule in front of the endpoint. A move naming no steerer still works.
- Q: What is the thing that holds a shared surface called, in the glossary and on the wire? → A:
  `owner` stays, and its meaning widens to whoever or whatever the consumer says holds the surface:
  a person or a group. No wire break.
- Q: Should the surface say who is there? → A: Yes, on showing: a device showing the surface may
  name the steerer whose device it is, and each showing carries that name.

- Q: Do the proposed glossary terms `owner`, `steerer` and `journal` stand? → A: All three, as
  proposed, with `holder` refused as a synonym of `owner`.
- Q: When a move names no steerer, what does the surface show for its last move? → A: No steerer.
  The surface describes its last move exactly and never credits a change to someone who did not
  make it.
- Q: May a move be made conditional on the version its steerer saw? → A: No, not in this feature.
  Every move is applied in the order it arrives; a stale confirmation is refused where the act is
  committed, on the consumer's own route.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Every move is kept with who made it (Priority: P1)

A consumer whose surface is steered by several people, and by an agent of its own, names the
steerer on each move. The surface keeps the name: in its journal for every move, on the rail entry
for a move that carries a request, and on the surface itself for the last move made, so every
device can show who changed what is shown and the consumer's own projections can read who asked
for what.

**Why this priority**: It is the request. Without it two steerers are indistinguishable and a
consumer cannot let more than one person steer and still say who did what.

**Independent Test**: Open a surface, move it twice naming two different steerers, and read the
surface, its rail and its journal: each move is there with its steerer.

**Acceptance Scenarios**:

- added `features/surface/surface.feature`: A move is kept with the steerer who made it
- added `features/surface/surface.feature`: A move naming no steerer is kept with none
- added `features/surface/surface.feature`: A move naming a blank steerer is refused and changes nothing
- added `features/surface/surface.feature`: Each request on the rail names the steerer who made it
- added `features/surface/surface.feature`: The journal keeps every move with its steerer
- added `features/surface/surface.feature`: Moves by two steerers are both kept, in the order they were made
- added `features/surface/surface.feature`: What was said is kept with the steerer who said it, and the interpreter is told who

---

### User Story 2 - A surface is held by something other than one person (Priority: P2)

A consumer opens a surface for a group, or for anything else it names, and not for a person. The
library holds the owner's name and nothing else about it, as it does today; what changes is what
the word is allowed to mean, and that the surfaces an owner holds are found by that name whoever or
whatever the owner is.

**Why this priority**: The library already takes any name as an owner, so this story is mostly the
meaning of a word, the documents that state it and a scenario that pins it. It matters because the
decision record and the glossary say otherwise today.

**Independent Test**: Open a surface for a name that is no person's, list the surfaces of that
owner, and have several steerers, none of them the owner, move it.

**Acceptance Scenarios**:

- added `features/surface/surface.feature`: The owner of a surface need not be a person, and its surfaces are found by its name

---

### User Story 3 - A renderer sees whose devices are showing the surface (Priority: P3)

A device showing a shared surface may name the steerer whose device it is. Every renderer is then
given, with the surface, the devices showing it and whose each one is, so a person at one device
sees that others are there.

**Why this priority**: The first two stories are usable without it; this one answers the standing
limitation that nothing tells either person the other is there, with one optional name.

**Independent Test**: Have two devices show one surface, each naming a different steerer, and read
the surface: each showing carries its steerer; a device that names none shows as before.

**Acceptance Scenarios**:

- added `features/surface/surface.feature`: A device showing a surface names the steerer whose device it is

---

### Edge Cases

- A move that names no steerer is accepted and kept with none; the surface then shows no steerer
  for its last move, even when the move before it named one.
- A steerer named as blank text is refused as a bad request and changes nothing.
- A steerer is not a part of a move: a move that names a steerer and nothing else is refused as a
  move naming nothing, as it is today.
- Two steerers move at nearly the same time: both moves are recorded, in the order they arrive,
  each on top of what the one before left, each with its own steerer. Neither is refused.
- The moves made from one utterance still share one rail entry; the entry carries the steerer of
  the latest of them.
- Words said by a steerer and not understood change nothing, as today.
- A device that shows the surface again under the same device id with another steerer replaces its
  earlier showing; one device has one showing.
- A surface written before this feature has no steerer anywhere, reads as it did, and its journal
  is rebuilt without loss.
- A steerer's name is the consumer's: the library does not check it against the owner, a list, or
  the caller.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: A move MAY name its steerer. The surface MUST keep a move with the steerer it named:
  the journal's record of the move carries it.
- **FR-002**: A rail entry MUST carry the steerer of the move that made it. A request from the head
  entry's utterance replaces that entry, steerer included.
- **FR-003**: The surface MUST show the steerer of the last move made, and none when that move
  named none. Opening, showing, hiding and closing do not change it.
- **FR-004**: A move naming no steerer MUST be accepted exactly as it is today.
- **FR-005**: A steerer named as blank text MUST be refused as a bad request, before anything is
  recorded: on a move, on words said or heard, and on a showing.
- **FR-006**: Words said MAY name the steerer who said them. The interpreter MUST be told that
  steerer, and the move it makes MUST be kept with it. Words heard MAY name a steerer, told to the
  interpreter in the same way, with nothing recorded.
- **FR-007**: The owner of a surface MUST be allowed to be anything the consumer names: a person or
  a group. The library holds the name alone, and lists an owner's opened surfaces by it.
- **FR-008**: The library MUST NOT decide who may steer: it compares a steerer with nothing. That
  rule is the consumer's, in front of the endpoint.
- **FR-009**: A device showing the surface MAY name the steerer whose device it is, and the showing
  MUST carry it. A showing that names none reads as it does today.
- **FR-010**: Moves by different steerers MUST be applied one at a time in the order they arrive,
  each raising the version by one; none is refused because another steerer moved first, and a move
  carries no condition on the version its steerer saw.
- **FR-011**: The entity, the view and the device package MUST apply a steerer the same way: a
  device that makes a move applies it locally, steerer included, and what the server answers
  agrees with it.
- **FR-012**: The device package MUST let a consumer give a device its steerer once, and MUST then
  name that steerer on the device's moves, on what it says and hears, and on its showing.
- **FR-013**: Everything stored and everything sent before this feature MUST still be read: a
  journal with no steerers, a request with none, a device package of the earlier release
  against the new server, and an interpreter written before this feature, which is not told the
  steerer and needs no change.
- **FR-014**: The contract, the decision record, the glossary, the limitations and the pages that
  describe an owner as one person MUST say what is now true, and the decision record MUST record
  why steerers are recorded and not admitted.
- **FR-015**: Nothing here names a product.

### Key Entities

- **Steerer**: Whoever or whatever makes a move, by a name the consumer gives: a person, or the
  consumer's own agent. A name alone; the library knows nothing else of it.
- **Owner**: Whoever or whatever the consumer says holds a surface: a person or a group. A name
  alone.
- **Move**: Gains the steerer who made it, optionally.
- **Rail entry**: Gains the steerer of its request.
- **Surface**: Gains the steerer of its last move.
- **Showing**: Gains the steerer whose device it is, optionally.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: For a surface moved by several steerers, a reader of its journal attributes every
  move to the steerer it named: none lost, none attributed to another.
- **SC-002**: A person looking at any device showing the surface can tell who made the last change
  and who made each request on the rail, without asking the consumer's service anything else.
- **SC-003**: A person at one device can tell whose devices are showing the surface from what that
  device was already given.
- **SC-004**: A consumer of the earlier release upgrades with no change to its code or its stored
  data and sees no change in behaviour until it names a steerer.
- **SC-005**: A consumer gives a device its steerer in one place, and every move, say and showing
  from that device then carries it.
- **SC-006**: No document in the repository still says a surface has one person.

## Assumptions

- Who may steer, and whether a named steerer is who the caller is, are the consumer's to decide in
  front of the endpoint. The library records and does not enforce.
- The focus lane does not change. A focus names the device that set it, and the device's showing
  names its steerer; that is enough to say whose attention it is.
- Opening and closing a surface name no steerer. A consumer that wants to know who opened one holds
  that itself.
- A pending act names no steerer of its own; the move that set it does, in the journal. A consumer
  that shows who began an act puts the name in the pending's fields, which are its vocabulary's.
- No move is made conditional on the version its steerer saw. Committing a pending act is the
  consumer's route, and that route is where a stale confirmation is refused.
- Listing surfaces by steerer is not offered; a consumer projects the journal for that.
- The second consumer builds against the released contract, so this feature ships as a release
  that an earlier consumer takes without change.

## Not in this feature

- A list of steerers held by the surface, and refusing a move from one not on it.
- A focus per steerer.
- Telling a steerer that another moved first, beyond the surface it is streamed.
