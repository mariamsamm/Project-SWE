# E-tickets: PDF, Add to Google / Apple Calendar, email

Package `com.eventsapp.ticket`. No new tables. Try it with `requests-tickets.http`.

## What it does
- **PDF e-ticket**: one A4 page with the event, date and time, venue, attendee, ticket types, total and the
  **QR code** (the ticket code, the same one the ushers scan). The PDF is written by `PdfTicketWriter`
  (no PDF library); the QR code is drawn with **ZXing** (`com.google.zxing:core`).
- **Add to calendar**
  - Google Calendar: `googleCalendarUrl` opens Google Calendar with the event filled in.
  - Apple Calendar / Outlook: the `.ics` file adds the event (with a reminder 1 hour before).
  - Times are saved as Cairo time (`app.timezone`) and sent as UTC, so every calendar shows the right hour.
- **Email**: when a booking becomes CONFIRMED (at once on AUTOMATIC events, or when the organizer approves),
  the PDF and the `.ics` file are emailed to the attendee **in the background after the booking is saved**.
  If email fails or is not set up, the booking still works. The participant can also press "Email me my ticket".
- Only the owner of a **CONFIRMED** booking gets these files (404 for someone else's booking, 409 if not confirmed).

## Endpoints
| Method | URL | Answer |
|---|---|---|
| GET | `/api/participants/{id}/registrations/{rid}/ticket.pdf[?download=true]` | the PDF |
| GET | `/api/participants/{id}/registrations/{rid}/calendar` | `{ googleCalendarUrl, icsUrl, ... }` |
| GET | `/api/participants/{id}/registrations/{rid}/calendar.ics` | the .ics file |
| POST | `/api/participants/{id}/registrations/{rid}/email-ticket` | `{ sent, method (BREVO / SMTP / NONE), to, message }` |

## Setting up email
The e-ticket uses the **same email settings as the verification codes** (see `user/service/EmailService.java`):
1. **On Railway:** `BREVO_API_KEY` and `MAIL_FROM` (a sender email verified in Brevo). Railway blocks normal
   SMTP email on small plans, Brevo works over HTTPS.
2. **On your laptop:** `MAIL_USERNAME` and `MAIL_PASSWORD` (a Gmail app password).
3. **Nothing set:** nothing is emailed and `email-ticket` answers `"sent": false, "method": "NONE"`.
   The PDF and calendar still work.

## Notes
- The standard PDF fonts only have Latin letters: Arabic names are printed as "?" in the PDF (the email and the
  calendar show them correctly).
- `RegistrationService` sends a `TicketConfirmedEvent` when a booking is confirmed; `TicketConfirmedListener`
  catches it and sends the email.
