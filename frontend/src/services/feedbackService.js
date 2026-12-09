import { api, imageUrl } from "./api"

// Two kinds of feedback (see the-Final-backend/FEEDBACK.md):
//   event feedback    rate the event and its organizer, from a ticket that was checked in
//   website feedback  rate the website, from the link in the footer
//   GET    /api/feedback/form                       the questions and the 1-5 star scale
//   POST   /api/users/{id}/feedback                 send feedback
//   GET    /api/users/{id}/feedback                 my feedback
//   PUT    /api/users/{id}/feedback/{feedbackId}    edit (send the whole form again)
//   DELETE /api/users/{id}/feedback/{feedbackId}    delete
//   GET    /api/feedback/events/{eventId}           feedback for one event
//   GET    /api/feedback/website                    general website feedback
//   GET    /api/feedback/stats[?eventId=]           averages and counts
//   GET    /api/users/{id}/feedback/attended            past events with a confirmed ticket (+ my rating)
//   PUT    /api/users/{id}/feedback/attended/{eventId}  rate one of them: { rating, comment }

export const EVENT_FIELDS = ["eventRating", "organizerRating", "eventComment", "organizerComment"]
export const WEBSITE_FIELDS = ["websiteRating", "bookingEaseRating", "navigationRating", "websiteComment"]

/** A ticket can be rated once it was checked in at the event (the participant attended). */
export function canRateEvent(registration) {
  return registration?.status === "CONFIRMED" && Boolean(registration.checkedInAt)
}

/** The questions and star labels of one part of the form: "event" or "website". */
export async function getFeedbackForm(part) {
  const form = await api("/api/feedback/form")
  return { ...form, sections: form.sections.filter((section) => section.key === part) }
}

/** Empty strings become null, so the backend sees "not answered". */
function clean(answers) {
  const body = {}
  for (const [key, value] of Object.entries(answers)) {
    body[key] = typeof value === "string" ? value.trim() || null : value ?? null
  }
  return body
}

export function submitFeedback(userId, answers) {
  return api(`/api/users/${userId}/feedback`, { method: "POST", body: clean(answers) })
}

export function listMyFeedback(userId) {
  return api(`/api/users/${userId}/feedback`)
}

export function updateFeedback(userId, feedbackId, answers) {
  return api(`/api/users/${userId}/feedback/${feedbackId}`, { method: "PUT", body: clean(answers) })
}

export function deleteFeedback(userId, feedbackId) {
  return api(`/api/users/${userId}/feedback/${feedbackId}`, { method: "DELETE" })
}

export function listEventFeedback(eventId) {
  return api(`/api/feedback/events/${encodeURIComponent(eventId)}`)
}

export function listWebsiteFeedback() {
  return api("/api/feedback/website")
}

/** Leave eventId empty for the whole website. */
export function getFeedbackStats(eventId) {
  return api(`/api/feedback/stats${eventId ? `?eventId=${encodeURIComponent(eventId)}` : ""}`)
}

/** Events I went to (confirmed ticket, the date has passed), newest first, with my rating if I gave one. */
export async function listAttendedEvents(userId) {
  const items = await api(`/api/users/${userId}/feedback/attended`)
  return items.map((item) => ({ ...item, imageUrl: item.imagePath ? imageUrl(item.imagePath) : null }))
}

/** Rate an attended event: 1-5 stars and an optional written feedback. Saving again updates it. */
export async function rateAttendedEvent(userId, eventId, { rating, comment }) {
  const item = await api(`/api/users/${userId}/feedback/attended/${eventId}`, {
    method: "PUT",
    body: { rating, comment: comment?.trim() || null },
  })
  return { ...item, imageUrl: item.imagePath ? imageUrl(item.imagePath) : null }
}
