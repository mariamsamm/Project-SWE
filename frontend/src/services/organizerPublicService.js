// The public organizer page (no login needed):
//   GET /api/public/organizers/{organizerId}           name, organization, bio, rating
//   GET /api/public/organizers/{organizerId}/history   finished events with their average ratings
//   GET /api/events                                     published events (filtered here to this organizer)
import { api } from "./api"
import { getEvents } from "./eventService"
import { toEvent } from "./mappers"

/** The organizer's profile, or null if there is no such organizer. */
export async function getOrganizerProfile(organizerId) {
  try {
    return await api(`/api/public/organizers/${encodeURIComponent(organizerId)}`)
  } catch (error) {
    if (error.status === 404) return null
    throw error
  }
}

/** Finished events, newest first, each as { event, averageEventRating, averageOrganizerRating, feedbackCount }. */
export async function getOrganizerHistory(organizerId) {
  const list = await api(`/api/public/organizers/${encodeURIComponent(organizerId)}/history`)
  return list
    .map((item) => ({ ...item, event: toEvent(item.event) }))
    .sort((a, b) => String(b.event.startDate).localeCompare(String(a.event.startDate)))
}

/** Published events of this organizer that have not finished yet, soonest first. */
export async function getOrganizerUpcoming(organizerId) {
  const events = await getEvents()
  return events
    .filter((event) => String(event.organizerId) === String(organizerId))
    .sort((a, b) => String(a.startDate).localeCompare(String(b.startDate)))
}

/** 4.25 -> "4.3" */
export function formatRating(value) {
  return value == null ? null : (Math.round(value * 10) / 10).toFixed(1)
}
