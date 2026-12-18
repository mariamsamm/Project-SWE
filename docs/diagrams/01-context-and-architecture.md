# 1. Context & Architecture Models

## 1.1 Context model

Shows **EventHub** and the people and outside systems around it (what is inside the system and what is outside).

```mermaid
flowchart LR
    V["Visitor<br/>(not logged in)"]
    P["Participant"]
    O["Organizer"]
    A["Admin"]
    U["Usher"]

    S(["EventHub<br/>Event Ticketing System"])

    EM["Email service<br/>(Brevo API / Gmail SMTP)"]
    CAL["Calendar apps<br/>(Google / Outlook / Apple)"]
    CAM["Phone camera<br/>(QR scanner)"]
    DB[("MySQL database")]

    V -- "browse events, sign up" --> S
    P -- "book tickets, rate events" --> S
    O -- "create events, manage bookings" --> S
    A -- "review events, manage users" --> S
    U -- "scan tickets at the door" --> S

    S -- "PDF e-tickets + calendar files" --> EM
    S -- ".ics files / add-to-calendar links" --> CAL
    CAM -- "ticket code (QR)" --> S
    S <-- "read / write data" --> DB
```

## 1.2 Architecture model (layered, client–server)

The system is a **3-tier client–server** application. The backend itself is **layered**:
Controller → Service → Repository → Database.

```mermaid
flowchart TB
    subgraph Client["Presentation tier: Browser"]
        FE["React + Vite single-page app<br/>pages · components · services (api.js)"]
    end

    subgraph Server["Application tier: Spring Boot (Java 17)"]
        direction TB
        C["Controllers<br/>REST API /api/..."]
        F["UserHistoryFilter<br/>(logs every request)"]
        SV["Services<br/>business rules"]
        R["Repositories<br/>Spring Data JPA + JdbcTemplate"]
        L["Background jobs<br/>@Async e-ticket email · @Scheduled seat-hold clean-up"]
        F --> C --> SV --> R
        SV -. "TicketConfirmedEvent" .-> L
    end

    subgraph Data["Data tier"]
        DB[("MySQL 8<br/>eventhub")]
    end

    EXT["Email service<br/>Brevo / Gmail"]

    FE -- "HTTPS + JSON" --> F
    R --> DB
    L --> EXT
    SV --> EXT
```

### Backend packages (one package per feature)

```mermaid
flowchart LR
    common["common<br/>exceptions · validators"]
    user["user<br/>sign up · log in · profile"]
    organizer["organizer<br/>events · categories · images"]
    admin["admin<br/>event review · users · reports"]
    registration["registration<br/>booking · approval · check-in"]
    ticket["ticket<br/>PDF · QR · calendar · email"]
    seating["seating<br/>theatre seat map · seat hold"]
    arena["arena<br/>standing arena map"]
    usher["usher<br/>assign ushers · scan tickets"]
    feedback["feedback<br/>ratings · comments"]
    profile["profile<br/>public profile · follows · interests"]
    history["history<br/>user activity log"]
    notification["notification"]

    registration --> organizer
    registration --> notification
    registration -. "publishes TicketConfirmedEvent" .-> ticket
    ticket --> registration
    seating --> registration
    seating --> organizer
    arena --> organizer
    usher --> registration
    feedback --> registration
    admin --> organizer
    admin --> notification
    admin --> profile
    profile --> notification
    organizer --> user
    history --> user
    user --> common
```

Arrow = "uses". Every package also uses `common` (only one arrow is drawn to keep it readable).

## 1.4 Development & CI pipeline (GitHub Actions)

Every change goes through a feature branch and a pull request. GitHub Actions builds and tests the
backend and the frontend automatically; a pull request is merged only when both are green.

```mermaid
flowchart LR
    DEV["Developer<br/>feature branch"] -- "git push" --> GH["GitHub<br/>pull request"]
    GH --> BCI["Backend CI<br/>Java 17 · compile · JUnit tests · build jar"]
    GH --> FCI["Frontend CI<br/>Node 22 · lint · Vitest tests · build"]
    BCI --> OK{"All checks<br/>green?"}
    FCI --> OK
    OK -- "yes" --> MAIN["Merge into main"]
    OK -- "no" --> FIX["Fix the code"] --> DEV
```

Each pipeline runs only when its own folder changes (`the-Final-backend/**` or `frontend/**`).
The deployment step (CD) will be added once the team moves to the new hosting.
