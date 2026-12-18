// UNIT TESTS - admin review rules (adminService.js). The backend is faked with a fetch mock.
import { describe, expect, it } from "vitest"
import { MIN_FEEDBACK, reviewEvent, setUserRole, validateEvent } from "../../services/adminService"
import { loginAs, mockBackend, sentBody } from "../helpers"

const DAY = 24 * 60 * 60 * 1000

function goodEvent() {
  const start = Date.now() + 10 * DAY
  return {
    title: "Cairo Jazz Night",
    description: "An evening of live jazz with three local bands and food trucks.",
    location: "Zed Park",
    startDate: new Date(start).toISOString(),
    endDate: new Date(start + 3 * 60 * 60 * 1000).toISOString(),
    registrationDeadline: new Date(start - DAY).toISOString(),
    capacity: 200,
    imageUrl: "/cover.png",
    ticketCategories: [{ capacity: 150 }, { capacity: 50 }],
  }
}

const failed = (checks) => checks.filter((check) => !check.ok).map((check) => check.label)

describe("validateEvent (automatic checks shown before the admin decides)", () => {
  it("passes every check for a complete event", () => {
    expect(failed(validateEvent(goodEvent()))).toEqual([])
  })

  it("flags tickets that don't add up to the capacity", () => {
    const event = { ...goodEvent(), capacity: 201 }
    expect(failed(validateEvent(event))).toEqual(["Tickets match the capacity"])
  })

  it("flags an event that ends before it starts", () => {
    const event = goodEvent()
    event.endDate = new Date(new Date(event.startDate).getTime() - 1).toISOString()
    expect(failed(validateEvent(event))).toContain("Ends after it starts")
  })

  it("flags a registration deadline after the start", () => {
    const event = goodEvent()
    event.registrationDeadline = new Date(new Date(event.startDate).getTime() + 1).toISOString()
    expect(failed(validateEvent(event))).toContain("Registration closes before the start")
  })

  it("marks the cover image check as optional", () => {
    const checks = validateEvent({ ...goodEvent(), imageUrl: "" })
    const image = checks.find((check) => check.label === "Has a cover image")
    expect(image.ok).toBe(false)
    expect(image.optional).toBe(true)
  })
})

describe("reviewEvent (approve / request changes / reject)", () => {
  it("approving sends POST .../approve with no note required", async () => {
    loginAs("ADMIN", 1)
    const fetchMock = mockBackend({ id: 5, status: "PUBLISHED" })

    await reviewEvent(5, "APPROVED", "  ")

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/admin\/1\/events\/5\/approve$/)
    expect(fetchMock.mock.calls[0][1].method).toBe("POST")
    expect(sentBody(fetchMock)).toEqual({ feedback: null })
  })

  it(`rejecting needs a reason of at least ${MIN_FEEDBACK} characters (boundary)`, async () => {
    loginAs("ADMIN", 1)
    const fetchMock = mockBackend({})

    await expect(reviewEvent(5, "REJECTED", "Too short")).rejects.toThrow(/why/) // 9 characters
    expect(fetchMock).not.toHaveBeenCalled()

    await reviewEvent(5, "REJECTED", "Too short.") // 10 characters
    expect(fetchMock.mock.calls[0][0]).toMatch(/\/reject$/)
  })

  it("requesting changes calls the request-revision endpoint", async () => {
    loginAs("ADMIN", 1)
    const fetchMock = mockBackend({})

    await reviewEvent(5, "REVISION_REQUIRED", "Please lower the VIP price.")

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/request-revision$/)
  })

  it("refuses an unknown decision", async () => {
    loginAs("ADMIN", 1)
    await expect(reviewEvent(5, "MAYBE", "")).rejects.toThrow("Choose a decision first.")
  })

  it("a non-admin cannot review", async () => {
    loginAs("ORGANIZER", 7)
    await expect(reviewEvent(5, "APPROVED", "")).rejects.toThrow("Your account can't do this.")
  })
})

describe("setUserRole", () => {
  it("an admin cannot change their own role", async () => {
    loginAs("ADMIN", 1)
    await expect(setUserRole(1, "ORGANIZER", { id: 1 })).rejects.toThrow("own role")
  })

  it("a user can only be made an organizer or an usher", async () => {
    loginAs("ADMIN", 1)
    await expect(setUserRole(20, "ADMIN", { id: 1 })).rejects.toThrow(/organizer or an usher/)
  })
})
