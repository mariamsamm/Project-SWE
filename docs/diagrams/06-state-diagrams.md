# 6. State Diagrams

State diagrams show how an object reacts to events: states are boxes, events are the arrows.
These follow the life-cycle methods in `Event.java`, `Registration.java`, `Seat` / `SeatingService` and `AdminService`.

## 6.1 Event

```mermaid
stateDiagram-v2
    [*] --> DRAFT : create()
    DRAFT --> DRAFT : update()
    DRAFT --> PENDING_REVIEW : submit()
    DRAFT --> [*] : delete() [no bookings]
    PENDING_REVIEW --> PUBLISHED : admin approves
    PENDING_REVIEW --> REJECTED : admin rejects [reason]
    PENDING_REVIEW --> REVISION_REQUIRED : admin requests revision [feedback]
    REVISION_REQUIRED --> REVISION_REQUIRED : update()
    REVISION_REQUIRED --> PENDING_REVIEW : submit()
    PUBLISHED --> DRAFT : admin unpublishes
    REJECTED --> [*] : delete()

    note right of DRAFT
        delete() is allowed in any state
        while the event has no bookings
    end note

    note right of PUBLISHED
        shown on the homepage
        bookings open until the deadline
    end note
```

`CANCELLED` exists in `EventStatus`, but no action in the current code moves an event into it,
so it is not drawn. An admin takes a published event down with **unpublish** (back to DRAFT).

## 6.2 Booking (Registration)

```mermaid
stateDiagram-v2
    [*] --> PENDING : register() [MANUAL event]
    [*] --> CONFIRMED : register() [AUTOMATIC event]
    PENDING --> CONFIRMED : organizer approves
    PENDING --> REJECTED : organizer rejects
    PENDING --> CANCELLED : participant cancels [event not started]
    CONFIRMED --> CANCELLED : participant cancels [event not started, not checked in]

    state CONFIRMED {
        [*] --> NotCheckedIn
        NotCheckedIn --> CheckedIn : ticket scanned
        CheckedIn --> CheckedIn : scanned again / ALREADY_USED
    }

    REJECTED --> [*]
    CANCELLED --> [*]
```

## 6.3 Seat (theatre seat map)

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> HELD : participant holds seat
    HELD --> AVAILABLE : released / 10 min passed (clean-up every 30 s)
    HELD --> BOOKED : participant books
    BOOKED --> AVAILABLE : booking cancelled or rejected (clean-up)
```
