// UNIT TESTS - organizer event rules (organizerService.js): status shown, who can edit, submit and cancel.
import { describe, expect, it } from "vitest"
import {
  canCancelEvent,
  canEditEvent,
  canSubmitForReview,
  cancelEvent,
  effectiveStatus,
  getOrganizerEvent,
  submitForReview,
} from "../../services/organizerService"
import { loginAs, mockBackend } from "../helpers"

const future = new Date(Date.now() + 86400000).toISOString()
const past = new Date(Date.now() - 86400000).toISOString()

describe("effectiveStatus", () => {
  it("a published event that has ended is shown as COMPLETED", () => {
    expect(effectiveStatus({ status: "PUBLISHED", endDate: past })).toBe("COMPLETED")
  })

  it("a published event that has not ended stays PUBLISHED", () => {
    expect(effectiveStatus({ status: "PUBLISHED", endDate: future })).toBe("PUBLISHED")
  })

  it("other statuses are shown as they are", () => {
    expect(effectiveStatus({ status: "DRAFT", endDate: past })).toBe("DRAFT")
  })
})

describe("canEditEvent / canSubmitForReview", () => {
  it.each(["DRAFT", "REVISION_REQUIRED"])("%s can be edited and submitted", (status) => {
    expect(canEditEvent({ status })).toBe(true)
    expect(canSubmitForReview({ status })).toBe(true)
  })

  it.each(["PENDING_REVIEW", "PUBLISHED", "REJECTED", "CANCELLED"])("%s cannot be edited", (status) => {
    expect(canEditEvent({ status })).toBe(false)
    expect(canSubmitForReview({ status })).toBe(false)
  })
})

describe("cancelling an event (admin only)", () => {
  const live = { status: "PUBLISHED", endDate: future }

  it("an organizer cannot take a published event down", async () => {
    loginAs("ORGANIZER", 7)
    expect(canCancelEvent(live)).toBe(false)
    await expect(cancelEvent()).rejects.toThrow(/Only an admin/)
  })

  it("an admin can take a running published event down, but not a finished one", () => {
    loginAs("ADMIN", 1)
    expect(canCancelEvent(live)).toBe(true)
    expect(canCancelEvent({ status: "PUBLISHED", endDate: past })).toBe(false)
  })
})

describe("talking to the backend", () => {
  it("submitForReview posts to the organizer's submit endpoint", async () => {
    loginAs("ORGANIZER", 7)
    const fetchMock = mockBackend({ id: 3, name: "Expo", status: "PENDING_REVIEW", tickets: [], venue: null })

    const event = await submitForReview(3)

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/organizers\/7\/events\/3\/submit$/)
    expect(event.status).toBe("PENDING_REVIEW")
  })

  it("getOrganizerEvent returns null when the event doesn't exist (404)", async () => {
    loginAs("ORGANIZER", 7)
    mockBackend({ message: "Event 99 was not found." }, 404)

    expect(await getOrganizerEvent(99)).toBeNull()
  })

  it("an admin opens events through the admin endpoint", async () => {
    loginAs("ADMIN", 1)
    const fetchMock = mockBackend({ id: 3, name: "Expo", status: "PUBLISHED", tickets: [] })

    await getOrganizerEvent(3)

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/admin\/1\/events\/3$/)
  })
})
