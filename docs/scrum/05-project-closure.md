# Phase 3 of Scrum – Project Closure

Scrum ends with **project closure** (Chapter 3): the team wraps up the project, completes the required
documentation and assesses the lessons learned from the whole project.

> Written on 22/12/2026, at the end of Sprint 4.

## 1. Documentation completed

| Document | Where | Status |
|---|---|---|
| README (overview, local setup, live link) | `README.md` | ✅ |
| Software Requirements Specification (SRS) | Word document, one section per member | In progress: sections being combined |
| Design diagrams (context, architecture, use case, class, sequence, activity, state, CI) | `docs/diagrams/` | ✅ |
| Test suite (unit + component, backend + frontend) | `the-Final-backend/src/test`, `frontend/src/test` | ✅ |
| CI/CD pipeline (GitHub Actions) | `.github/workflows/` | ✅ |
| Scrum documentation (outline planning, 4 sprints, closure) | `docs/scrum/` | ✅ |
| Live deployment (Microsoft Azure) | [EventHub live site](https://eventhub-web-a0dzeqcmdycggvhr.denmarkeast-01.azurewebsites.net) | ✅ |
| System, release and user testing results | – | Not done: test cases planned, no results recorded |

## 2. Lessons learned from the whole project

Collected from the lessons learned at the end of each sprint:

| Sprint | Lesson | What we changed |
|---|---|---|
| 1 | GitHub Issues were created late | Create an issue before starting each task |
| 2 | Build and IDE folders were pushed by mistake | Keep them in `.gitignore`; one branch per feature; "Closes #N" in every PR |
| 3 | Backend and frontend of big features waited on each other; email was added and then removed | Agree on API request/response shapes (DTOs) before starting; check hosting limits first |
| 4 | The tests and the SRS were left to the last week and the hosting changed two days before the discussion; the README and diagrams went out of date when email and the hosting changed | CI runs the tests on every push and CD deploys `main` automatically; next time, write tests and update documents in the same pull request as the feature |

## 3. Final product backlog

Features left in the product backlog at the end of the project (not built):

| Item | Note |
|---|---|
| Waitlist when a ticket is sold out or refunded | Planned in Sprint 3, never assigned to a member |
| Saved real venues, including a stadium layout | Planned after the theatre and arena maps |
| Login tokens for the backend API | The backend trusts the user id sent in the address; this is the main open security risk |
| Backend tests for the seat map, arena, profile, history and e-ticket parts | These parts have no automated backend tests yet |

**Removed on purpose** (decisions of 11/12 and 12/12 in [Sprint 3](sprint-3.md)): email verification and the "Email me my ticket" button.
