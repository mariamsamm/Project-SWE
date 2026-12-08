import { useEffect, useState } from "react"
import { checkTicket } from "../services/registrationService"
import { formatEventDate, formatPrice } from "../utils/format"
import { pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./TicketCheckPage.css"

/** What the big banner says for each ticket status. */
function verdict(ticket) {
  if (ticket.valid) {
    return {
      tone: "good",
      icon: "✓",
      title: ticket.checkedInAt ? "Ticket used – welcome in!" : "Valid ticket",
      text: ticket.paid ? `Paid ${formatPrice(ticket.totalAmount)}` : "Free ticket – nothing to pay",
    }
  }
  if (ticket.status === "PENDING") {
    return { tone: "wait", icon: "…", title: "Waiting for approval", text: "The organizer hasn't confirmed this booking yet." }
  }
  return {
    tone: "bad",
    icon: "✕",
    title: ticket.status === "CANCELLED" ? "This ticket was cancelled" : "This ticket was rejected",
    text: "It can't be used to enter the event.",
  }
}

/**
 * ?page=ticket-check&code=EH-ABCD-1234 — opened by scanning the QR code on a ticket.
 * Shows whether the ticket is valid and paid, what it is for, and (after check-in) a link to rate the event.
 */
function TicketCheckPage({ code }) {
  const [ticket, setTicket] = useState(null)
  const [status, setStatus] = useState(code ? "loading" : "missing")

  useEffect(() => {
    if (!code) return
    let active = true
    checkTicket(code)
      .then((data) => {
        if (!active) return
        setTicket(data)
        setStatus("ready")
      })
      .catch(() => active && setStatus("not-found"))
    return () => {
      active = false
    }
  }, [code])

  if (status === "loading") {
    return (
      <main className="account-page ticket-check">
        <p role="status">Checking the ticket…</p>
      </main>
    )
  }

  if (status !== "ready") {
    return (
      <main className="account-page ticket-check">
        <div className="ticket-check__banner ticket-check__banner--bad" role="alert">
          <span className="ticket-check__icon" aria-hidden="true">✕</span>
          <div>
            <h1>Ticket not found</h1>
            <p>{code ? `No ticket has the code ${code}.` : "This link has no ticket code."}</p>
          </div>
        </div>
      </main>
    )
  }

  const result = verdict(ticket)

  return (
    <main className="account-page ticket-check">
      <div className={`ticket-check__banner ticket-check__banner--${result.tone}`} role="status">
        <span className="ticket-check__icon" aria-hidden="true">{result.icon}</span>
        <div>
          <h1>{result.title}</h1>
          <p>{result.text}</p>
        </div>
      </div>

      <article className="ticket-card">
        <div className="ticket-card__top">
          <h2>{ticket.eventName}</h2>
        </div>
        <dl className="ticket-card__details">
          <dt>Ticket holder</dt>
          <dd>{ticket.holderName}</dd>
          {ticket.eventStart && (
            <>
              <dt>Date and time</dt>
              <dd>{formatEventDate(ticket.eventStart)} · Cairo time</dd>
            </>
          )}
          {ticket.venueName && (
            <>
              <dt>Location</dt>
              <dd>{ticket.venueName}</dd>
            </>
          )}
          <dt>Tickets</dt>
          <dd>{ticket.items.map((item) => `${item.quantity} × ${item.ticketName}`).join(", ")}</dd>
          <dt>Ticket code</dt>
          <dd className="ticket-code">{ticket.ticketCode}</dd>
          {ticket.checkedInAt && (
            <>
              <dt>Checked in</dt>
              <dd>{formatEventDate(ticket.checkedInAt)}</dd>
            </>
          )}
        </dl>
      </article>

      {ticket.valid && (
        <section className="ticket-check__feedback" aria-label="Feedback">
          {ticket.canGiveFeedback ? (
            <>
              <h2>How was it?</h2>
              <p>You attended this event, so you can rate it and its organizer.</p>
              <a className="btn-primary" href={pageUrl("feedback", { id: ticket.eventId })}>
                Rate this event
              </a>
            </>
          ) : (
            <p>After this ticket is scanned at the entrance, you can come back here to rate the event.</p>
          )}
        </section>
      )}

      <p className="ticket-check__note">
        Entry is confirmed by the organizer&apos;s scanner at the door.
      </p>
    </main>
  )
}

export default TicketCheckPage
