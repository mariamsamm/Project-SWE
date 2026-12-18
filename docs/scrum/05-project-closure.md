# Phase 3 of Scrum – Project Closure

Scrum ends with **project closure** (Chapter 3): the team wraps up the project, completes the required
documentation and assesses the lessons learned from the whole project.

> 🚧 To be completed after the Phase 2 discussion.

## 1. Documentation completed

| Document | Where | Status |
|---|---|---|
| README (overview, local setup, live link) | `README.md` | ___ |
| Software Requirements Specification (SRS) | ___ | ___ |
| Design diagrams (context, architecture, use case, class, sequence, activity, state, CI) | `docs/diagrams/` | ✅ |
| Test suite (unit + component, backend + frontend) | `the-Final-backend/src/test`, `frontend/src/test` | ✅ |
| CI pipeline (GitHub Actions) | `.github/workflows/` | ✅ |
| Scrum documentation (outline planning, 4 sprints, closure) | `docs/scrum/` | ✅ |
| Live deployment | ___ | ___ |

## 2. Lessons learned from the whole project

Collected from the lessons learned at the end of each sprint:

| Sprint | Lesson | What we changed |
|---|---|---|
| 1 | GitHub Issues were created late | Create an issue before starting each task |
| 2 | Build and IDE folders were pushed by mistake | Keep them in `.gitignore`; one branch per feature; "Closes #N" in every PR |
| 3 | Backend and frontend of big features waited on each other; email was added and then removed | Agree on API request/response shapes (DTOs) before starting; check hosting limits first |
| 4 | ___ | ___ |

## 3. Final product backlog

Features left in the product backlog at the end of the project (not built): ___
