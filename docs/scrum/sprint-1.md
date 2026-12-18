# Sprint 1 – Core models & first pages (31 Oct – 17 Nov 2026)
**Milestone:** M1 · **Length:** 18 days · **Scrum master:** Mariam Samir

Sprint cycle (Chapter 3): **Assess → Select → Develop → Review**

## 1. Assess

First sprint, so nothing is carried over. The product backlog was created from the project idea and the
Phase 1 requirements (outline planning, see [00-outline-planning.md](00-outline-planning.md)).

## 2. Select – Sprint planning (31/10/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir (Scrum master), Layla Shaheen
**Customer requirements:** Phase 1 requirement list from the course doctor / TA

**Sprint goal:** Divide the system into 5 parts, build the core backend models and start the first frontend pages.

### Work division
| Member | Part | Classes / pages | Main flow |
|---|---|---|---|
| 1. Ahmed Khaled (@AhmdKhaledd) | Event Management & Check-In | EventOrganizer, Event, EventStatus, ApprovalMode | Organizer creates event → saved as draft → submitted for admin approval (Pending) → published → QR ticket generated → QR scanned at entrance, attendance recorded |
| 2. Mariam El Masry (@mariamelmasry88) | Registration System | Registration, RegistrationStatus, RegistrationAnswer, RegistrationForm, FormField, Ticket, CheckIn | Organizer creates custom form → participant fills it → system validates → saved as Pending → organizer reviews and approves/rejects → ticket requested |
| 3. Abdelrahman (@abbdelrahman51) | Users, Admin & Notifications | User, Admin, Participant, EventReview, Notification | User signs up/logs in → role identified → admin approves/rejects/requests changes → approved events published → notifications |
| 4. Mariam Samir (@mariamsamm) | Admin & Organizer Frontend (Front end 1) | Organizer dashboard, create event, manage event, admin pages | Organizer logs in → creates event → admin views pending requests and approves/rejects → organizer views registrations and approves/rejects participants |
| 5. Layla Shaheen (@LaylaShaheen) | Homepage & Participant Frontend (Front end 2) | Homepage, event details, login/signup, registration, my ticket | Visitor views published events → selects event → logs in/signs up → fills form → views status → views QR ticket |

### Sprint backlog (selected from the product backlog, M1)
| Issue | Task | Owner |
|---|---|---|
| #44 | Event | Ahmed |
| PR #7 | Organizer event models and repository | Ahmed |
| PR #12 | Organizer create event endpoint | Ahmed |
| PR #13 | Organizer image upload endpoint | Ahmed |
| PR #14 | Organizer list events | Ahmed |
| PR #75 | Organizer backend API config | Ahmed |
| PR #76 | Organizer backend setup | Ahmed |
| #48 | Registration | Mariam E. |
| #49 | RegistrationStatus | Mariam E. |
| #50 | RegistrationAnswer | Mariam E. |
| #51 | RegistrationForm | Mariam E. |
| #52 | FormField | Mariam E. |
| #80 | Add user models and validation | Abdelrahman |
| #81 | Add data store, login, sign up, and notifications | Abdelrahman |
| #82 | Add admin review, publish, and add organizer | Abdelrahman |
| #83 | Add homepage with event search and Main | Abdelrahman |
| #60 | Organizer Dashboard | Mariam S. |
| #61 | Create Event | Mariam S. |
| #62 | Manage Event | Mariam S. |
| PR #1 | Frontend base files | Layla |
| PR #2 | Events homepage with carousel and navigation | Layla |
| PR #4 | Event details, ticket selection, featured carousel | Layla |
| PR #5 | Participant accounts, booking and QR tickets | Layla |

## 3. Develop – Scrum Meetings

We did not hold face-to-face daily meetings. Every member posted a short update in the team chat
(WhatsApp) answering the lecture's three questions: progress since the last update, problems, and the plan
until the next update. The tables summarize them every 2–3 days; the progress column matches each
member's commits on GitHub for those days.

### 02/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits yet | None | Organizer backend Maven setup |
| Mariam E. | No new commits yet | None | Registration model enums and classes |
| Abdelrahman | No new commits yet | None | AdminService for publish requests and reviews |
| Mariam S. | Repository created and shared with the team | None | Database schema and organizer pages |
| Layla | Frontend base files (Vite + React) | None | Events homepage and event details page |

