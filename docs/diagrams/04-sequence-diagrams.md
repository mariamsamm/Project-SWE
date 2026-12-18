# 4. Sequence Diagrams

Each diagram shows the objects (top), their lifelines, and the messages between them in time order.
Names match the real classes in the code.

## 4.1 Sign up

```mermaid
sequenceDiagram
    actor V as Visitor
    participant UI as SignupPage (React)
    participant AC as AuthController
    participant AS as AuthService
    participant DB as UserRepository / DB

    V->>UI: fill form + click "Sign up"
    UI->>UI: validateSignup()
    UI->>AC: POST /api/auth/signup
    AC->>AS: register(request)
    AS->>AS: check name, email, phone, birth date, password
    AS->>DB: findByEmailIgnoreCase(email)
    alt email already used
        AC-->>UI: 409 "This email is already registered."
        UI-->>V: show error under Email
    else new email
        AS->>DB: save(user, BCrypt hash, role = PARTICIPANT)
        AC-->>UI: 201 user (id, role)
        UI->>UI: save session (sessionStorage)
        UI-->>V: logged in → back to the page they were on
    end
```

## 4.2 Log in

```mermaid
sequenceDiagram
    actor U as User
    participant UI as LoginForm (React)
    participant AC as AuthController
    participant AS as AuthService
    participant DB as UserRepository / DB

    U->>UI: email + password, click "Log in"
    UI->>AC: POST /api/auth/login
    AC->>AS: login(request)
    AS->>DB: findByEmailIgnoreCase(email)
    alt no account or wrong password
        AS-->>AC: UnauthorizedException
        AC-->>UI: 401 "Invalid email or password."
    else account deactivated
        AS-->>AC: ForbiddenException
        AC-->>UI: 403 "This account has been deactivated." 
    else OK
        AS-->>AC: UserResponse (id, role)
        AC-->>UI: 200
        UI->>UI: save session (sessionStorage)
        UI-->>U: open page for the role (home / organizer / admin / usher)
    end
```

## 4.3 Create event, submit, admin approves

```mermaid
sequenceDiagram
    actor O as Organizer
    actor A as Admin
    participant EC as EventController
    participant ES as EventService
    participant AdC as AdminController
    participant AdS as AdminService
    participant DB as EventRepository / DB
    participant NS as NotificationService

    O->>EC: POST /api/organizers/{id}/events
    EC->>ES: create(organizerId, request)
    ES->>ES: check dates, ticket names, category
    ES->>DB: save(event) status = DRAFT
    EC-->>O: 201 event (DRAFT)

    O->>EC: POST /events/{eventId}/submit
    EC->>ES: submit(organizerId, eventId)
    ES->>ES: event.submit() → PENDING_REVIEW
    ES->>DB: save(event)
    ES->>NS: sendToAllAdmins("waiting for review")
    EC-->>O: 200 (PENDING_REVIEW)

    A->>AdC: POST /api/admin/{id}/events/{eventId}/approve
    AdC->>AdS: approveEvent(adminId, eventId, feedback)
    AdS->>DB: findById(eventId)
    AdS->>AdS: must be PENDING_REVIEW
    AdS->>DB: save EventReview(APPROVED)
    AdS->>AdS: event.publish() → PUBLISHED
    AdS->>DB: save(event)
    AdS->>NS: send(organizer, "APPROVED")
    AdS->>NS: notify followers of the organizer
    AdC-->>A: 200 (PUBLISHED)
```

## 4.4 Book tickets (AUTOMATIC event) and get the e-ticket

```mermaid
sequenceDiagram
    actor P as Participant
    participant UI as TicketBooking (React)
    participant RC as ParticipantRegistrationController
    participant RS as RegistrationService
    participant SS as SeatService
    participant TCG as TicketCodeGenerator
    participant DB as RegistrationRepository / DB
    participant L as TicketConfirmedListener
    participant EM as Email service

    P->>UI: choose quantities, click "Book"
    UI->>UI: 1–10 tickets? logged in?
    UI->>RC: POST /api/participants/{id}/registrations
    RC->>RS: register(userId, eventId, items)
    RS->>RS: event PUBLISHED and before deadline?
    RS->>DB: already has a booking for this event?
    RS->>SS: reservedByCategory(eventId)
    SS-->>RS: tickets already taken per type
    loop each ticket type chosen
        RS->>RS: on sale? max per order? enough left?
    end
    RS->>TCG: next()
    TCG-->>RS: "EH-3F2A-91C0"
    RS->>RS: reg.confirm() (AUTOMATIC)
    RS->>DB: save(registration)
    RS-)L: publish TicketConfirmedEvent
    RC-->>UI: 201 booking (CONFIRMED, ticket code)
    UI-->>P: open "My ticket" page (ticket code, QR, PDF, add to calendar)
    Note over L,EM: after the transaction commits, in the background (@Async)
    L->>L: build PDF ticket + QR + calendar file
    L-)EM: send e-ticket email
    EM-->>P: email with PDF + .ics
```

## 4.5 Pick seats (hold → book) with the 10-minute timer

```mermaid
sequenceDiagram
    actor P as Participant
    participant UI as SeatPicker (React)
    participant SC as SeatMapController
    participant ST as SeatingService
    participant DB as Seats table
    actor T as Time

    P->>UI: open seat map
    UI->>SC: GET /api/events/{id}/seat-map
    SC-->>UI: seats (AVAILABLE / HELD / BOOKED)
    P->>UI: click seats
    UI->>SC: POST /participants/{id}/seats/hold
    SC->>ST: hold(userId, eventId, seatIds)
    alt all seats still free
        ST->>DB: status = HELD, heldUntil = now + 10 min
        SC-->>UI: seat map + seconds left
        UI-->>P: show countdown
    else a seat was just taken
        SC-->>UI: 409 "seat was just taken"
    end

    alt books in time
        P->>UI: click "Book"
        UI->>SC: POST /participants/{id}/seats/book
        SC->>ST: book(userId, eventId)
        ST->>DB: create booking, seats = BOOKED
        SC-->>UI: 201 booking
    else gives the seats back
        P->>UI: click a held seat again
        UI->>SC: POST /participants/{id}/seats/release
        ST->>DB: seat = AVAILABLE
    else 10 minutes pass
        T->>ST: cleanUpAll() (every 30 s)
        ST->>DB: expired HELD seats → AVAILABLE
    end
```

## 4.6 Usher scans a ticket at the door

```mermaid
sequenceDiagram
    actor U as Usher
    participant UI as UsherEventPage (React + camera)
    participant UC as UsherDashboardController
    participant TS as TicketScanService
    participant DB as RegistrationRepository / DB

    U->>UI: point camera at QR code
    UI->>UC: POST /api/ushers/{id}/events/{eventId}/scan
    UC->>TS: scan(usherId, eventId, qrData)
    TS->>TS: usher assigned to this event?
    TS->>DB: findByTicketCode(code)
    alt no ticket with this code
        UC-->>UI: 404 INVALID
    else ticket of another event
        UC-->>UI: WRONG_EVENT
    else cancelled / not confirmed
        UC-->>UI: CANCELLED / NOT_CONFIRMED
    else already checked in
        UC-->>UI: 409 ALREADY_USED
    else valid
        TS->>DB: markCheckedIn(... WHERE checked_in_at IS NULL)
        UC-->>UI: 200 VALID
    end
    UI-->>U: green / red / orange result + refresh numbers and check-in list
```
