// Standing arena maps (the drawing of the arena floor, stage, ticket areas and venue objects):
//   GET /api/events/{eventId}/arena-map                          everyone: the arena of a published event
//   GET/PUT /api/organizers/{id}/events/{eventId}/arena-map      the organizer's drawing
//   GET /api/organizers/{id}/arena-maps                          the organizer's saved arenas (to reuse one)
// The drawing is { enabled, layout: { width, depth, stage, zones: [{ section, label, shape, x, y, w, h }], objects } }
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

/** Arenas the organizer drew for other events: [{ eventId, eventName, startDateTime, layout }]. */
export async function listArenaMaps() {
  const session = requireSession("ORGANIZER")
  return api(`/api/organizers/${session.id}/arena-maps`)
}
