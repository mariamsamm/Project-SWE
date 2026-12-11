# 2. Use Case Model

## 2.1 Actors

| Actor | Type (lecture) | Who / what |
|---|---|---|
| Visitor | User of the system | anyone on the website who is not logged in |
| Participant | User of the system | signed-up user who books tickets |
| Organizer | User of the system | creates and runs events (account promoted by the admin) |
| Admin | User of the system | reviews events and manages accounts |
| Usher | User of the system | scans tickets at the door of the events assigned to them |
| Email service | Other system | Brevo API / Gmail SMTP: delivers e-tickets |
| Time | Time | every 30 seconds the system frees seats whose 10-minute hold ran out |

Actor generalization: **Participant, Organizer, Admin and Usher are all Registered users**, so they all inherit *Log in*, *Edit profile*, *View notifications* and *View my history*.

```mermaid
flowchart BT
    RU["Registered user"]
    P["Participant"] --> RU
    O["Organizer"] --> RU
    A["Admin"] --> RU
    U["Usher"] --> RU
```

> The Mermaid diagrams below are quick previews that GitHub draws by itself. The full UML version
> (stick-figure actors inside a system boundary) is in `drawio/02-use-case.drawio`.

## 2.2 Use case diagram: Visitor & Participant

```mermaid
flowchart LR
    V["🧍 Visitor"]
    P["🧍 Participant"]
    UC1([Browse & search events])
    UC2([View event details])
    UC3([View organizer page])
    UC4([Sign up])
    UC6([Check ticket by QR])
    UC7([Log in])
    UC8([Book tickets])
    UC11([Cancel booking])
    UC12([View my tickets])
    UC13([Download e-ticket / add to calendar])
    UC14([Rate event & organizer])
    UC15([Give website feedback])
    UC16([Follow organizer / mark interest])
    UC9([Pick seats on seat map])
    UC10([View 3D arena])
    UC17([Release expired seat holds])
    EM["🖥️ Email service"]
    T["⏰ Time"]
    V --- UC1 & UC2 & UC3 & UC4 & UC6
    P --- UC7 & UC8 & UC11 & UC12 & UC13 & UC14 & UC15 & UC16
    UC8 -. "«include»" .-> UC7
    UC9 -. "«extend»" .-> UC8
    UC10 -. "«extend»" .-> UC2
    UC8 --- EM
    UC17 --- T
```

## 2.3 Use case diagram: Organizer

```mermaid
flowchart LR
    O["🧍 Organizer"]
    O1([Create event])
    O4([Edit event])
    O5([Submit event for review])
    O6([Delete event])
    O7([View registrations])
    O9([Check in ticket])
    O10([Assign ushers to event])
    O11([View dashboard stats])
    O12([View event feedback])
    O2([Design theatre seat map])
    O3([Draw standing arena map])
    O8([Approve / reject booking])
    EM["🖥️ Email service"]
    O --- O1 & O4 & O5 & O6 & O7 & O9 & O10 & O11 & O12
    O2 -. "«extend»" .-> O1
    O3 -. "«extend»" .-> O1
    O8 -. "«extend»" .-> O7
    O8 --- EM
```

## 2.4 Use case diagram: Admin & Usher

```mermaid
flowchart LR
    A["🧍 Admin"]
    U["🧍 Usher"]
    A1([Review event request])
    A5([Unpublish event])
    A6([Manage users: activate / deactivate])
    A7([Promote user to organizer])
    A8([Create / promote usher])
    A9([View reports])
    A10([View user activity history])
    A2([Approve & publish event])
    A3([Reject event])
    A4([Request revision])
    U1([Scan ticket QR])
    U2([View check-in stats])
    A --- A1 & A5 & A6 & A7 & A8 & A9 & A10
    U --- U1 & U2
    A2 -. "«extend»" .-> A1
    A3 -. "«extend»" .-> A1
    A4 -. "«extend»" .-> A1
```

## 2.5 Use case descriptions (tabular, lecture format)

### UC: Sign up
| | |
|---|---|
| **Actors** | Visitor |
| **Description** | A visitor creates a PARTICIPANT account and is logged in straight away. |
| **Data** | Full name, email, phone (optional), date of birth, password, confirm password |
| **Stimulus** | Visitor submits the sign-up form |
| **Response** | Account saved with a BCrypt password hash; the user is logged in and sent back to the page they were on |
| **Comments** | Email must be unique. Password: 8+ characters with upper case, lower case, number and symbol, no spaces. Date of birth is used for event age limits. |

