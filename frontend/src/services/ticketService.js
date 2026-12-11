// The e-ticket of a CONFIRMED booking (TicketController in the backend):
//   GET  /api/participants/{id}/registrations/{rid}/ticket.pdf[?download=true]   the PDF ticket
//   GET  /api/participants/{id}/registrations/{rid}/calendar.ics                 calendar file (Apple / Outlook)
//   GET  /api/participants/{id}/registrations/{rid}/calendar                     { googleCalendarUrl, icsUrl, ... }
//   POST /api/participants/{id}/registrations/{rid}/email-ticket                 { sent, to, message }
import { API_URL, api } from "./api"

function base(userId, registrationId) {
  return `/api/participants/${userId}/registrations/${registrationId}`
}

/** Link that opens the PDF in the browser, or saves it as a file when download is true. */
export function ticketPdfUrl(userId, registrationId, download = false) {
  return `${API_URL}${base(userId, registrationId)}/ticket.pdf${download ? "?download=true" : ""}`
}

/** { googleCalendarUrl, icsUrl } with icsUrl already pointing at the backend. */
export async function getCalendarLinks(userId, registrationId) {
  const links = await api(`${base(userId, registrationId)}/calendar`)
  return { ...links, icsUrl: `${API_URL}${links.icsUrl}` }
}

/** Sends the PDF and the calendar file to the participant's email again. */
export function emailTicket(userId, registrationId) {
  return api(`${base(userId, registrationId)}/email-ticket`, { method: "POST" })
}
