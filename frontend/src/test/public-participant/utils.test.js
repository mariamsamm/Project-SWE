// UNIT TESTS - small helpers used by the public and participant pages:
// page links, safe login redirects, ticket QR links, dates sent to the backend, picture URLs.
import { describe, expect, it } from "vitest"
import { API_URL, imageUrl, toBackendDate } from "../../services/api"
import { STATUS_LABELS, formatShortDate } from "../../utils/format"
import { pageUrl, safeNext } from "../../utils/navigation"
import { codeFromScan, ticketCheckUrl } from "../../utils/ticketLink"

describe("pageUrl", () => {
  it("builds the ?page= links the site uses", () => {
    expect(pageUrl("login")).toBe("/?page=login")
    expect(pageUrl("ticket", { id: "r-123" })).toBe("/?page=ticket&id=r-123")
  })
})

describe("safeNext (where to go after logging in)", () => {
  it("allows a page on this site", () => {
    expect(safeNext("/?page=registrations")).toBe("/?page=registrations")
  })

  it.each(["https://evil.com", "//evil.com", "/\\evil.com", "javascript:alert(1)", null, 42])(
    "blocks %s and goes home instead",
    (value) => {
      expect(safeNext(value)).toBe("/")
    }
  )
})

describe("ticket QR links", () => {
  it("the QR link opens the ticket check page with the code", () => {
    expect(ticketCheckUrl("EH-3F2A-91C0")).toMatch(/\/\?page=ticket-check&code=EH-3F2A-91C0$/)
  })

  it("reads the code back out of a scanned link", () => {
    expect(codeFromScan(ticketCheckUrl("EH-3F2A-91C0"))).toBe("EH-3F2A-91C0")
  })

  it("old QR codes that hold only the code still work", () => {
    expect(codeFromScan("  EH-3F2A-91C0 ")).toBe("EH-3F2A-91C0")
    expect(codeFromScan(null)).toBe("")
  })
})

describe("api helpers", () => {
  it("toBackendDate sends local time with no time zone", () => {
    expect(toBackendDate("2026-12-23T12:05")).toBe("2026-12-23T12:05:00")
    expect(toBackendDate("")).toBeNull()
  })

  it("imageUrl points uploaded pictures at the backend and keeps the rest", () => {
    expect(imageUrl("/uploads/cover.png")).toBe(`${API_URL}/uploads/cover.png`)
    expect(imageUrl("/images/concert.jpg")).toBe("/images/concert.jpg")
    expect(imageUrl(null)).toBe("")
  })
})

describe("format", () => {
  it("shows friendly words for every booking status", () => {
    expect(STATUS_LABELS.PENDING).toBe("Awaiting approval")
    expect(STATUS_LABELS.CONFIRMED).toBe("Confirmed")
  })

  it("shows dates in Cairo time", () => {
    expect(formatShortDate("2026-12-31T23:30:00Z")).toBe("1 Jan 2027")
  })
})
