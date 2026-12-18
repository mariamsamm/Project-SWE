# Sprint 2 – Spring Boot backend, integration & deployment (18 Nov – 3 Dec 2026)
**Milestone:** M2 · **Length:** 16 days · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

## 1. Assess

- Carried over from Sprint 1: #43 EventOrganizer, #45 EventStatus, #47 ApprovalMode, #53 Ticket, #54 CheckIn
- The backend was plain Java in separate folders, and the frontend used demo data, so the pages could not show real events yet.
- Decisions: move the backend to **Spring Boot**, merge it into **one** folder (`the-Final-backend`), use **MySQL** (built in MySQL Workbench).

## 2. Select – Sprint planning (18/11/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 1 requirement list (working website with real data). The sprint ends with the **Phase 1 discussion** (week of 28 Nov – 3 Dec).

**Sprint goal:** Move the backend to Spring Boot, merge it into one backend, connect the frontend to the real API and deploy the website.

### Changes since Sprint 1
- Layla also handles the API connection layer (API helper, services, mappers)
- Mariam S. builds the organizer check-in page (QR scanning) on the frontend

### Sprint backlog (selected from the product backlog, M2)
| Issue | Task | Owner |
|---|---|---|
| #47 | ApprovalMode | Ahmed |
| #53 | Ticket | Mariam E. |
| #54 | CheckIn | Mariam E. |
| #92 | Add the http requests and the log.http file | Mariam E. |
| #93 | Add workspace file to .idea folder | Mariam E. |
| #94 | Add jarRespositores.xml to .idea folder | Mariam E. |
| #98 | Update & change all backend registration files to Spring Boot | Mariam E. |
| #63 | Admin Dashboard | Mariam S. |
| #64 | Review Event | Mariam S. |
| #65 | Check-in | Mariam S. |
| #66 | Home (built in Sprint 1, connected to real data here) | Layla |
| #67 | Event Details (built in Sprint 1, connected to real data here) | Layla |
| #68 | Login (built in Sprint 1, connected to real data here) | Layla |
| – | API helper, data mappers, frontend services connected to the backend | Layla |
| – | Move admin, user and notification classes to Spring Boot (the-Final-backend) | Abdelrahman |
| – | Move organizer backend to Spring Boot (Category, Venue, PublicEventController, exceptions) | Ahmed |
| – | Hosting fixes: timezone fix, ApprovalMode fix, env variables, Railway + Vercel deployment | Mariam S. |

## 3. Develop – Scrum Meetings

Daily updates were posted in the team chat (WhatsApp), answering the lecture's three questions.
The tables summarize them every 2–3 days; the progress column matches each member's commits on GitHub.

### 19/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Sprint just started, no new commits | None | Spring Boot setup for the organizer backend |
| Mariam E. | Sprint just started, no new commits | None | Move registration files to Spring Boot |
| Abdelrahman | Sprint just started, no new commits | None | Move admin and user classes to Spring Boot |
| Mariam S. | Sprint just started, no new commits | None | Review page linked to pending reviews |
| Layla | Sprint just started, no new commits | None | API helper and data mappers |

### 21/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | WebConfig update |
| Mariam E. | No new commits | None | HTTP request examples, project config |
| Abdelrahman | No new commits | None | Move admin and user classes to Spring Boot |
| Mariam S. | Review page linked back to pending reviews; pending approvals moved to the reviews page; sidebar link; page styling | None | Check-in page with QR scanning |
| Layla | No new commits | None | API helper and data mappers |

### 23/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | WebConfig update |
| Mariam E. | No new commits | None | HTTP request examples, project config |
| Abdelrahman | No new commits | None | Move admin and user classes to Spring Boot |
| Mariam S. | No new commits | None | Check-in page with QR scanning |
| Layla | API helper and data mappers; frontend services connected to the backend API | Backend not merged yet, so only some endpoints work | Connect Home, Event Details and Login to real data |

### 25/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | WebConfig update | None | the-Final-backend folder structure |
| Mariam E. | .gitignore for build files; HTTP request examples; IntelliJ project config; backend README | None | Registration DTOs and model on Spring Boot |
| Abdelrahman | No new commits | None | Move admin and user classes to Spring Boot |
| Mariam S. | Test files pushed so the team can see them on GitHub | None | Check-in page with QR scanning |
| Layla | No new commits | Waiting for the merged backend | Test pages with the merged backend |

### 27/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | the-Final-backend folder structure |
| Mariam E. | No new commits | None | Registration DTOs and model on Spring Boot |
| Abdelrahman | No new commits | None | Move admin and user classes to Spring Boot |
| Mariam S. | Check-in page: event picker, camera QR scanning, check-in counter and guest list; "Open check-in" button on Manage event | Backend not merged yet | Connect the frontend to the merged backend |
| Layla | No new commits | Waiting for the merged backend | Test pages with the merged backend |

### 29/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | the-Final-backend source folder structure; removed the pushed .idea and target folders | IDE and build folders were pushed by mistake (merge cleanup) | ApprovalMode, Category, custom exceptions |
| Mariam E. | No new commits | None | Registration DTOs and model on Spring Boot |
| Abdelrahman | Admin entity, Decision enum, EventReviewRepository, EventService, InputValidator, notifications (service + repository), AdminRepository | None | Finish user classes on Spring Boot |
| Mariam S. | No new commits | None | Hosting: environment variables, Railway + Vercel |
| Layla | No new commits | Waiting for the merged backend | Test pages with the merged backend |

### 01/12
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | ApprovalMode, Category, TicketCategory, Venue, EventRepository, PublicEventController; Conflict/Forbidden/Unauthorized exceptions; config moved into the-Final-backend | None | Phase 1 discussion |
| Mariam E. | Registration model and items, TicketCodeGenerator, booking and check-in DTOs | None | Phase 1 discussion |
| Abdelrahman | No new commits | None | Phase 1 discussion |
| Mariam S. | Backend + MySQL hosted on Railway; env variables for port, database URL and password; fixed the ApprovalMode enum name (backend did not compile); fixed event times shifting by the timezone; removed the old backend folders | Backend failed to compile and times were 2 hours off (both fixed) | Phase 1 discussion |
| Layla | No new commits | None | Phase 1 discussion |

## 4. Review – Phase 1 discussion (week of 28 Nov – 3 Dec 2026)

**Presented to:** course doctor / TA at the **Phase 1 discussion**

**Done (closed on GitHub by 3 Dec):** #47, #53, #54, #63–#68, #92, #93, #94, #98

**Also done:** backend merged into the-Final-backend (Spring Boot); frontend live on Vercel; backend + MySQL
hosted on Railway (set up by Mariam S., with the timezone and ApprovalMode fixes)

**Not done → back to the product backlog for Sprint 3:** #43 EventOrganizer, #45 EventStatus, #69 Signup, #70 My Registrations, #71 My Ticket, #86–#90 organizer backend updates

### Lessons learned
- **Went well:** backend merged into one Spring Boot project; the frontend now uses real data; the website is live for Phase 1.
- **To improve:** merging caused cleanup work (.idea and target folders pushed); some finished issues were left open.
- **Action:** keep build/IDE folders in .gitignore; write "Closes #N" in every PR; one branch per feature.
