# 5. Activity Diagrams

Activity diagrams show the steps of a process. ● = start, ◉ = end, ◇ = decision.

## 5.1 Publishing an event (organizer + admin)

```mermaid
flowchart TB
    S((●)) --> A1
    subgraph Organizer
        A1[Fill in event details<br/>and ticket types]
        A2{Seated theatre<br/>or standing arena?}
        A3[Design seat map]
        A4[Draw arena map]
        A5[Save as DRAFT]
        A6[Submit for review]
        A9[Edit the event]
    end
    subgraph Admin
        A7[Read the event request]
        A8{Decision}
    end
    subgraph System
        N1[Notify all admins]
        N2[Publish on homepage<br/>notify organizer + followers]
        N3[Notify organizer<br/>with the reason]
    end

    A1 --> A2
    A2 -- theatre --> A3 --> A5
    A2 -- arena --> A4 --> A5
    A2 -- none --> A5
    A5 --> A6 --> N1 --> A7 --> A8
    A8 -- approve --> N2 --> E1((◉))
    A8 -- reject --> N3 --> E2((◉))
    A8 -- request revision --> N3b[Notify organizer<br/>what to change] --> A9 --> A6
```

## 5.2 Booking tickets

```mermaid
flowchart TB
    S((●)) --> B1[Open event page]
    B1 --> B2{Logged in?}
    B2 -- no --> B3[Log in / sign up] --> B2
    B2 -- yes --> B4{Event has<br/>a seat map?}
    B4 -- yes --> B5[Pick seats<br/>held for 10 min] --> B7
    B4 -- no --> B6[Choose ticket quantities<br/>1–10 per type] --> B7
    B7[Click Book] --> B8{Tickets left, on sale,<br/>before deadline,<br/>no booking yet?}
    B8 -- no --> B9[Show error message] --> B4
    B8 -- yes --> B10[Save booking<br/>with ticket code]
    B10 --> B11{Approval mode}
    B11 -- AUTOMATIC --> B12[CONFIRMED] --> B13[Show e-ticket: QR code,<br/>PDF download, add to calendar] --> E((◉))
    B11 -- MANUAL --> B14[PENDING<br/>notify organizer] --> B15{Organizer decides}
    B15 -- approve --> B12
    B15 -- reject --> B16[REJECTED<br/>notify participant] --> E2((◉))
```

## 5.3 Check-in at the door

```mermaid
flowchart TB
    S((●)) --> C1[Usher scans QR code]
    C1 --> C2{Usher assigned<br/>to this event?}
    C2 -- no --> X1[Refuse: not your event] --> E((◉))
    C2 -- yes --> C3{Ticket code found?}
    C3 -- no --> X2[INVALID] --> E
    C3 -- yes --> C4{Same event?}
    C4 -- no --> X3[WRONG_EVENT] --> E
    C4 -- yes --> C5{Cancelled or<br/>not confirmed?}
    C5 -- yes --> X4[CANCELLED / NOT_CONFIRMED] --> E
    C5 -- no --> C6{Already checked in?}
    C6 -- yes --> X5[ALREADY_USED] --> E
    C6 -- no --> C7[Mark checked in<br/>time + usher] --> C8[VALID: let attendee in] --> E
```
