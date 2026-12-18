# Sprint 4 – Phase 2: ushers, e-tickets, testing & CI (8 Dec 2026 – Phase 2 discussion)
**Milestone:** M4 · **Length:** about 3 weeks · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

> 🚧 **Sprint in progress.** The review is filled in after the Phase 2 discussion.

## 1. Assess (after Phase 1)

After the Phase 1 discussion the team met to decide what to add for Phase 2.

- Carried over from Sprint 3: public organizer page (frontend), user history page (#124), ticket options (#126, #132), arena editing tools (#127), usher dashboard (#103, #107), arena backend, waitlist
- Phase 2 requirements from the course doctor / TA: each student builds at least 2 features on their own branches; backlog, milestones and Scrum notes in the repository; a test suite; design diagrams; SRS and README; a CI/CD pipeline with GitHub Actions; a live deployment

## 2. Select – Sprint planning (08/12/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 2 requirement list from the course doctor / TA

**Sprint goal:** Finish the remaining features and meet the Phase 2 requirements (tests, CI/CD, README, SRS and diagrams).

### Features for this sprint
| # | Feature | Owner |
|---|---|---|
| 2 | Public organizer page | Ahmed |
| 5 | Usher dashboard / QR scanner | Mariam E. (backend), Layla (frontend) |
| 7 | Dynamic 3D seating option: arena (UGRF) | Mariam E. (backend), Layla (frontend) |
| 9 | Waitlist when a ticket is sold or refunded (UGRF) | Not assigned |
| – | E-ticket: PDF, QR code, calendar links | Abdelrahman |
| – | Profile page, activity, footer, sidebar | Mariam S. |
| – | Rate attended events | Layla |
| – | Test suite | Whole team (each member tests their own part) |
| – | CI pipeline with GitHub Actions | Layla |
| – | Design diagrams | Layla |
| – | SRS | Whole team (see the SRS work division) |
| – | README | Layla |

The seat hold timer (feature 8) was finished in Sprint 3 by Mariam E.

### Sprint backlog (selected from the product backlog, M4)
Statuses are updated by the Scrum master before the review.

| Issue / PR | Task | Owner | Status |
|---|---|---|---|
| #103 | Usher dashboard feature | Mariam E. | ✅ Closed |
| #107 | Usher frontend | Mariam E. / Layla | Open |
| #153 | Arena backend | Mariam E. | ✅ Closed |
| #154 | Arena frontend | Mariam E. | ✅ Closed |
| #157 | Add e-ticket with PDF, calendar links, and email | Abdelrahman | ✅ Closed |
| #151 | Backend: list attended events and allow rating them by date | Layla | ✅ Closed |
| #134 | Footer | Mariam S. | ✅ Closed |
| #136 | Working QR code | Mariam S. | ✅ Closed |
| #138 | New feature in side-bar | Mariam S. | ✅ Closed |
| #149 | Move Activity into the profile page and improve selected-seat style | Mariam S. | ✅ Closed |
| #140 | Fix pictures | Mariam S. | Open |
| #143 | User profile | Mariam S. | Open |
| #145 | Update User Profile | Mariam S. | Open |
| #43 | EventOrganizer | Ahmed | Open |
| #45 | EventStatus | Ahmed | Open |
| #86–#90 | Organizer backend updates (models, DTOs, service, controllers, config) | Ahmed | Open |
| #69 | Signup | Layla | Open |
| #70 | My Registrations | Layla | Open |
| #71 | My Ticket | Layla | Open |
| PR #170 | E-ticket buttons: PDF, add to calendar | Layla | ✅ Merged |
| PR #172 | Remove email verification (sign up logs in directly) | Layla | ✅ Merged |
| PR #174 | Design diagrams | Layla | ✅ Merged |
| PR #176, #177 | Backend unit tests | Ahmed, Mariam E., Abdelrahman | ✅ Merged |
| PR #179, #180 | Frontend unit and component tests | Layla, Mariam S. | ✅ Merged |
| PR #183 | CI pipeline (Backend CI + Frontend CI) | Layla | ✅ Merged |
| PR #185 | Fix lint warnings found by CI | Layla | ✅ Merged |
| PR #187 | Update diagrams (CI pipeline, remove draw.io) | Layla | ✅ Merged |

### Decisions recorded by the Scrum master
| Date | Decision |
|---|---|
| 11/12 | **Remove email verification.** Sign up logs the user in directly. |
| 12/12 | **Remove the "Email me my ticket" button.** The e-ticket is shown on the My ticket page (QR, PDF download, add to calendar). |
| 12/12 | Design diagrams are delivered in SRS format, at the end, after the features are final. |
| 18/12 | Diagrams updated: email removed everywhere, CI pipeline added. |

## 3. Develop – Scrum updates

Daily updates were posted in the team chat (WhatsApp), answering the lecture's three questions.
The tables summarize them every 2–3 days; the progress column matches each member's commits on GitHub.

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
| Mariam S. | Sprint 1–4 documentation | None | Update the sprint documents |
| Layla | No new commits | None | Usher pages, e-ticket buttons, design diagrams |

### 13/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Personal notes, tests |
| Mariam E. | Removed the "Email me my ticket" button | None | Backend tests |
| Abdelrahman | No new commits | None | Backend tests |
| Mariam S. | Revised Sprint 1–3 documents and the feature status | None | Tests |
| Layla | Usher pages (My events, ticket scanner, admin Ushers page, Ushers tab); e-ticket buttons; removed email verification from the frontend; design diagrams | None | Test suite and CI pipeline |

### 15/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Personal contribution notes (Ahmed.md) | None | Event unit tests |
| Mariam E. | No new commits | None | Registration, scan and feedback unit tests |
| Abdelrahman | No new commits | None | Validator, auth and admin unit tests |
| Mariam S. | No new commits | None | Admin and organizer frontend tests |
| Layla | Search results fix (solid background, no green focus border); split the test suite between the 5 members | None | Push frontend test setup, then CI |

### 18/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Test library in pom.xml; Event, TicketCategory, EventMapper and EventService unit tests | None | Backend component tests |
| Mariam E. | Registration, RegistrationService, TicketScanService and FeedbackService unit tests | None | Sprint review |
| Abdelrahman | Validator, AuthService and AdminService unit tests | None | Sprint review |
| Mariam S. | Admin review, organizer rules, manage event, seat editor and ReasonModal tests | None | Frontend component tests; move hosting and add CD |
| Layla | Frontend test setup and tests; Backend CI + Frontend CI pipelines; fixed the 5 lint warnings found by CI; updated diagrams | Backend tests could only run on GitHub (first run in CI, all green) | System, release and user testing; SRS |

## 4. Review (date: ___) – Phase 2

**Presented to:** course doctor / TA (Phase 2 discussion)

**Done:** ___

**Not done:** ___

### Lessons learned
- **Went well:** ___
- **To improve:** ___
- **Action:** ___
