# EventHub – Design & Modeling Diagrams

Diagrams from the lectures (Chapter 5 System Modeling), drawn from the real code.
They are written in **Mermaid**, so GitHub draws them right on the page.

| # | File | Diagrams | Scope |
|---|---|---|---|
| 1 | [01-context-and-architecture.md](01-context-and-architecture.md) | context model, layered architecture, backend packages, CI pipeline | whole system |
| 2 | [02-use-case.md](02-use-case.md) | actors, use case diagrams, use case descriptions | whole system, one diagram per group of actors |
| 3 | [03-class-diagram.md](03-class-diagram.md) | domain class diagram, enumerations | whole system |
| 4 | [04-sequence-diagrams.md](04-sequence-diagrams.md) | sign up, log in, event approval, booking, seat hold, usher scan | one scenario each |
| 5 | [05-activity-diagrams.md](05-activity-diagrams.md) | publishing an event, booking, check-in | one process each |
| 6 | [06-state-diagrams.md](06-state-diagrams.md) | Event, Booking, Seat | one object each |

**Why the scope differs:** context, architecture and class diagrams describe the structure of the whole
system, so each one covers all of EventHub. Sequence, activity and state diagrams describe behaviour,
and behaviour is modelled one piece at a time: one use case, one process or one object per diagram.