### UC: Log in
| | |
|---|---|
| **Actors** | Participant, Organizer, Admin, Usher |
| **Description** | A registered user logs in with email and password and is sent to the page of their role. |
| **Data** | Email, password |
| **Stimulus** | User clicks "Log in" |
| **Response** | The user's id and role; the app opens the homepage, organizer dashboard, admin dashboard or usher dashboard |
| **Comments** | Wrong email or password gives the same message. Deactivated → refused. Password checked with BCrypt. |

### UC: Create event & submit for review
| | |
|---|---|
| **Actors** | Organizer |
| **Description** | The organizer creates an event (saved as DRAFT), optionally adds a seat map or arena map, then sends it to the admin. |
| **Data** | Name, category, dates, registration deadline, venue, about, facilities, ticket types (name, price, capacity, optional sale dates / max per order), approval mode |
| **Stimulus** | Organizer saves the Create Event form, then clicks "Submit" |
| **Response** | Event status DRAFT → PENDING_REVIEW; every admin gets a notification |
| **Comments** | Start must be in the future, end after start, deadline before start. Ticket names must be unique. Capacity = sum of ticket capacities. Only DRAFT / REVISION_REQUIRED events can be edited. |

### UC: Review event request
| | |
|---|---|
| **Actors** | Admin |
| **Description** | The admin approves, rejects or sends back an event that is waiting for review. |
| **Data** | Event, decision, feedback / reason |
| **Stimulus** | Admin clicks Approve, Reject or Request revision |
| **Response** | PUBLISHED (shown on the homepage, followers notified), REJECTED, or REVISION_REQUIRED; the organizer is notified; the review is saved |
| **Comments** | Only PENDING_REVIEW events can be reviewed. A reason is required for reject and revision. |

### UC: Book tickets
| | |
|---|---|
| **Actors** | Participant, Email service |
| **Description** | A participant chooses ticket quantities for a published event and books them. |
| **Data** | Event, ticket types and quantities |
| **Stimulus** | Participant clicks "Book" |
| **Response** | AUTOMATIC event: booking CONFIRMED with a ticket code, PDF e-ticket + calendar file emailed. MANUAL event: booking PENDING, organizer notified. |
| **Comments** | 1–10 tickets per type; one active booking per event; refused if sold out, paused, outside the sale dates or after the deadline. |

### UC: Pick seats on seat map
| | |
|---|---|
| **Actors** | Participant, Time |
| **Description** | For events with a theatre seat map, the participant holds seats and then books them. |
| **Data** | Event, chosen seat ids |
| **Stimulus** | Participant selects seats, then clicks "Book" |
| **Response** | Seats HELD for 10 minutes, then BOOKED and linked to the new booking |
| **Comments** | If someone else took a seat first → "seat was just taken". If 10 minutes pass, the Time actor frees the seats (clean-up every 30 s). |

### UC: Approve / reject booking
| | |
|---|---|
| **Actors** | Organizer, Email service |
| **Description** | For MANUAL events, the organizer decides on each pending booking. |
| **Data** | Booking, optional rejection reason |
| **Stimulus** | Organizer clicks Approve or Reject on the Manage Event page |
| **Response** | CONFIRMED (participant notified + e-ticket emailed) or REJECTED (participant notified with the reason) |
| **Comments** | Only PENDING bookings of the organizer's own events can be decided. |

### UC: Scan ticket QR (check-in)
| | |
|---|---|
| **Actors** | Usher (or Organizer) |
| **Description** | At the door the usher scans the ticket's QR code to let the attendee in. |
| **Data** | QR text (link or ticket code), event |
| **Stimulus** | Usher scans a QR code with the phone camera |
| **Response** | VALID (checked in), ALREADY_USED, INVALID, WRONG_EVENT, CANCELLED or NOT_CONFIRMED with a message |
| **Comments** | Usher must be assigned to the event. Two ushers scanning the same ticket at once: only one succeeds. |

### UC: Rate event & organizer
| | |
|---|---|
| **Actors** | Participant |
| **Description** | After attending, the participant rates the event and the organizer and can add comments. |
| **Data** | Event rating, organizer rating (1–5), comments |
| **Stimulus** | Participant submits the feedback form |
| **Response** | Feedback saved; averages shown on the event / organizer pages |
| **Comments** | Needs a CONFIRMED ticket that was checked in, or the event has ended. One feedback per event; it can be edited or deleted later. |

### UC: Release expired seat holds
| | |
|---|---|
| **Actors** | Time |
| **Description** | The system frees seats whose 10-minute hold ran out or whose booking was cancelled / rejected. |
| **Data** | Seats with status HELD and held-until in the past |
| **Stimulus** | Timer, every 30 seconds |
| **Response** | Seats return to AVAILABLE |
| **Comments** | Runs in the background (@Scheduled). |
