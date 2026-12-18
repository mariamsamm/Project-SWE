# Sprint 4 – Quality & delivery: testing, CI, documentation & deployment (16 Dec – 22 Dec 2026)
**Milestone:** M4 · **Length:** 7 days · ends with the **Phase 2 discussion on Tuesday 22/12** · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

> 🚧 **Sprint in progress.** The review is filled in after the Phase 2 discussion (22/12).
>
> **Why this sprint is short:** it holds only the remaining Phase 2 requirements (tests, CI, documentation, deployment), and it ends on the date of the Phase 2 discussion.

## 1. Assess

- The Phase 2 features were finished in Sprint 3.
- Still missing from the Phase 2 requirements: a test suite, a CI/CD pipeline with GitHub Actions, updated design diagrams,
  the SRS, an updated README with the live link, the Scrum documentation, and a live deployment using the GitHub Student Developer Pack.

## 2. Select – Sprint planning (16/12/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 2 requirement list from the course doctor / TA

**Sprint goal:** Meet the remaining Phase 2 requirements: tests, CI/CD, diagrams, SRS, README, Scrum documentation and deployment.

### Sprint backlog
| Task | Owner | Status |
|---|---|---|
| Backend unit tests (each member tests their own part) | Ahmed, Mariam E., Abdelrahman | ✅ PR #176, #177 |
| Frontend unit + component tests | Layla, Mariam S. | ✅ PR #179, #180 |
| Backend component tests (controllers) | Ahmed | In progress |
| Frontend component tests (TicketBooking, EventUshersTab) | Mariam S. | In progress |
| CI pipeline: Backend CI + Frontend CI (GitHub Actions) | Layla | ✅ PR #183 |
| Fix the lint warnings found by CI | Layla | ✅ PR #185 |
| Update the design diagrams (CI pipeline, remove draw.io and email) | Layla | ✅ PR #187, #189 |
| Scrum documentation in the lecture's format | Layla, Mariam S. | ✅ PR #194 |
| README: overview, live link, setup | Layla | In progress |
| SRS | Whole team (see the SRS work division) | In progress |
| Move hosting to the GitHub Student Developer Pack + CD (deploy step) | Mariam S. | To do |
| System, release and user testing | Whole team | To do |

### Decisions recorded by the Scrum master
| Date | Decision |
|---|---|
| 16/12 | Each member writes the tests for their own part; the CI pipeline runs them on every push and pull request |
| 18/12 | Diagrams updated: email removed everywhere, CI pipeline added |

## 3. Develop – Scrum Meetings

Daily updates were posted in the team chat (WhatsApp), answering the lecture's three questions.
The tables summarize them every 2–3 days; the progress column matches each member's commits on GitHub.

### 18/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Added the test library to pom.xml; Event life cycle, TicketCategory, EventMapper and EventService unit tests; started the controller component tests | The first component test file was created with the wrong name (`EventController.java`) and had to be renamed | Finish the controller component tests (AuthController left) through a PR |
| Mariam E. | Registration, RegistrationService, TicketScanService and FeedbackService unit tests | None | Help with system testing |
| Abdelrahman | Validator, AuthService and AdminService unit tests | None | Help with system testing |
| Mariam S. | Admin review, organizer rules, manage event, seat editor and ReasonModal frontend tests | Her tests needed the shared test setup (`setup.js`, `helpers.js`) first, so her PR waited until Layla's PR #179 was merged | Frontend component tests (TicketBooking, EventUshersTab); move hosting and add CD |
| Layla | Frontend test setup + 5 test files (PR #179); Backend CI + Frontend CI pipelines (PR #183); fixed the 5 lint warnings that CI found (PR #185); updated the diagrams; Scrum documentation | `npm install` failed on her laptop (network certificate error), so the frontend tests could not run locally; the backend tests could not run outside GitHub either, so CI was their first run (all green); CI warned that its actions used Node 20, so they were updated to Node 24 versions; one CI run failed on a middle commit while the final commit passed | README; system, release and user testing |

### Problems found by testing and CI this sprint
| Problem | How it was found | Fix |
|---|---|---|
| 5 lint warnings in the frontend code (extra re-renders, reading the clock during render) | Frontend CI lint step | Fixed in PR #185, lint now shows 0 warnings |
| GitHub Actions used old Node 20 actions | Warnings in the CI run | Updated to the Node 24 versions of the actions |
| Backend tests had never run before | Maven libraries can't be downloaded on some team laptops | CI runs them on every push; all passed on the first run |
| Diagrams still showed email after email was removed | Checking the diagrams against the code | Email removed from all diagrams (PR #189) |

## 4. Review – Phase 2 discussion (22/12/2026)

**Presented to:** course doctor / TA at the **Phase 2 discussion**

**Done:** ___

**Not done:** ___

### Lessons learned
- **Went well:** ___
- **To improve:** ___
- **Action:** ___
