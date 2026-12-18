// UNIT TESTS - "Manage event" and check-in (manageEventService.js).
import { describe, expect, it } from "vitest"
import {
  checkInByCode,
  normalizeCode,
  registrationsToCsv,
  summarize,
  validateValue,
} from "../../services/manageEventService"
import { loginAs, mockBackend, sentBody } from "../helpers"

const row = (status, quantity, checkedInAt = null) => ({ status, quantity, checkedInAt })

describe("summarize (seat counters on the Manage event page)", () => {
  it("counts approved + pending seats and the seats left", () => {
    const rows = [row("APPROVED", 2, "2026-12-14T19:00:00"), row("APPROVED", 3), row("PENDING", 1), row("REJECTED", 4)]

    expect(summarize(rows, 10)).toEqual({
      approved: 5,
      pending: 1,
      rejected: 4,
      checkedIn: 2,
      registered: 6,
      seatsLeft: 4,
    })
  })

  it("seats left never goes below 0", () => {
    expect(summarize([row("APPROVED", 12)], 10).seatsLeft).toBe(0)
  })
})

describe("normalizeCode (typed or scanned ticket codes)", () => {
  it.each([
    ["eh-3f2a-91c0", "EH-3F2A-91C0"],
    ["EH 3F2A 91C0", "EH-3F2A-91C0"],
    ["3f2a91c0", "EH-3F2A-91C0"],
    ["https://eventhub.app/?page=ticket-check&code=EH-3F2A-91C0", "EH-3F2A-91C0"],
  ])("%s -> %s", (input, expected) => {
    expect(normalizeCode(input)).toBe(expected)
  })

  it("leaves a code of the wrong length as typed (upper case)", () => {
    expect(normalizeCode(" abc ")).toBe("ABC")
  })
})

describe("checkInByCode (door scanner answers)", () => {
  it("OK when the backend accepts the ticket", async () => {
    loginAs("ORGANIZER", 7)
    const fetchMock = mockBackend({ id: 9, eventId: 1, status: "CONFIRMED", items: [], ticketCode: "EH-3F2A-91C0" })

    const answer = await checkInByCode(1, "eh-3f2a-91c0")

    expect(answer.result).toBe("OK")
    expect(answer.registration.status).toBe("APPROVED")
    expect(sentBody(fetchMock)).toEqual({ ticketCode: "EH-3F2A-91C0" })
  })

  it.each([
    [404, "Ticket code not found.", "INVALID"],
    [409, "This ticket was already used at 2026-12-14T19:00.", "ALREADY"],
    [409, "This ticket is for another event.", "WRONG_EVENT"],
    [409, "This ticket is not confirmed (status: PENDING).", "NOT_APPROVED"],
  ])("HTTP %i \"%s\" -> %s", async (status, message, result) => {
    loginAs("ORGANIZER", 7)
    mockBackend({ message }, status)

    expect((await checkInByCode(1, "EH-3F2A-91C0")).result).toBe(result)
  })
})

describe("registration form answers and CSV export", () => {
  it("validateValue checks required, number and select fields", () => {
    expect(validateValue({ label: "Phone", type: "text", required: true }, "  ")).toBe("Phone is required.")
    expect(validateValue({ label: "Age", type: "number", required: false }, "abc")).toBe("Age must be a number.")
    expect(validateValue({ label: "Size", type: "select", options: ["S", "M"] }, "XL")).toMatch(/Choose one/)
    expect(validateValue({ label: "Size", type: "select", options: ["S", "M"] }, "M")).toBe("")
  })

  it("the CSV quotes cells and blocks spreadsheet formulas", () => {
    const csv = registrationsToCsv(
      [{ name: '=HYPERLINK("x")', email: "a@b.com", ticketName: "VIP", quantity: 1, status: "APPROVED", createdAt: "2026-12-01" }],
      []
    )
    const [header, line] = csv.split("\r\n")

    expect(header.startsWith('"Name","Email"')).toBe(true)
    expect(line.startsWith(`"'=HYPERLINK(""x"")"`)).toBe(true)
  })
})
