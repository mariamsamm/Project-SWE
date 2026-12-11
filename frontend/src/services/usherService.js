// Ushers dashboard, through the backend (package com.eventsapp.usher):
//   GET  /api/ushers/{usherId}/events                       events this usher works at
//   POST /api/ushers/{usherId}/events/{eventId}/scan        { qrData } -> scan result
//   GET  /api/ushers/{usherId}/events/{eventId}/check-ins   who came in, newest first
//   GET  /api/ushers/{usherId}/events/{eventId}/stats       numbers for one event
//   GET  /api/ushers/{usherId}/stats                        numbers for all my events
import { api } from "./api"
import { requireSession } from "./authService"

function base() {
  return `/api/ushers/${requireSession("USHER").id}`
}

export function listMyUsherEvents() {
  return api(`${base()}/events`)
}

export function getEventStats(eventId) {
  return api(`${base()}/events/${eventId}/stats`)
}

export function getAllStats() {
  return api(`${base()}/stats`)
}

export function listCheckIns(eventId) {
  return api(`${base()}/events/${eventId}/check-ins`)
}

/**
 * Sends what the camera (or the text box) read. The backend finds the EH-XXXX-XXXX code inside it.
 * A refused ticket comes back with an error status (404, 409, 410) but still with the full
 * scan result in the body, so the result is returned in both cases.
 */
export async function scanTicket(eventId, qrData) {
  try {
    return await api(`${base()}/events/${eventId}/scan`, { method: "POST", body: { qrData } })
  } catch (error) {
    if (error.data?.outcome) return error.data
    throw error
  }
}

/** How each scan result looks at the door: colour, icon and title. */
export const OUTCOMES = {
  VALID: { tone: "ok", icon: "✓", title: "Valid ticket" },
  ALREADY_USED: { tone: "bad", icon: "×", title: "Already scanned" },
  INVALID: { tone: "bad", icon: "×", title: "Not a valid ticket" },
  CANCELLED: { tone: "bad", icon: "×", title: "Ticket cancelled" },
  WRONG_EVENT: { tone: "orange", icon: "!", title: "Ticket is for another event" },
  NOT_CONFIRMED: { tone: "orange", icon: "!", title: "Booking not confirmed" },
}

/** "Standard Admission × 2, VIP × 1" */
export function ticketTypesText(ticketTypes) {
  return (ticketTypes ?? []).map((line) => `${line.ticketType} × ${line.quantity}`).join(", ")
}
