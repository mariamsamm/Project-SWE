# Feedback ("Rate Your Experience!")

Package `com.eventsapp.feedback` (model, repository, dto, service, controller) and table `feedback`
in `database/eventhub_database.sql`. Try it with `requests-feedback.http`.

## The form
| Part | Questions | Saved in |
|---|---|---|
| A. Event & Organizer | experience at the event (1-5), organizer's management (1-5), what you liked or disliked, comments (optional) | `event_rating`, `organizer_rating`, `event_comment`, `organizer_comment` |
| B. Website | experience using the website (1-5), booking easy (1-5), easy to navigate (1-5), comments (optional) | `website_rating`, `booking_ease_rating`, `navigation_rating`, `website_comment` |

Stars: 1 Very Poor, 2 Poor, 3 Average, 4 Good, 5 Excellent (`RatingLevel`).

## Rules
- Part A needs an `eventId`; general website feedback has no `eventId` and must fill part B. One row can hold both parts.
- Every rating is checked three times: `@Min(1) @Max(5)` on the request, `RatingLevel.of` in the service and a `CHECK` in MySQL.
- Only a participant whose **confirmed** ticket was **checked in** at the event (they attended) can rate it. One event feedback per user per event.
- Only the author can edit or delete a feedback (403 otherwise). Editing replaces the whole form; the event cannot be changed.

## Endpoints
| Method | URL | What |
|---|---|---|
| GET | `/api/feedback/form` | title, questions and star scale |
| POST | `/api/users/{userId}/feedback` | submit |
| GET | `/api/users/{userId}/feedback` | feedback of one user |
| PUT | `/api/users/{userId}/feedback/{feedbackId}` | edit own feedback |
| DELETE | `/api/users/{userId}/feedback/{feedbackId}` | delete own feedback |
| GET | `/api/feedback/events/{eventId}` | all feedback of an event |
| GET | `/api/feedback/website` | all website feedback |
| GET | `/api/feedback/stats[?eventId=]` | averages (event, organizer, website, booking, navigation) and counts |
