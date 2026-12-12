import { useEffect, useState } from "react"
import { getCalendarLinks, ticketPdfUrl } from "../services/ticketService"
import "./TicketActions.css"

/**
 * E-ticket buttons on the My ticket page (only for CONFIRMED bookings):
 * PDF ticket and "Add to calendar" (Google link + .ics file for Apple / Outlook).
 */
function TicketActions({ userId, registrationId }) {
  const [calendar, setCalendar] = useState(null)

  useEffect(() => {
    let active = true
    getCalendarLinks(userId, registrationId)
      .then((links) => active && setCalendar(links))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [userId, registrationId])

  return (
    <div className="ticket-actions" aria-label="E-ticket">
      <div className="ticket-actions__row">
        <a className="btn-primary" href={ticketPdfUrl(userId, registrationId, true)} download>
          Download PDF ticket
        </a>
        <a className="btn-secondary" href={ticketPdfUrl(userId, registrationId)} target="_blank" rel="noreferrer">
          Open PDF
        </a>
      </div>

      <div className="ticket-actions__row" aria-label="Add to calendar">
        {calendar ? (
          <>
            <a className="btn-secondary" href={calendar.googleCalendarUrl} target="_blank" rel="noreferrer">
              Add to Google Calendar
            </a>
            <a className="btn-secondary" href={calendar.icsUrl} download>
              Apple / Outlook (.ics)
            </a>
          </>
        ) : (
          <span className="ticket-actions__muted">Loading calendar links…</span>
        )}
      </div>
    </div>
  )
}

export default TicketActions
