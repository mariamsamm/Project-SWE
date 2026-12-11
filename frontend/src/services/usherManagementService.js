// Managing ushers (package com.eventsapp.usher, UsherManagementController):
//   Admin:     GET  /api/admin/{adminId}/ushers                      all ushers
//              POST /api/admin/{adminId}/ushers                      create an usher account
//              POST /api/admin/{adminId}/ushers/promote/{userId}     turn a participant into an usher
//   Organizer: GET    /api/organizers/{id}/ushers                    all ushers, to pick from
//              GET    /api/organizers/{id}/events/{eventId}/ushers   ushers of one event
//              POST   /api/organizers/{id}/events/{eventId}/ushers/{usherId}   assign
//              DELETE /api/organizers/{id}/events/{eventId}/ushers/{usherId}   remove
// An usher looks like { id, fullName, email, phone, active, eventIds }.
import { api } from "./api"
import { normalizeEmail, requireSession, validateSignup } from "./authService"

const admin = () => `/api/admin/${requireSession("ADMIN").id}`
const organizer = () => `/api/organizers/${requireSession("ORGANIZER").id}`

/* ---------- admin ---------- */

export function listUshers() {
  return api(`${admin()}/ushers`)
}

/** Ushers made by the admin can log in at once (no email code). */
export async function createUsher(values) {
  // Same rules as sign up, except the date of birth (ushers don't need one).
  const errors = validateSignup({ ...values, name: values.fullName, dateOfBirth: "2000-01-01" })
  if (Object.keys(errors).length > 0) {
    const error = new Error("Please fix the highlighted fields.")
    error.fieldErrors = { ...errors, fullName: errors.name }
    throw error
  }
  return api(`${admin()}/ushers`, {
    method: "POST",
    body: {
      fullName: values.fullName.trim(),
      email: normalizeEmail(values.email),
      phone: values.phone?.trim() || null,
      password: values.password,
      confirmPassword: values.confirmPassword,
    },
  })
}

/** Only verified participants can become ushers. */
export function promoteToUsher(userId) {
  return api(`${admin()}/ushers/promote/${userId}`, { method: "POST" })
}

/* ---------- organizer ---------- */

export function listAvailableUshers() {
  return api(`${organizer()}/ushers`)
}

export function listEventUshers(eventId) {
  return api(`${organizer()}/events/${eventId}/ushers`)
}

export function assignUsher(eventId, usherId) {
  return api(`${organizer()}/events/${eventId}/ushers/${usherId}`, { method: "POST" })
}

export function removeUsher(eventId, usherId) {
  return api(`${organizer()}/events/${eventId}/ushers/${usherId}`, { method: "DELETE" })
}
