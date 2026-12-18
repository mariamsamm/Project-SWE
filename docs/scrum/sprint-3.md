# Sprint 3 – Phase 2 features: redesign, seat maps, feedback, ushers & e-tickets (4 Dec – 15 Dec 2026)
**Milestones:** M3 + M4 (feature issues) · **Length:** 12 days · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

## 1. Assess (after the Phase 1 discussion)

- Carried over from Sprint 2: #43 EventOrganizer, #45 EventStatus, #69 Signup, #70 My Registrations, #71 My Ticket, #86–#90 organizer backend updates
- At Phase 1 the website was live with real data, but it looked like a student project and had only the basic flows.
- Phase 2 requires each student to build at least 2 features on their own branches. The team also decided to enter the project in the **UGRF** competition.
- After the Phase 1 discussion the team met to choose the new features and the process for Phase 2.

## 2. Select – Sprint planning (04/12/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 2 requirement list from the course doctor / TA + UGRF competition ideas

**Sprint goal:** Redesign the website (dark, TickPick-style) and build the Phase 2 features: seat maps, feedback, user history, ushers, e-tickets.

### Features added to the product backlog
| # | Feature | Owner |
|---|---|---|
| 1 | User history | Abdelrahman (Boudy) |
| 2 | Public organizer page | Ahmed |
| 3 | Feedback | Mariam E. (backend), Mariam S. (frontend) |
| 5 | Usher dashboard / QR scanner | Mariam E. (backend), Layla (frontend) |
| 6 | Email authentication | Ahmed (backend), Layla (code screen + Brevo sending fix) |
| 7 | Dynamic 3D seating: theatre + standing arena (UGRF) | Mariam E. (backend), Layla (frontend) |
| 8 | Seat hold timer – 10 min (UGRF) | Mariam E. |
| 9 | Waitlist when a ticket is sold or refunded (UGRF) | Not assigned |
| – | UI redesign (dark theme, sidebar, event grid, light mode) | Layla |
| – | E-ticket: PDF, QR code, calendar links | Abdelrahman |
| – | Profile page, activity, footer, sidebar | Mariam S. |
| – | Rate attended events | Layla |

### Sprint backlog (selected from the product backlog)
Statuses are updated by the Scrum master.

| Issue / PR | Task | Owner | Status |
|---|---|---|---|
| #102 | Feedback feature | Mariam E. | ✅ Closed |
| #104 | Seatmap feature backend | Mariam E. | ✅ Closed |
| #105 | Seat-Map Theatre Frontend | Layla | ✅ Closed |
| #106 | Feedback frontend (PR #121) | Mariam S. | ✅ Closed |
| #116 | User history: record and show user actions | Abdelrahman | ✅ Closed |
| #111 | UI cleanup | Layla | ✅ Closed |
| #114 | UI polish: login pop-up layout, price format and mobile navbar | Layla | ✅ Closed |
| #117 | Email verification: fix sending on Railway and missing database column | Layla | ✅ Closed |
| #118 | Email verification: code screen for sign up and login | Layla | ✅ Closed |
| #122 | Standing arena map with 3D view | Layla | ✅ Closed |
| #153 | Arena backend | Mariam E. | ✅ Closed |
| #154 | Arena frontend | Mariam E. | ✅ Closed |
| #103 | Usher dashboard feature | Mariam E. | ✅ Closed |
| #107 | Usher frontend | Mariam E. / Layla | Open |
| #157 | E-ticket with PDF, calendar links (and email) | Abdelrahman | ✅ Closed |
| #151 | Backend: list attended events and allow rating them by date | Layla | ✅ Closed |
| #134 | Footer | Mariam S. | ✅ Closed |
| #136 | Working QR code | Mariam S. | ✅ Closed |
| #138 | New feature in side-bar | Mariam S. | ✅ Closed |
| #149 | Move Activity into the profile page and improve selected-seat style | Mariam S. | ✅ Closed |
| #140 | Fix pictures | Mariam S. | Open |
| #143 | User profile | Mariam S. | Open |
| #145 | Update User Profile | Mariam S. | Open |
| #43, #45, #86–#90 | Organizer backend (EventOrganizer, EventStatus, models, DTOs, service, controllers, config) | Ahmed | Open |
| #69, #70, #71 | Signup, My Registrations, My Ticket | Layla | Open |
| – | Email verification backend; organizer name on events + public organizer profile backend | Ahmed | Done |
| PR #170 | E-ticket buttons: PDF, add to calendar | Layla | ✅ Merged |
| PR #172 | Remove email verification (sign up logs in directly) | Layla | ✅ Merged |
| PR #174 | Design diagrams | Layla | ✅ Merged |
| PR #175 | Search results: solid background, no green focus border | Layla | ✅ Merged |

