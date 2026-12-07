import { api } from "./api"

// User history (the backend saves one row per action automatically):
//   GET /api/users/{id}/history                       my activity
//   GET /api/admin/{adminId}/history[?userId=]        admin: everybody, or one user
// Optional query: action (e.g. LOGIN), page (starts at 0), size (max 100). Newest first.

/** Readable names for the action codes the backend saves. */
export const ACTION_LABELS = {
  SIGNUP: "Signed up",
  LOGIN: "Logged in",
  LOGIN_FAILED: "Failed login",
  PROFILE_UPDATED: "Profile updated",
  REGISTERED_FOR_EVENT: "Booked an event",
  CANCELLED_REGISTRATION: "Cancelled a booking",
  EVENT_CREATED: "Created an event",
  EVENT_UPDATED: "Edited an event",
  EVENT_SUBMITTED: "Sent an event for review",
  EVENT_DELETED: "Deleted an event",
  EVENT_UNPUBLISHED: "Unpublished an event",
  EVENT_APPROVED: "Approved an event",
  EVENT_REJECTED: "Rejected an event",
  EVENT_REVISION_REQUESTED: "Asked for changes",
  REGISTRATION_APPROVED: "Approved a booking",
  REGISTRATION_REJECTED: "Rejected a booking",
  CHECKED_IN_ATTENDEE: "Checked someone in",
  ORGANIZER_CREATED: "Added an organizer",
  USER_ACTIVATION_CHANGED: "Suspended or reactivated a user",
  NOTIFICATIONS_MARKED_READ: "Read notifications",
  VIEWED_EVENT: "Viewed an event",
  VIEWED_MY_TICKETS: "Viewed my tickets",
  VIEWED_MY_EVENTS: "Viewed my events",
  VIEWED_NOTIFICATIONS: "Viewed notifications",
  VIEWED_EVENT_REGISTRATIONS: "Viewed bookings",
  VIEWED_EVENTS_FOR_REVIEW: "Viewed events to review",
  VIEWED_EVENT_REVIEWS: "Viewed reviews",
  VIEWED_ORGANIZERS: "Viewed organizers",
  VIEWED_USERS: "Viewed users",
  VIEWED_REPORTS: "Viewed reports",
  VIEWED_STATS: "Viewed stats",
  OTHER_ACTION: "Other",
}

export function actionLabel(action) {
  return ACTION_LABELS[action] ?? action.replaceAll("_", " ").toLowerCase()
}

/** Builds "?action=LOGIN&page=0&size=20", skipping empty values. */
function query(params) {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== null && value !== undefined && value !== "") search.set(key, value)
  }
  const text = search.toString()
  return text ? `?${text}` : ""
}

/** Returns { items, page, size, totalItems, totalPages }. */
export function getMyHistory(userId, { action, page = 0, size = 20 } = {}) {
  return api(`/api/users/${userId}/history${query({ action, page, size })}`)
}

/** Admin only. Leave userId empty to see everybody. */
export function getAllHistory(adminId, { userId, action, page = 0, size = 20 } = {}) {
  return api(`/api/admin/${adminId}/history${query({ userId, action, page, size })}`)
}
