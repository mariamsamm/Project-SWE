# Phase 1 of Scrum – Outline Planning & Architectural Design (28 Oct – 31 Oct 2026)

Scrum has three phases (Chapter 3): **outline planning and architectural design → sprint cycles → project closure**.
This file is the first phase: the general objectives of the project and the software architecture.

## 1. General objectives

EventHub is an online event ticketing platform (concerts, matches, shows, talks):

- **Visitors** browse and search published events.
- **Participants** book tickets, get a ticket with a QR code, and rate events they attended.
- **Organizers** create events, choose the ticket types, and approve bookings for manual-approval events.
- **Admins** review events before they are published and manage user accounts.
- **Ushers** scan tickets at the door (added in Sprint 4).

## 2. Architecture (decided at the start)

| Part | Choice |
|---|---|
| Style | 3-tier client–server; layered backend (Controller → Service → Repository) |
| Frontend | React + Vite |
| Backend | Java (moved to Spring Boot in Sprint 2) |
| Database | MySQL |
| Code and backlog | GitHub repository `mariamsamm/Project-SWE`, GitHub Issues, Milestones M1–M4 |

The full architecture diagrams are in [`docs/diagrams/01-context-and-architecture.md`](../diagrams/01-context-and-architecture.md).

## 3. Team and Scrum roles

| Member | GitHub | Role |
|---|---|---|
| Mariam Samir | @mariamsamm | **Scrum master** + team leader (product owner) · Front end 1: admin & organizer pages |
| Ahmed Khaled | @AhmdKhaledd | Backend: events and organizers |
| Mariam El Masry | @mariamelmasry88 | Backend: registration, tickets, check-in |
| Abdelrahman | @abbdelrahman51 | Backend: users, admin, notifications |
| Layla Shaheen | @LaylaShaheen | Front end 2: public and participant pages |

**Scrum master (Mariam Samir):** arranges the Scrum Meetings, tracks the backlog on GitHub, records decisions,
measures progress against the backlog, and communicates with the course doctor / TA.

**Customer / stakeholders:** the course doctor and TA. Their Phase 1 and Phase 2 requirement lists are the
customer's requirements; the team leader represents them as product owner when the sprint features are selected.

## 4. Product backlog

The **product backlog** is the list of all work on the project. It lives in
[GitHub Issues](https://github.com/mariamsamm/Project-SWE/issues). Each sprint selects issues from it into a
**sprint backlog**, grouped by milestone (M1 = Sprint 1 … M4 = Sprint 4).

## 5. How we run Scrum

| Lecture rule | How our team does it |
|---|---|
| Sprints are fixed length, normally 2–4 weeks | Sprints of about 2–3 weeks, each ending at a course milestone (Phase 1 discussion, end of the Phase 2 features, Phase 2 discussion) |
| Each sprint: Assess → Select → Develop → Review | Every sprint file has these four sections |
| Short daily meetings: progress, problems, plan | Daily updates in the team chat (WhatsApp), not face to face, because we are students with different timetables. The sprint files summarize them every 2–3 days |
| Work is reviewed and presented to stakeholders | Presented to the course doctor / TA at the end of the sprint |
| Project closure: documentation + lessons learned | [`05-project-closure.md`](05-project-closure.md) |

## Sprint overview

| Sprint | Dates | Length | Milestone | Goal |
|---|---|---|---|---|
| [Sprint 1](sprint-1.md) | 31 Oct – 17 Nov | 18 days | M1 | Core models and first pages |
| [Sprint 2](sprint-2.md) | 18 Nov – 3 Dec | 16 days | M2 | Spring Boot backend, connect frontend, deploy · ends with the **Phase 1 discussion** |
| [Sprint 3](sprint-3.md) | 4 Dec – 15 Dec | 12 days | M3 + M4 features | Phase 2 features: redesign, seat maps, feedback, ushers, e-tickets |
| [Sprint 4](sprint-4.md) | 16 Dec – 22 Dec | 7 days | M4 | Tests, CI/CD, diagrams, SRS, README, deployment · ends with the **Phase 2 discussion** |
