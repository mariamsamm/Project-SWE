// The QR code on a ticket is a link to the ticket check page, so any phone camera can open it:
//   https://<site>/?page=ticket-check&code=EH-ABCD-1234
// The organizer's check-in scanner reads the code back out of that link.

// VITE_SITE_URL lets a local copy print QR codes that point to the live site (phones can't open localhost).
const SITE_URL = (import.meta.env?.VITE_SITE_URL || window.location.origin).replace(/\/$/, "")

export function ticketCheckUrl(ticketCode) {
  return `${SITE_URL}/?page=ticket-check&code=${encodeURIComponent(ticketCode)}`
}

/** Scanned text -> ticket code. Works for the new link and for old QR codes that hold only the code. */
export function codeFromScan(text) {
  const value = String(text ?? "").trim()
  if (/^https?:\/\//i.test(value)) {
    try {
      return new URL(value).searchParams.get("code") ?? value
    } catch {
      return value
    }
  }
  return value
}
