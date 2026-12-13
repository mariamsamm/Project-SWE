# Sprint 2 – Backend integration & deployment (Nov 18 – Dec 1)
**Milestone:** M2

## 1. Sprint Planning (date: 18/11/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir, Layla Shaheen

**Sprint goal:** Move the backend to Spring Boot, merge it into one backend (the-Final-backend), connect the frontend to the real API and deploy the website.

### Changes since Sprint 1
- Backend moves from plain Java to Spring Boot, merged into one folder: the-Final-backend
- Database: MySQL (built in MySQL Workbench)
- Layla also handles the API connection layer (API helper, services, mappers)
- Mariam S. builds the organizer check-in page (QR scanning) on the frontend
- Carried over from Sprint 1: #43 EventOrganizer, #45 EventStatus, #47 ApprovalMode, #53 Ticket, #54 CheckIn

### Sprint backlog (M2 issues)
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

## 2. Daily Stand-ups
| Date | Member | Done | Next | Blockers |
|---|---|---|---|---|
| 23/11 | Ahmed | Organizer endpoints + API config | Update WebConfig, organizer models and DTOs | None |
| 23/11 | Mariam E. | Registration classes, ticket generator interface | HTTP request examples, IntelliJ project config | None |
| 23/11 | Abdelrahman | Event system integration | Move admin/user classes to Spring Boot | None |
| 23/11 | Mariam S. | Review page linked to pending reviews | Check-in page with QR scanning | None |
| 23/11 | Layla | API helper + data mappers, services connected to API | Connect Home, Event Details, Login to real data | None |
| 29/11 | Ahmed | WebConfig update, the-Final-backend folder structure | ApprovalMode, Category, custom exceptions | Merge cleanup (.idea and target folders) |
| 29/11 | Mariam E. | HTTP requests file, .idea config files | Move registration files to Spring Boot + DTOs | None |
| 29/11 | Abdelrahman | Admin entity, Decision enum, EventReviewRepository | Finish user classes in Spring Boot | None |
| 29/11 | Mariam S. | Check-in page: camera QR scan, counter, guest list | Connect frontend to merged backend | Backend not merged yet |
| 29/11 | Layla | Frontend services connected to backend API | Test pages with the merged backend | Waiting for merged backend |

## 3. Sprint Review (date: 01/12/2026)

**Done (closed on GitHub by Dec 1):** #47, #53, #54, #63–#68, #92, #93, #94, #98

**Also done:** backend merged into the-Final-backend (Spring Boot); frontend live on Vercel; backend + MySQL hosted on Railway (set up by Mariam S., with the timezone and ApprovalMode fixes)

**Not done → moved to next sprint:** #43 EventOrganizer, #45 EventStatus, #69 Signup, #70 My Registrations, #71 My Ticket, #86–#90 organizer backend updates

## 4. Retrospective

✅ Went well: Backend merged into one Spring Boot project; frontend now uses real data; website is live.

❌ To improve: Merging caused cleanup work (.idea and target folders pushed); some finished issues were left open.

➡️ Action: Keep build/IDE folders in .gitignore; write "Closes #N" in every PR; one branch per feature.
