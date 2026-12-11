# 3. Class Diagram (domain model)

The main object classes of EventHub, their key attributes and operations, and how they are associated.
Taken from the entity classes in `the-Final-backend/src/main/java/com/eventsapp/**/model`.

```mermaid
classDiagram
    direction LR

    class User {
        -Long id
        -String fullName
        -String email
        -String passwordHash
        -Role role
        -String phone
        -LocalDate dateOfBirth
        -boolean active
        +getAge() int
    }
    class Organizer {
        -Long userId
        -String organizationName
        -String department
        -String bio
        -Long approvedBy
        -LocalDateTime approvedAt
    }
    class Admin {
        -Long userId
        -String jobTitle
    }
    class Category {
        -Integer id
        -String name
    }
    class Event {
        -Long id
        -String name
        -String about
        -String imagePath
        -LocalDateTime startDateTime
        -LocalDateTime endDateTime
        -LocalDateTime registrationDeadline
        -int capacity
        -ApprovalMode approvalMode
        -EventStatus status
        -String adminFeedback
        -List~String~ facilities
        +isEditable() boolean
        +submit()
        +publish()
        +unpublish()
        +sumTicketCapacity() int
    }
    class Venue {
        <<embedded>>
        -String name
        -String location
        -String imagePath
    }
    class TicketCategory {
        -Long id
        -String name
        -BigDecimal price
        -int capacity
        -int position
        -LocalDateTime saleStart
        -LocalDateTime saleEnd
        -Integer maxPerOrder
        -boolean paused
        +isOnSale(now) boolean
    }
    class Registration {
        -Long id
        -RegistrationStatus status
        -String ticketCode
        -BigDecimal totalAmount
        -LocalDateTime decidedAt
        -LocalDateTime checkedInAt
        +confirm(decidedBy)
        +reject(decidedBy)
        +cancel()
        +checkIn(organizerId)
    }
    class RegistrationItem {
        <<embedded>>
        -Long ticketCategoryId
        -int quantity
        -BigDecimal unitPrice
    }
    class EventReview {
        -Long id
        -Decision decision
        -String feedback
        -LocalDateTime reviewedAt
    }
    class EventUsher {
        -Long id
        -Long assignedBy
        -LocalDateTime assignedAt
    }
    class SeatMap {
        -Long id
        -String layout
        -int rowCount
        -int columnCount
        -List~Integer~ walkwayColumns
    }
    class SeatRow {
        -Long id
        -int rowIndex
        -String label
        -boolean walkway
    }
    class Seat {
        -Long id
        -int columnIndex
        -int seatNumber
        -SeatStatus status
        -Long heldBy
        -LocalDateTime heldUntil
    }
    class ArenaMap {
        -boolean enabled
        -JsonNode layout
    }
    class Feedback {
        -Long feedbackId
        -Integer eventRating
        -Integer organizerRating
        -String eventComment
        -String organizerComment
        -Integer websiteRating
        -Integer bookingEaseRating
        -Integer navigationRating
        -String websiteComment
    }
    class Notification {
        -Long id
        -String message
        -boolean read
        -LocalDateTime createdAt
    }
    class UserHistory {
        -Long id
        -String action
        -String httpMethod
        -String endpoint
        -int statusCode
        -boolean success
        -LocalDateTime createdAt
    }

    %% user side
    User "1" -- "0..1" Organizer : has organizer profile
    User "1" -- "0..1" Admin : has admin profile
    User "*" -- "*" Organizer : follows
    User "*" -- "*" Event : interested in

    %% events
    Organizer "1" -- "*" Event : organizes
    Category "0..1" -- "*" Event : groups
    Event "1" *-- "1" Venue : held at
    Event "1" *-- "1..*" TicketCategory : sells
    Admin "1" -- "*" EventReview : writes
    Event "1" -- "*" EventReview : reviewed by

    %% bookings
    User "1" -- "*" Registration : books
    Event "1" -- "*" Registration : has
    Registration "1" *-- "1..*" RegistrationItem : contains
    RegistrationItem "*" --> "1" TicketCategory : of type

    %% seating
    Event "1" *-- "0..1" SeatMap : theatre layout
    SeatMap "1" *-- "1..*" SeatRow : rows
    SeatRow "1" *-- "*" Seat : seats
    Seat "*" --> "1" TicketCategory : section
    Seat "*" --> "0..1" Registration : booked by
    Event "1" *-- "0..1" ArenaMap : standing layout

    %% ushers, feedback, logs
    Event "1" -- "*" EventUsher
    User "1" -- "*" EventUsher : works as usher
    User "1" -- "*" Feedback : gives
    Event "0..1" -- "*" Feedback : about
    User "1" -- "*" Notification : receives
    User "1" -- "*" UserHistory : activity log
```

## Enumerations

```mermaid
classDiagram
    class Role {
        <<enumeration>>
        PARTICIPANT
        ORGANIZER
        ADMIN
        USHER
    }
    class EventStatus {
        <<enumeration>>
        DRAFT
        PENDING_REVIEW
        REVISION_REQUIRED
        PUBLISHED
        REJECTED
        CANCELLED
    }
    class ApprovalMode {
        <<enumeration>>
        MANUAL
        AUTOMATIC
    }
    class RegistrationStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        REJECTED
        CANCELLED
    }
    class SeatStatus {
        <<enumeration>>
        AVAILABLE
        HELD
        BOOKED
    }
    class Decision {
        <<enumeration>>
        APPROVED
        REJECTED
        REVISION_REQUESTED
    }
```

**How to read it**

| Symbol | Meaning (lecture) | Example |
|---|---|---|
| `──` line | association | Organizer organizes Event |
| `◆──` filled diamond | composition (the part can't exist alone) | Event ◆── TicketCategory |
| `──>` arrow | one-way association | RegistrationItem → TicketCategory |
| `1`, `*`, `0..1`, `1..*` | multiplicity | one Event has 1..* ticket types |
