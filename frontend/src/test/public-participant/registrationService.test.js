// UNIT TESTS - booking tickets and "My tickets" (registrationService.js).
import { describe, expect, it } from "vitest"
import {
  MAX_TICKETS_PER_BOOKING,
  cancelMyRegistration,
  checkTicket,
  createRegistration,
} from "../../services/registrationService"
import { mockBackend, sentBody } from "../helpers"

const event = {
  id: 1,
  ticketCategories: [
    { id: 11, name: "General" },
    { id: 12, name: "VIP" },
  ],
}
const user = { id: 20 }
const savedBooking = {
  id: 9,
  eventId: 1,
  status: "CONFIRMED",
  ticketCode: "EH-3F2A-91C0",
  totalAmount: "300.00",
  items: [{ ticketCategoryId: 11, ticketName: "General", quantity: 3, unitPrice: "100.00" }],
}

describe("createRegistration", () => {
  it("sends only the ticket types with a quantity", async () => {
    const fetchMock = mockBackend(savedBooking)

    const booking = await createRegistration({ event, user, quantities: { 11: 3, 12: 0 } })

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/participants\/20\/registrations$/)
    expect(sentBody(fetchMock)).toEqual({ eventId: 1, items: [{ ticketCategoryId: 11, quantity: 3 }] })
    expect(booking).toMatchObject({ id: 9, quantity: 3, total: 300, ticketCode: "EH-3F2A-91C0" })
  })

  it("asks a visitor to sign in first", async () => {
    await expect(createRegistration({ event, user: null, quantities: { 11: 1 } })).rejects.toThrow(/sign in/)
  })

  it("refuses a booking with no tickets", async () => {
    const fetchMock = mockBackend(savedBooking)

    await expect(createRegistration({ event, user, quantities: {} })).rejects.toThrow("Choose at least one ticket.")
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it(`boundary: ${MAX_TICKETS_PER_BOOKING} tickets is OK, ${MAX_TICKETS_PER_BOOKING + 1} is refused`, async () => {
    mockBackend(savedBooking)

    await expect(createRegistration({ event, user, quantities: { 11: 6, 12: 4 } })).resolves.toBeTruthy()
    await expect(createRegistration({ event, user, quantities: { 11: 6, 12: 5 } })).rejects.toThrow(/at most 10/)
  })

  it("shows the backend's message when the tickets are sold out", async () => {
    mockBackend({ message: 'Not enough "General" tickets left (2 left).' }, 409)

    await expect(createRegistration({ event, user, quantities: { 11: 3 } })).rejects.toThrow(/2 left/)
  })
})

describe("my tickets", () => {
  it("cancelling posts to the cancel endpoint", async () => {
    const fetchMock = mockBackend({ ...savedBooking, status: "CANCELLED" })

    const booking = await cancelMyRegistration(9, 20)

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/participants\/20\/registrations\/9\/cancel$/)
    expect(fetchMock.mock.calls[0][1].method).toBe("POST")
    expect(booking.status).toBe("CANCELLED")
  })

  it("the public ticket check encodes the code in the URL", async () => {
    const fetchMock = mockBackend({ valid: true })

    await checkTicket("EH-3F2A/91C0")

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/public\/tickets\/EH-3F2A%2F91C0$/)
  })
})
