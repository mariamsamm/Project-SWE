// Seat maps (theatre layout) through the backend:
//   GET  /api/events/{eventId}/seat-map?userId=…                 the seats of an event
//   POST /api/participants/{id}/seats/hold     { eventId, seatIds }   10-minute hold
//   POST /api/participants/{id}/seats/release  { eventId, seatIds }   give seats back
//   POST /api/participants/{id}/seats/book     { eventId }            held seats -> booking
//   GET/PUT /api/organizers/{id}/events/{eventId}/seat-map            organizer on/off
import { api } from "./api"
import { getSession, requireSession } from "./authService"
import { toBooking } from "./mappers"

// Seat status letters sent by the backend.
export const SEAT = {
  AVAILABLE: "A",
  HELD: "H", // someone else is holding it
  BOOKED: "B",
  MINE: "M", // in my 10-minute hold
  MY_BOOKED: "Y",
}

/** Backend answer -> { enabled, perRow, zones, rows, seats: [{ id, zoneId, row, rowLabel, number, status }] } */
function toSeatMap(map) {
  if (!map?.enabled) return { enabled: false }
  return {
    enabled: true,
    layout: map.layout,
    perRow: map.seatsPerRow,
    cols: map.cols ?? null, // set when the organizer drew the layout on a grid
    holdSeconds: map.holdSeconds,
    secondsLeft: map.mySecondsLeft ?? null,
    zones: map.zones.map((zone) => ({ id: zone.ticketCategoryId, name: zone.name, price: Number(zone.price) })),
    rows: map.rows,
    seats: map.seats.map(([id, zoneId, row, number, status, col]) => ({
      id,
      zoneId,
      row,
      rowLabel: map.rows[row],
      number,
      status,
      col: col ?? null,
    })),
  }
}

export async function getSeatMap(eventId) {
  const session = getSession()
  const who = session ? `?userId=${encodeURIComponent(session.id)}` : ""
  return toSeatMap(await api(`/api/events/${encodeURIComponent(eventId)}/seat-map${who}`))
}

function participantPath() {
  const session = requireSession("PARTICIPANT")
  return `/api/participants/${session.id}/seats`
}

export async function holdSeats(eventId, seatIds) {
  return toSeatMap(await api(`${participantPath()}/hold`, { method: "POST", body: { eventId, seatIds } }))
}

export async function releaseSeats(eventId, seatIds = []) {
  return toSeatMap(await api(`${participantPath()}/release`, { method: "POST", body: { eventId, seatIds } }))
}

export async function bookSeats(eventId) {
  return toBooking(await api(`${participantPath()}/book`, { method: "POST", body: { eventId } }))
}

/* ---------- organizer (Create event page) ---------- */

function organizerSeatPath(eventId) {
  const session = requireSession("ORGANIZER")
  return `/api/organizers/${session.id}/events/${encodeURIComponent(eventId)}/seat-map`
}

/*
 * The organizer's drawn layout, as sent to / from the backend:
 * {
 *   enabled: true,
 *   rows: 10, cols: 23,                 grid size (walkways included)
 *   aisleCols: [7, 15], aisleRows: [4], walkway columns / rows (0-based)
 *   sections: ["Front Stalls", "Balcony"],   ticket type names
 *   grid: ["0000000.0000000.0000000", …]      one text per row: a digit = section number, "." = no seat
 * }
 */

/** The saved layout of an event, or { enabled: false }. */
export async function getSeatMapSettings(eventId) {
  return api(organizerSeatPath(eventId))
}

export async function saveSeatMapSettings(eventId, layout) {
  return api(organizerSeatPath(eventId), { method: "PUT", body: layout })
}
