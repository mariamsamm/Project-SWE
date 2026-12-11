# Sprint 3 – Redesign, seat map, feedback & email (Dec 2 – Dec 7)
**Milestone:** M3

## 1. Sprint Planning (date: 02/12/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir, Layla Shaheen

**Sprint goal:** Redesign the website (dark, TickPick-style), add the theatre seat map and start the new features for Phase 2 and the UGRF competition.

### New features added to the backlog
| # | Feature | Owner |
|---|---|---|
| 1 | User history | Abdelrahman (Boudy) |
| 2 | Public organizer page | Ahmed |
| 3 | Feedback | Mariam E. (Masry) |
| 5 | Usher dashboard / QR scanner | Mariam E. (Masry) |
| 6 | Email authentication | Ahmed |
| – | UI redesign (dark theme, sidebar, event grid) | Layla |
| – | Feedback & history pages on the frontend | Mariam S. |

### Sprint backlog (M3 issues)
| Issue | Task | Owner |
|---|---|---|
| #102 | Feedback feature | Mariam E. |
| #104 | Seatmap feature backend | Mariam E. |
| #105 | Seat-Map Theatre Frontend | Mariam E. |
| #106 | Feedback frontend | Mariam E. |
| #116 | Add user history feature that records and shows user actions | Abdelrahman |
| #111 | UI cleanup | Layla |
| #114 | UI polish: login pop-up layout, price format and mobile navbar | Layla |
| #117 | Email verification: fix sending on Railway and missing database column | Layla |
| #118 | Email verification: code screen for sign up and login | Layla |
| #122 | Standing arena map with 3D view | Layla |
| #126 | Let organizers reorder tickets and add optional ticket settings | Layla |
| #127 | Add editing tools to the standing arena map | Layla |
| #124 | User history page | Mariam S. |
| #132 | Ticket option | Mariam S. |

## 2. Daily Stand-ups
| Date | Member | Done | Next | Blockers |
|---|---|---|---|---|
| 04/12 | Ahmed | Organizer backend updates | Email sending service + verification entity | None |
| 04/12 | Mariam E. | Registration on Spring Boot | Seat model, SeatLayout DTO, seat map controller | None |
| 04/12 | Abdelrahman | Admin/user classes on Spring Boot | User history table and DTOs | None |
| 04/12 | Mariam S. | Connected frontend to merged backend | Feedback and user history pages | Waiting for feedback/history APIs |
| 04/12 | Layla | Dark theme, glass buttons, category sidebar, event grid | 3D theatre seat view | None |
| 06/12 | Ahmed | Email dependencies + email sending service | Email verification API; start public organizer page | None |
| 06/12 | Mariam E. | Seat map backend; feedback repository and DTOs (feedback done) | Usher dashboard / QR scanner | None |
| 06/12 | Abdelrahman | User history (done) | Help with e-ticket features | None |
| 06/12 | Mariam S. | Ticket options page | Feedback tabs (navbar, admin, manage event) | None |
| 06/12 | Layla | 3D theatre scene, UI cleanup, new hero title | Email code screen, standing arena map | None |

### Meeting 06/12 – feature status & UGRF plan
| # | Feature | Owner | Status |
|---|---|---|---|
| 1 | User history | Abdelrahman (Boudy) | ✅ Done |
| 2 | Public organizer page | Ahmed | In progress |
| 3 | Feedback | Mariam E. (Masry) | ✅ Done |
| 5 | Usher dashboard / QR scanner | Mariam E. (Masry) | In progress |
| 6 | Email authentication | Ahmed | In progress |
| 7 | Dynamic 3D seating option (UGRF) | Mariam E. (Masri) | 1/3 (theatre done; arena and stadium left) |
| 8 | Seat hold timer – 10 min (UGRF) | Not assigned yet | To do |
| 9 | Waitlist when a ticket is sold or refunded (UGRF) | Not assigned yet | To do |

## 3. Sprint Review (date: 07/12/2026)

**Done (closed on GitHub by Dec 7):** #102, #104, #105, #106, #111, #114, #116, #117, #118, #122, #124, #126, #127, #132

**Features finished:** user history, feedback, email verification, theatre 3D seat map, standing arena map, new dark UI

**Not done → moved to next sprint:** public organizer page, usher dashboard (#103, #107), arena backend, seat hold timer, waitlist

## 4. Retrospective

✅ Went well: Many features finished in one week; the new design made the site look like a real ticketing platform.

❌ To improve: Big features (seat map, arena) needed backend and frontend at the same time, so some work waited on others.

➡️ Action: Agree on API request/response shapes (DTOs) before starting a feature; assign owners for the seat timer and waitlist.
