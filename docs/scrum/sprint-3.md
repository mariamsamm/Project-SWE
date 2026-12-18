# Sprint 3 – Phase 1 finish: redesign, seat map & feedback (2 Dec – 7 Dec 2026)
**Milestone:** M3 · **Length:** 6 days · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

> **Why this sprint is shorter than 2 weeks:** it was the last week before the **Phase 1 deadline**, so the
> sprint was set to end on that date. After Phase 1 the team met to decide which features and process changes
> to add for Phase 2; that decision opened Sprint 4.

## 1. Assess

- Carried over from Sprint 2: #43 EventOrganizer, #45 EventStatus, #69 Signup, #70 My Registrations, #71 My Ticket, #86–#90 organizer backend updates
- The website was live with real data, but looked like a student project.
- The team decided to enter the project in the **UGRF** competition, so new features were added to the product backlog.

## 2. Select – Sprint planning (02/12/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 1 requirement list + UGRF competition ideas

**Sprint goal:** Redesign the website (dark, TickPick-style), add the theatre seat map and start the new features for Phase 2 and UGRF.

### New features added to the product backlog
| # | Feature | Owner |
|---|---|---|
| 1 | User history | Abdelrahman (Boudy) |
| 2 | Public organizer page | Ahmed |
| 3 | Feedback | Mariam E. (Masry) |
| 5 | Usher dashboard / QR scanner | Mariam E. (Masry) |
| 6 | Email authentication | Ahmed (backend), Layla (code screen + Brevo sending fix) |
| – | UI redesign (dark theme, sidebar, event grid, light mode) | Layla |
| – | 3D theatre seat map frontend + seat layout editor | Layla |
| – | Feedback & history pages on the frontend | Mariam S. |

### Sprint backlog (selected from the product backlog, M3)
| Issue | Task | Owner |
|---|---|---|
| #102 | Feedback feature | Mariam E. |
| #104 | Seatmap feature backend | Mariam E. |
| #105 | Seat-Map Theatre Frontend | Layla |
| – | Seat layout editor with walkways and 3D preview | Layla |
| #106 | Feedback frontend (PR #121) | Mariam S. |
| #116 | Add user history feature that records and shows user actions | Abdelrahman |
| – | Email verification backend (entity, service, sending) | Ahmed |
| – | Organizer name on events + public organizer profile backend | Ahmed |
| #111 | UI cleanup | Layla |
| #114 | UI polish: login pop-up layout, price format and mobile navbar | Layla |
| #117 | Email verification: fix sending on Railway and missing database column | Layla |
| #118 | Email verification: code screen for sign up and login | Layla |
| #122 | Standing arena map with 3D view | Layla |

## 3. Develop – Scrum Meetings

Daily updates were posted in the team chat (WhatsApp), answering the lecture's three questions.
The tables summarize them every 2–3 days; the progress column matches each member's commits on GitHub.
On 06/12 the team also held a meeting about the feature status and the UGRF plan.

### 03/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Email sending service + verification entity |
| Mariam E. | No new commits | None | Seat map backend (Seat, SeatRow, SeatMap) |
| Abdelrahman | No new commits | None | User history table and DTOs |
| Mariam S. | No new commits | Waiting for the feedback and history APIs | Feedback and user history pages |
| Layla | No new commits | None | Dark theme, category sidebar, event grid |

### 05/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Email sending service + verification entity |
| Mariam E. | Seat map backend: Seat, SeatRow, SeatMap, SeatStatus, repositories, seat map controllers and DTOs | None | Feedback repository and DTOs |
| Abdelrahman | No new commits | None | User history table and DTOs |
| Mariam S. | No new commits | Waiting for the feedback and history APIs | Feedback pages |
| Layla | Dark theme, glass buttons, light mode, category sidebar, event grid card, hero search; 3D theatre scene, seat picker, seat layout editor with walkways | None | UI polish, email code screen |

### Team meeting 06/12 – feature status & UGRF plan
| # | Feature | Owner | Status |
|---|---|---|---|
| 1 | User history | Abdelrahman (Boudy) | ✅ Done |
| 2 | Public organizer page | Ahmed | Backend done (06/12), frontend left |
| 3 | Feedback | Mariam E. (Masry) | ✅ Done |
| 5 | Usher dashboard / QR scanner | Mariam E. (Masry) | In progress |
| 6 | Email authentication | Ahmed (backend), Layla (code screen + Brevo sending fix) | In progress |
| 7 | Dynamic 3D seating option (UGRF) | Mariam E. (backend), Layla (frontend) | 1/3 (theatre done; arena and stadium left) |
| 8 | Seat hold timer – 10 min (UGRF) | Mariam E. | ✅ Done |
| 9 | Waitlist when a ticket is sold or refunded (UGRF) | Not assigned yet | To do |

### 07/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Email dependencies, email sending service, email verification entity and API; organizer name on events + public organizer profile backend | None | Sprint review |
| Mariam E. | Feedback: repository, request/response DTOs, RatingLevel, FEEDBACK.md | None | Usher dashboard backend |
| Abdelrahman | User history: entity, table, filter that records every action, service, endpoints | None | E-ticket (PDF, QR, calendar) |
| Mariam S. | Feedback pages: star rating, Rate Your Experience form, My feedback, feedback summary; Feedback tabs in the navbar, admin sidebar and Manage event | None | Activity and profile pages |
| Layla | UI polish (login pop-up, price format, mobile navbar, new hero title); 6-digit email code screen; Brevo email sending | Railway blocks SMTP, so emails were not sent (switched to the Brevo API) | Standing arena map |

## 4. Review (07/12/2026) – Phase 1

**Presented to:** course doctor / TA (Phase 1)

**Done (closed on GitHub by 7 Dec):** #102, #104, #105, #106, #111, #114, #116, #117, #118, #122

**Features finished:** user history, feedback, email verification, theatre 3D seat map, standing arena map, seat hold timer, new dark UI

**Not done → back to the product backlog for Sprint 4:** public organizer page (frontend), user history page (#124), ticket options (#126, #132), arena editing tools (#127), usher dashboard (#103, #107), arena backend, waitlist

### Lessons learned
- **Went well:** many features finished in one week; the new design made the site look like a real ticketing platform.
- **To improve:** big features (seat map, arena) needed backend and frontend at the same time, so some work waited on others.
- **Action:** agree on API request/response shapes (DTOs) before starting a feature; assign an owner for the waitlist.
