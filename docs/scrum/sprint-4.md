# Sprint 4 – Quality & delivery: testing, CI, documentation & deployment (16 Dec – 22 Dec 2026)
**Milestone:** M4 · **Length:** 7 days · ends with the **Phase 2 discussion on Tuesday 22/12** · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

> ✅ **Sprint closed on 22/12/2026**, the day of the Phase 2 discussion. Unfinished work is listed in the review.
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
| Backend component tests (controllers) | Ahmed | ✅ #190, #191, #192 |
| Frontend component tests (TicketBooking, EventUshersTab) | Mariam S. | ✅ Branch `test/frontend-component-tests` |
| CI pipeline: Backend CI + Frontend CI (GitHub Actions) | Layla | ✅ PR #183 |
| Fix the lint warnings found by CI | Layla | ✅ PR #185 |
| Update the design diagrams (CI pipeline, remove draw.io and email) | Layla | ✅ PR #187, #189 |
| Scrum documentation in the lecture's format | Layla, Mariam S. | ✅ PR #194 |
| README: overview, live link, setup | Layla | ✅ PR #131, then updated for Azure |
| SRS | Whole team (see the SRS work division) | In progress: sections still being combined |
| Move hosting to Microsoft Azure (Azure for Students) + CD (deploy step) | Mariam S. | ✅ PR #196, #197 |
| System, release and user testing | Whole team | Not done: test cases planned, results not recorded |
| Close the issues left open from Sprint 3 (#107, #140, #143, #145) | Mariam S., Mariam E. | ✅ Closed |

### Decisions recorded by the Scrum master
| Date | Decision |
|---|---|
| 16/12 | Each member writes the tests for their own part; the CI pipeline runs them on every push and pull request |
| 18/12 | Diagrams updated: email removed everywhere, CI pipeline added |
| 20/12 | The whole project is hosted on Microsoft Azure (frontend, backend and MySQL), replacing Vercel and Railway |
| 20/12 | Every push to `main` is deployed automatically, but only if the tests pass |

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

### 20/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Finished the controller component tests: booking (ParticipantRegistrationController) and sign up / log in (AuthController); Backend CI passed | None reported | SRS section; help with system testing |
| Mariam E. | No new commits | None reported | SRS section; help with system testing |
| Abdelrahman | No new commits | None reported | SRS section; help with system testing |
| Mariam S. | Moved the frontend, backend and MySQL database to Azure; Backend CD (PR #196) and Frontend CD (PR #197); new site icon (PR #198) | Azure for Students allows only some regions; the backend first failed to start because the database refused its login ("Access denied") | Frontend component tests; close finished issues; SRS |
| Layla | Scrum documentation in the lecture's format (PR #194); wrote the new README | The README still described the old hosting | Merge the README; SRS diagrams |

### 22/12 – last Scrum Meeting, before the Phase 2 discussion
| Member | Progress since last update | Problems | Plan |
|---|---|---|---|
| Ahmed | No new commits | None reported | Present the events and organizer backend |
| Mariam E. | No new commits | None reported | Present registration, seat map, feedback and ushers backend |
| Abdelrahman | No new commits | None reported | Present users, admin, history and e-tickets backend |
| Mariam S. | Frontend component tests: TicketBooking and EventUshersTab (15 tests); milestone M4 at 100% on GitHub; wrote her SRS part | The SRS still needs the other members' sections | Present the admin and organizer pages, feedback, profile and deployment |
| Layla | Merged the README (PR #131) and corrected it for Azure; completed the Sprint 4 and project closure documents | The merged README still had the Vercel link and the removed email verification | Present the public pages, 3D views, tests, CI and diagrams |

### Problems found by testing and CI this sprint
| Problem | How it was found | Fix |
|---|---|---|
| 5 lint warnings in the frontend code (extra re-renders, reading the clock during render) | Frontend CI lint step | Fixed in PR #185, lint now shows 0 warnings |
| GitHub Actions used old Node 20 actions | Warnings in the CI run | Updated to the Node 24 versions of the actions |
| Backend tests had never run before | Maven libraries can't be downloaded on some team laptops | CI runs them on every push; all passed on the first run |
| Diagrams still showed email after email was removed | Checking the diagrams against the code | Email removed from all diagrams (PR #189) |

## 4. Review – Phase 2 discussion (22/12/2026)

**Presented to:** course doctor / TA at the **Phase 2 discussion** (this review was written on the same day, before the discussion)

**Done:**
- Test suite: 127 backend tests and 120 frontend tests (unit + component), all passing
- CI: every push and pull request is linted, tested and built (GitHub Actions)
- CD and live deployment on Azure: [EventHub live site](https://eventhub-web-a0dzeqcmdycggvhr.denmarkeast-01.azurewebsites.net)
- Design diagrams, README and Scrum documentation

**Not done:**
- SRS: sections are written by different members and still have to be combined into one document
- System, release and user testing: the test cases are planned, but no results are recorded yet
- Waitlist: stays in the product backlog

### Lessons learned
- **Went well:** CI ran every test on each push, so problems showed up before merging; deployment no longer needs manual steps.
- **To improve:** the tests and the SRS were left to the last week and the hosting changed two days before the discussion, so system and user testing did not get enough time; documents such as the README went out of date when the hosting changed.
- **Action:** write tests together with each feature, choose the final hosting early, and update the documents in the same pull request as the change.