### 04/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Organizer backend Maven config, module setup, event models and repository | None | Create event endpoint |
| Mariam E. | No new commits | None | FieldType, FormField, RegistrationStatus |
| Abdelrahman | AdminService: event publishing requests, reviews and users | None | User classes, roles and validation |
| Mariam S. | No new commits | Waiting for the final model fields | Database schema with demo data |
| Layla | Homepage with carousel and navigation; event details and ticket selection; participant accounts, booking and QR tickets | None | Polish pages, wait for the backend API |

### 06/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Create event endpoint |
| Mariam E. | FieldType enum, FormField class, RegistrationStatus enum | None | RegistrationAnswer and RegistrationForm |
| Abdelrahman | No new commits | None | User classes, roles and validation |
| Mariam S. | MySQL schema with demo data; organizer sidebar, dashboard cards and dashboard page with stats | None | Create event and manage event pages |
| Layla | No new commits | None | Wait for the backend API |

### 08/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Create event + image upload endpoints |
| Mariam E. | No new commits | None | RegistrationAnswer and RegistrationForm |
| Abdelrahman | Roles, event statuses and decisions; user, admin, organizer classes; email/name/birth date/password validation; notification and review data classes; Main, admin menu, console login and sign up | None | Event system integration |
| Mariam S. | No new commits | None | Create event button and pop-up |
| Layla | No new commits | None | Wait for the backend API |

### 10/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Uploaded organizer backend files | None | Create event + image upload endpoints |
| Mariam E. | No new commits | None | RegistrationAnswer and RegistrationForm |
| Abdelrahman | No new commits | None | Event system integration |
| Mariam S. | No new commits | None | Create event button and demo log in |
| Layla | No new commits | None | Wait for the backend API |

### 12/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Create event endpoint; image upload endpoint | None | Web resources and API requests config |
| Mariam E. | No new commits | None | RegistrationAnswer and RegistrationForm |
| Abdelrahman | No new commits | None | Event system integration |
| Mariam S. | No new commits | None | Create event button and demo log in |
| Layla | No new commits | Frontend still uses demo data | Wait for the backend API |

### 14/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | Web resources and API request config; Organizer Backend folder and README | None | List events endpoint |
| Mariam E. | No new commits | None | RegistrationAnswer and RegistrationForm |
| Abdelrahman | No new commits | None | Event system integration |
| Mariam S. | Create event button with organizer-only pop-up; organizer and admin demo log ins; ticket, venue and facility details on events | Frontend not yet connected to the backend | Admin dashboard and manage event page |
| Layla | No new commits | None | Wait for the backend API |

### 16/11
| Member | Progress since last update | Problems | Plan until next update |
|---|---|---|---|
| Ahmed | No new commits | None | Finish organizer backend for the review |
| Mariam E. | FormField, RegistrationAnswer and RegistrationForm classes | None | Registration class, ticket generator, registration menu |
| Abdelrahman | Event system folder set up | None | Finish for the review |
| Mariam S. | Admin dashboard (review, all events, users); manage event page | None | Prepare the sprint review |
| Layla | No new commits | None | Prepare the sprint review |

## 4. Review (17/11/2026)

**Presented to:** course doctor / TA

**Done (closed on GitHub by 17 Nov):** #44, #48–#52, #60, #61, #62, #80–#83

**Also merged:** Ahmed's organizer backend (PRs #7, #12–#14, #75, #76); Layla's homepage, event details,
booking and QR ticket pages (PRs #1, #2, #4, #5); Mariam E.'s registration class, ticket generator,
registration store and menu (17/11)

**Not done → back to the product backlog for Sprint 2:** #43 EventOrganizer, #45 EventStatus, #47 ApprovalMode, #53 Ticket, #54 CheckIn

### Lessons learned
- **Went well:** clear work division; every member finished their core models or pages.
- **To improve:** the frontend still uses demo data; GitHub Issues were created late.
- **Action:** connect the frontend to the backend APIs in Sprint 2; create an issue before starting each task.
