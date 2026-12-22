# EventHub

**Find it. Pick your seat. Go.**

EventHub is an online ticketing platform for concerts, matches, shows and more.
Buyers find events and book tickets (with a 3D seat map or standing arena view),
organizers create and sell their events, and admins review every event before it goes live.

🔗 **Live site:** https://eventhub-web-a0dzeqcmdycggvhr.denmarkeast-01.azurewebsites.net

Software Engineering course project (Nile University).

---

## Features

### For buyers
- Browse and search events by category
- Event page with ticket types, prices and what's left
- **3D seat map** for theatres: see the stage from your seat before you book
- **3D standing arena** for concerts: see the stage from each ticket area
- Book tickets and get a ticket with a QR code
- My tickets, my history, and rating events after attending
- Sign up and log in with email and password

### For organizers
- Create an event step by step (details, date, venue, tickets, cover, review)
- Ticket types with optional settings: order, description, sale start/end, max per order, pause sales
- **Seat map editor** for theatres
- **Arena editor:** drag the arena, stage and ticket areas with the mouse; round areas, stage shapes,
  venue objects (bar, toilets, exits…), undo/redo, copy/paste, and reuse an arena from a past event
- Dashboard with their events and registrations
- **Check-in:** scan tickets' QR codes at the door

### For admins
- Review events: publish, reject or ask for changes
- Manage users, events, reviews and website feedback
- Activity history of every user

---

## Tech stack

| Part | Built with |
|---|---|
| Frontend | React 19, Vite, three.js (3D views) |
| Backend | Java 17, Spring Boot 3.2 (REST API) |
| Database | MySQL |
| Hosting | Microsoft Azure: App Service (frontend + backend), Azure Database for MySQL |

---

## Project structure

```
Project-SWE/
├── frontend/                  React + Vite website
│   └── src/
│       ├── pages/             one file per page
│       ├── Components/        shared parts (navbar, seat map, arena, 3D views…)
│       └── services/          calls to the backend API
└── the-Final-backend/         Spring Boot backend
    ├── database/
    │   └── eventhub_database.sql   MySQL tables + demo data
    ├── src/main/java/com/eventsapp/
    └── pom.xml
```

---

## Run it on your computer

You need **Node.js 20+**, **Java 17**, **Maven** and **MySQL**.

### 1. Database
Open `the-Final-backend/database/eventhub_database.sql` in MySQL Workbench and click **Execute all** (⚡).
It creates the `eventhub` database with all tables and demo data (running it again resets the data).

### 2. Backend
Set your MySQL password as an environment variable (never write it in a file), then start the API:

```powershell
cd the-Final-backend
$env:DB_PASSWORD="your MySQL password"
mvn spring-boot:run
```

The API runs on http://localhost:8080.

| Setting | What it is | Default |
|---|---|---|
| `DB_URL` | MySQL address | `localhost:3306/eventhub` |
| `DB_USERNAME` / `DB_PASSWORD` | MySQL user and password | `root` / – |

### 3. Frontend
```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The site talks to `http://localhost:8080`;
to use another backend, copy `frontend/.env.example` to `.env.local` and change `VITE_API_URL`.

---

## Tests and CI/CD

```powershell
cd frontend
npm test              # Vitest: unit + component tests

cd ../the-Final-backend
mvn test              # JUnit 5 + Mockito
```

GitHub Actions runs the tests on every push and pull request (CI). A push to `main` is then
deployed to Azure, but only if the tests pass (CD).

## Documentation

- [Design diagrams](docs/diagrams/README.md)
- [Scrum documentation](docs/scrum/README.md)

---

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Admin | layla@eventhub.demo | `Admin123!` |
| Organizer | samir@eventhub.demo | `Organizer123!` |
| Buyer | mariam@eventhub.demo | `Demo1234!` |

---

## Team

| Member | Part |
|---|---|
| [AhmdKhaledd](https://github.com/AhmdKhaledd) | Backend: organizers and events |
| [mariamelmasry88](https://github.com/mariamelmasry88) | Backend: registration, tickets and check-in |
| [abbdelrahman51](https://github.com/abbdelrahman51) | Backend: users, admin, reviews and notifications |
| [mariamsamm](https://github.com/mariamsamm) | Frontend: admin and organizer pages |
| [LaylaShaheen](https://github.com/LaylaShaheen) | Frontend: public and buyer pages |

---

## How we work

- Never commit to `main` directly. Make a branch: `feature/...`, `fix/...` or `chore/...`.
- Open a pull request into `main`, link its issue (`Closes #12`), get it reviewed, then merge.
- Commit messages start with a verb, e.g. `Add rejection reason to review page`.
- Never commit passwords or API keys: use environment variables.
