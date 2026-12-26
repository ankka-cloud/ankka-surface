# Glossary

The words the features, the spec and the code use for one thing each.

### surface

The representation of what a person last asked for, held on the server as an event sourced entity.
It has a shape, may have an anchor, carries modifiers, may hold a pending act, keeps a rail, lists
the devices showing it, and has a version.

### shape

What the surface is showing, named by the consumer's vocabulary: a shelf, an item, a result. Not a
screen: the same shape renders differently on each device class.

### anchor

The thing the shape is about, by kind and id: a theme, a market, a person. The consumer's
vocabulary names the kinds.

### modifier

A named qualifier on the shape, by key and value: a time, an order, a stance. The vocabulary names
the keys.

### pending

An act the person has begun and not committed, held on the surface so every device shows it;
committing it is the consumer's own route, never the surface's.

### move

One change to the surface, with as many parts as it names, applied together.

### request

The words a person said or typed that led to a move; kept on the rail.

### utterance

One stretch of speech, named by the device that hears it, so the moves made from its partial words
share one rail entry.

### hear

To ask the interpreter what it would make of words, with nothing persisted.

### focus

Where the attention is, beside the surface and apart from it: the card under a thumb, the outcome a
finger rests on. The latest value only; its keys are the vocabulary's focus keys.

### rail

The last few requests, newest first, each with the surface it left; the way back.

### interpreter

The consumer's function from the surface and a request's text to a move, or to a reason it could
not make one.

### vocabulary

What a consumer declares a surface may hold: the shapes, the anchor kinds, the modifier keys, the
pending kinds, the device classes, the home shape, the rail's length and the focus keys.

### device

Anything rendering a surface, named by an id of its own and a device class.

### device class

How a device renders: phone, laptop, tv, or whatever the vocabulary names.

### showing

A device's record on the surface, with its class and whether it is in a room.

### room

A device setting that marks it as showing the surface where others can see; a renderer hides what
is personal.

### version

A counter on the surface, up by one on every change recorded, by which a renderer orders what it is
given.

### open

To give a surface its owner and home shape; a surface not opened holds nothing and refuses every
move.

### close

To delete a surface, freeing its id.

## Everyday words

answer, bad, clearing, conflict, found, given, heard, hides, holds, home, keys, kinds, length, made,
names, newest, nothing, owner, reads, reason, refused, removed, restarts, said, service, sets,
streaming, told, turns, twice, understands, understood
