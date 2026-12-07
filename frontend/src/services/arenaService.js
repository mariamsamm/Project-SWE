// Standing arena maps (the drawing of the arena floor, stage and ticket areas):
//   GET /api/events/{eventId}/arena-map                          everyone: the arena of a published event
//   GET/PUT /api/organizers/{id}/events/{eventId}/arena-map      the organizer's drawing
// The drawing is { enabled, layout: { width, depth, stage: { width, depth }, zones: [{ section, x, y, w, h }] } }
// (metres; section = ticket type name). See Components/arena/arenaModel.js.
import { api } from "./api"
import { requireSession } from "./authService"

export async function getArenaMap(eventId) {
  return api(`/api/events/${encodeURIComponent(eventId)}/arena-map`)
}

function organizerArenaPath(eventId) {
  const session = requireSession("ORGANIZER")
  return `/api/organizers/${session.id}/events/${encodeURIComponent(eventId)}/arena-map`
}

export async function getArenaSettings(eventId) {
  return api(organizerArenaPath(eventId))
}

export async function saveArenaSettings(eventId, arena) {
  return api(organizerArenaPath(eventId), { method: "PUT", body: arena })
}
