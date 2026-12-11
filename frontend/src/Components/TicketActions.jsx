import { useEffect, useState } from "react"
import { emailTicket, getCalendarLinks, ticketPdfUrl } from "../services/ticketService"
import "./TicketActions.css"

/**
 * E-ticket buttons on the My ticket page (only for CONFIRMED bookings):
 * PDF ticket, "Add to calendar" (Google link + .ics file for Apple / Outlook) and "Email me my ticket".
 */
function TicketActions({ userId, registrationId }) {
  const [calendar, setCalendar] = useState(null)
  const [sending, setSending] = useState(false)
  const [note, setNote] = useState(null)

  useEffect(() => {
    let active = true
    getCalendarLinks(userId, registrationId)
      .then((links) => active && setCalendar(links))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [userId, registrationId])

  async function sendEmail() {
    setSending(true)
    setNote(null)
    try {
      const answer = await emailTicket(userId, registrationId)
      setNote({ ok: answer.sent, text: answer.message || (answer.sent ? `Sent to ${answer.to}.` : "The email could not be sent.") })
    } catch (caught) {
      setNote({ ok: false, text: caught.message })
    } finally {
      setSending(false)
    }
  }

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

      <div className="ticket-actions__row">
        <button type="button" className="btn-secondary" disabled={sending} onClick={sendEmail}>
          {sending ? "Sending…" : "Email me my ticket"}
        </button>
      </div>
      {note && (
        <p className={note.ok ? "ticket-actions__note is-ok" : "ticket-actions__note is-bad"} role="status">
          {note.text}
        </p>
      )}
    </div>
  )
}

export default TicketActions