### Decisions recorded by the Scrum master
| Date | Decision |
|---|---|
| 06/12 | Feature owners and UGRF plan confirmed (team meeting below) |
| 11/12 | **Remove email verification.** Sign up logs the user in directly. |
| 12/12 | **Remove the "Email me my ticket" button.** The e-ticket is shown on the My ticket page (QR, PDF download, add to calendar). |
| 12/12 | Design diagrams are delivered in SRS format, after the features are final. |

## 3. Develop – Scrum Meetings

Daily updates were posted in the team chat (WhatsApp), answering the lecture's three questions.
The tables summarize them every 2–3 days; the progress column matches each member's commits on GitHub.
On 06/12 the team also held a meeting about the feature status and the UGRF plan.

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
| Ahmed | Email dependencies, email sending service, email verification entity and API; organizer name on events + public organizer profile backend | None | Public organizer page |
| Mariam E. | Feedback: repository, request/response DTOs, RatingLevel, FEEDBACK.md | None | Arena backend |
| Abdelrahman | User history: entity, table, filter that records every action, service, endpoints | None | E-ticket (PDF, QR, calendar) |
| Mariam S. | Feedback pages: star rating, Rate Your Experience form, My feedback, feedback summary; Feedback tabs in the navbar, admin sidebar and Manage event | None | Activity and profile pages |
| Layla | UI polish (login pop-up, price format, mobile navbar, new hero title); 6-digit email code screen; Brevo email sending | Railway blocks SMTP, so emails were not sent (switched to the Brevo API) | Standing arena map |

### 09/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Public organizer page |
| Mariam E. | Arena backend: ArenaMap, arena_layouts table, ArenaMapService and controller | None | Usher dashboard backend |
| Abdelrahman | No new commits | None | QR code library, e-ticket PDF |
| Mariam S. | Activity log (admin + organizer), HistoryList timeline, My profile page, Interested and Follow buttons | None | Footer, QR page, fix pictures |
| Layla | 3D arena in the theatre style, drag-to-resize arena editor; attended events + quick rating (rating allowed once the event date has passed) | None | Usher frontend |

### 11/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Public organizer page |
| Mariam E. | Usher backend: EventUsher, scan outcomes, check-in dashboard service, usher management and dashboard controllers; removed email verification from the backend | None | Remove email from the e-ticket page |
| Abdelrahman | QR code library (ZXing), timezone and currency settings; e-ticket: PDF writer, QR service, calendar links | None | Finish the e-ticket |
| Mariam S. | Sprint documentation | None | Update the sprint documents |
| Layla | No new commits | None | Usher pages, e-ticket buttons, design diagrams |

### 13/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Personal notes |
| Mariam E. | Removed the "Email me my ticket" button | None | Sprint review |
| Abdelrahman | No new commits | None | Sprint review |
| Mariam S. | Revised the sprint documents and the feature status | None | Sprint review |
| Layla | Usher pages (My events, ticket scanner, admin Ushers page, Ushers tab); e-ticket buttons; removed email verification from the frontend; design diagrams | None | Search results fix |

## 4. Review (15/12/2026)

**Presented to:** course doctor / TA (shown at the Phase 2 discussion)

**Features finished:** UI redesign (dark + light theme), 3D theatre seat map, standing arena map, seat hold timer,
feedback, user history, profile + activity, ushers (backend + frontend), e-tickets (PDF, QR, calendar), rating attended events

**Removed:** email verification and e-ticket emails (decisions 11/12 and 12/12)

**Not done → back to the product backlog for Sprint 4:** public organizer page (frontend), waitlist, open issues in the backlog above

### Lessons learned
- **Went well:** many features finished in under two weeks; the new design made the site look like a real ticketing platform.
- **To improve:** big features (seat map, arena, ushers) needed backend and frontend at the same time, so some work waited on others; email added work and was then removed.
- **Action:** agree on API request/response shapes (DTOs) before starting a feature; check hosting limits before adding a feature that depends on them; assign an owner for the waitlist.
