// UNIT TESTS - converting backend JSON into what the pages show (mappers.js).
import { describe, expect, it } from "vitest"
import { toBooking, toEvent, toRow, toUser } from "../../services/mappers"

const backendEvent = {
  id: 1,
  organizerId: 7,
  organizerName: "Ahmed Khaled",
  organizationName: "NU Music Club",
  name: "Cairo Jazz Night",
  categoryName: "Concerts",
  about: "Live jazz",
  imagePath: "/images/jazz.jpg",
  startDateTime: "2026-12-23T19:00:00",
  venue: { name: "Zed Park", location: "Sheikh Zayed" },
  capacity: 120,
  seatsLeft: 85,
  status: "PUBLISHED",
  registrationOpen: true,
  tickets: [
    { id: 11, name: "General", price: "100.00", capacity: 100, seatsLeft: 70, paused: false },
    { id: 12, name: "VIP", price: "400.00", capacity: 20, seatsLeft: 15, maxPerOrder: 4 },
  ],
}

const backendBooking = {
  id: 9,
  eventId: 1,
  eventName: "Cairo Jazz Night",
  userId: 20,
  participantName: "Layla Shaheen",
  status: "CONFIRMED",
  ticketCode: "EH-3F2A-91C0",
  totalAmount: "600.00",
  items: [
    { ticketCategoryId: 11, ticketName: "General", quantity: 2, unitPrice: "100.00" },
    { ticketCategoryId: 12, ticketName: "VIP", quantity: 1, unitPrice: "400.00" },
  ],
}

describe("toEvent", () => {
  it("maps the backend names to the page names", () => {
    const event = toEvent(backendEvent)

    expect(event.title).toBe("Cairo Jazz Night")
    expect(event.organizerName).toBe("NU Music Club") // the organization wins over the person
    expect(event.location).toBe("Zed Park")
    expect(event.address).toBe("Sheikh Zayed")
    expect(event.category).toBe("Concerts")
  })

  it("works out how many seats are taken", () => {
    expect(toEvent(backendEvent).registrations).toBe(35)
  })

  it("turns prices into numbers and fills the optional ticket settings", () => {
    const [general, vip] = toEvent(backendEvent).ticketCategories

    expect(general.price).toBe(100)
    expect(general.available).toBe(70)
    expect(general.maxPerOrder).toBeNull()
    expect(vip.maxPerOrder).toBe(4)
    expect(vip.paused).toBe(false)
  })

  it("returns null for no event", () => {
    expect(toEvent(null)).toBeNull()
  })
})

describe("toBooking / toRow", () => {
  it("toBooking adds up the tickets and the total", () => {
    const booking = toBooking(backendBooking)

    expect(booking.quantity).toBe(3)
    expect(booking.total).toBe(600)
    expect(booking.items[1]).toEqual({ categoryId: 12, name: "VIP", price: 400, quantity: 1 })
  })

  it("toRow shows CONFIRMED as APPROVED on the organizer's table", () => {
    const row = toRow(backendBooking)

    expect(row.status).toBe("APPROVED")
    expect(row.ticketName).toBe("General, VIP")
    expect(row.name).toBe("Layla Shaheen")
  })
})

describe("toUser", () => {
  it("maps the account and marks deactivated users as suspended", () => {
    const user = toUser({ id: 20, fullName: "Layla Shaheen", email: "l@eventhub.com", role: "PARTICIPANT", active: false })

    expect(user.name).toBe("Layla Shaheen")
    expect(user.suspended).toBe(true)
  })

  it("uses PARTICIPANT when no role is sent", () => {
    expect(toUser({ id: 1, fullName: "A" }).role).toBe("PARTICIPANT")
  })
})
