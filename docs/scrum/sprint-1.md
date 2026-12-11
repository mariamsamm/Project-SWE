# Sprint 1 – Core models & organizer pages (31 Oct – Nov 17)
**Milestone:** M1

## 1. Sprint Planning (date: 31/10/2026)

**Attendees:** Ahmed Khaled, Mariam El Masry, Abdelrahman, Mariam Samir, Layla Shaheen

**Sprint goal:** Divide the system into 5 parts, build the core backend models and start the first frontend pages.

### Work division
| Member | Part | Classes / pages | Main flow |
|---|---|---|---|
| 1. Ahmed Khaled (@AhmdKhaledd) | Event Management & Check-In | EventOrganizer, Event, EventStatus, ApprovalMode | Organizer creates event → saved as draft → submitted for admin approval (Pending) → published → QR ticket generated → QR scanned at entrance, attendance recorded |
| 2. Mariam El Masry (@mariamelmasry88) | Registration System | Registration, RegistrationStatus, RegistrationAnswer, RegistrationForm, FormField, Ticket, CheckIn | Organizer creates custom form → participant fills it → system validates → saved as Pending → organizer reviews and approves/rejects → ticket requested |
| 3. Abdelrahman (@abbdelrahman51) | Users, Admin & Notifications | User, Admin, Participant, EventReview, Notification | User signs up/logs in → role identified → admin approves/rejects/requests changes → approved events published → email notifications → QR tickets sent by email |
| 4. Mariam Samir (@mariamsamm) | Admin & Organizer Frontend (Front end 1) | Organizer dashboard, create event, manage event, admin pages | Organizer logs in → creates event → admin views pending requests and approves/rejects → organizer views registrations and approves/rejects participants |
| 5. Layla Shaheen (@LaylaShaheen) | Homepage & Participant Frontend (Front end 2) | Homepage, event details, login/signup, registration, my ticket | Visitor views published events → selects event → logs in/signs up → fills form → views status → views QR ticket |

### Sprint backlog (M1 issues)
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

## 2. Daily Stand-ups
| Date | Member | Done | Next | Blockers |
|---|---|---|---|---|
| 04/11 | Ahmed | Organizer backend setup + Maven config | Event models and repository | None |
| 04/11 | Mariam E. | Studied registration flow | FieldType enum + FormField class | None |
| 04/11 | Abdelrahman | AdminService (publish requests, reviews) | Notification + review data classes | None |
| 04/11 | Mariam S. | Planned organizer/admin pages | MySQL database schema with demo data | Waiting for final model fields |
| 04/11 | Layla | Homepage, event details, carousel | Participant accounts, booking, QR tickets | None |
| 13/11 | Ahmed | Create event + image upload endpoints | API config for organizer backend | None |
| 13/11 | Mariam E. | FieldType + FormField | RegistrationAnswer, Registration classes | None |
| 13/11 | Abdelrahman | Validation, admin menu, Main | Event system integration | None |
| 13/11 | Mariam S. | Database schema, Create event button | Admin dashboard + Manage event page | Frontend not yet connected to backend |
| 13/11 | Layla | Booking and QR ticket pages | Support frontend integration | None |

## 3. Sprint Review (date: 17/11/2026)

**Done (closed on GitHub by Nov 17):** #44, #48–#52, #60, #61, #62, #80–#83

**Also merged:** Ahmed's organizer backend (PRs #7, #12–#14, #75, #76); Layla's homepage, event details, booking and QR ticket pages (PRs #1, #2, #4, #5)

**Not done → moved to next sprint:** #43 EventOrganizer, #45 EventStatus, #47 ApprovalMode, #53 Ticket, #54 CheckIn

## 4. Retrospective

✅ Went well: Clear work division; every member finished their core models/pages.

❌ To improve: Frontend still uses demo data; GitHub Issues were created late.

➡️ Action: Connect frontend to the backend APIs in Sprint 2; create an issue before starting each task.
