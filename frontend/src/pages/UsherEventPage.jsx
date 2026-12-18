import { useCallback, useEffect, useRef, useState } from "react"
import QrCameraScanner from "../Components/QrCameraScanner"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import { initials } from "../utils/initials"
import { formatEventDate } from "../utils/format"
import { pageUrl } from "../utils/navigation"
import { OUTCOMES, getEventStats, listCheckIns, listMyUsherEvents, scanTicket, ticketTypesText } from "../services/usherService"
import "./OrganizerPages.css"
import "./StaffPages.css"
import "./UsherPages.css"

/*
 * ?page=usher-event&id=2 — the usher's scanner for one event.
 * The camera (or the text box) sends what it read to the backend, which checks the ticket
 * and checks it in. The answer is shown in a colour the usher sees at a glance,
 * then the numbers and the checked-in list are refreshed.
 */

function timeOf(iso) {
  return new Date(iso).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit", timeZone: "Africa/Cairo" })
}

/** The text under the big result title. */
function detail(result) {
  switch (result.outcome) {
    case "VALID":
      return `Let in ${result.attendees} ${result.attendees === 1 ? "person" : "people"} · ${ticketTypesText(result.ticketTypes)}.`
    case "ALREADY_USED":
      return result.checkedInAt
        ? `Already scanned at ${timeOf(result.checkedInAt)}${result.checkedInByName ? ` by ${result.checkedInByName}` : ""}. Do not let them in.`
        : result.message
    default:
      return result.message
  }
}

function ScanResult({ result }) {
  const look = OUTCOMES[result.outcome] ?? OUTCOMES.INVALID
  return (
    <div key={result.at} className={`staff-result staff-result--${look.tone}`} data-outcome={result.outcome}>
      <span className="staff-result__icon" aria-hidden="true">
        {look.icon}
      </span>
      <div>
        <h3>{result.outcome === "VALID" && result.attendeeName ? `Welcome, ${result.attendeeName}` : look.title}</h3>
        <p>{detail(result)}</p>
        {result.ticketCode && <p className="usher-result__code">{result.ticketCode}</p>}
      </div>
    </div>
  )
}

/** The door numbers (checked in / expected) + the list of people already checked in. */
function fetchDoorNumbers(eventId) {
  return Promise.all([getEventStats(eventId), listCheckIns(eventId)])
}

function UsherScanner({ eventId }) {
  const [stats, setStats] = useState(null)
  const [event, setEvent] = useState(null)
  const [checkIns, setCheckIns] = useState([])
  const [status, setStatus] = useState("loading")
  const [code, setCode] = useState("")
  const [result, setResult] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const [camera, setCamera] = useState(false)
  const [cameraError, setCameraError] = useState("")
  const inputRef = useRef(null)
  const scanning = useRef(false)

  const show = useCallback(([numbers, list]) => {
    setStats(numbers)
    setCheckIns(list)
  }, [])

  const refresh = useCallback(async () => {
    show(await fetchDoorNumbers(eventId))
  }, [eventId, show])

  useEffect(() => {
    let active = true
    fetchDoorNumbers(eventId)
      .then((answer) => {
        if (!active) return
        show(answer)
        setStatus("ready")
      })
      .catch((caught) => active && setStatus(caught.status === 403 ? "forbidden" : "error"))
    // date and place for the header (the numbers above don't include them)
    listMyUsherEvents()
      .then((list) => active && setEvent(list.find((item) => String(item.eventId) === String(eventId)) ?? null))
      .catch(() => {})
    return () => {
      active = false
    }
  }, [eventId, show])

  const scan = useCallback(
    async (text) => {
      const value = String(text ?? "").trim()
      if (!value || scanning.current) return
      scanning.current = true
      setBusy(true)
      setError("")
      try {
        const answer = await scanTicket(eventId, value)
        setResult({ ...answer, at: Date.now() })
        setCode("")
        await refresh()
      } catch (caught) {
        if (caught.status === 403) setStatus("forbidden")
        else setError(caught.message)
      } finally {
        scanning.current = false
        setBusy(false)
        inputRef.current?.focus()
      }
    },
    [eventId, refresh]
  )

  if (status === "loading") return <p role="status">Loading the scanner…</p>
  if (status === "error") return <p role="alert">We couldn&apos;t load this event. Please refresh.</p>
  if (status === "forbidden") {
    return (
      <div className="organizer-panel">
        <h1 className="staff-title">Not your event</h1>
        <p className="organizer-muted">You are not assigned to this event, so you can&apos;t scan its tickets.</p>
        <a className="organizer-btn organizer-btn--primary staff-top-gap" href={pageUrl("usher")}>
          Back to my events
        </a>
      </div>
    )
  }

  const percent = stats.totalAttendees > 0 ? Math.round((stats.checkedInAttendees / stats.totalAttendees) * 100) : 0

  return (
    <>
      <StaffHeader eyebrow="Ticket scanner" title={stats.eventName}>
        {event && (
          <p className="organizer-muted staff-header-note">
            {formatEventDate(event.startDateTime)} · {[event.venueName, event.venueLocation].filter(Boolean).join(", ")}
          </p>
        )}
        <div className="staff-actions staff-top-gap">
          <a className="organizer-btn" href={pageUrl("usher")}>
            Switch event
          </a>
        </div>
      </StaffHeader>

      <section className="organizer-panel usher-progress" aria-label="Check-in progress">
        <p className="organizer-panel__big" aria-live="polite">
          {stats.checkedInAttendees} / {stats.totalAttendees} <span>people in</span>
        </p>
        <div className="seats-list__track" role="img" aria-label={`${percent}% of people checked in`}>
          <span className="seats-list__fill seats-list__fill--full" style={{ width: `${percent}%` }} />
        </div>
        <dl className="usher-numbers">
          <div>
            <dt>Still expected</dt>
            <dd>{stats.remainingAttendees} people</dd>
          </div>
          <div>
            <dt>Tickets scanned</dt>
            <dd>
              {stats.checkedInTickets} of {stats.totalValidTickets}
            </dd>
          </div>
          <div>
            <dt>Scanned by me</dt>
            <dd>{stats.scannedByMe}</dd>
          </div>
          <div>
            <dt>Ushers on this event</dt>
            <dd>{stats.ushersOnEvent}</dd>
          </div>
        </dl>
      </section>

      <div className="staff-checkin">
        <section className="organizer-panel" aria-labelledby="scan-title">
          <div className="organizer-panel__header">
            <h2 id="scan-title">Scan a ticket</h2>
          </div>

          <div className="staff-scan-row">
            <button
              type="button"
              className="organizer-btn organizer-btn--primary"
              aria-pressed={camera}
              onClick={() => {
                setCameraError("")
                setCamera(!camera)
              }}
            >
              {camera ? "Stop camera" : "Scan QR with camera"}
            </button>
            <span className="organizer-muted">{camera ? "Hold the QR code inside the frame." : "Or type the code under the QR."}</span>
          </div>

          {cameraError && (
            <p className="staff-error staff-top-gap" role="alert">
              {cameraError}
            </p>
          )}
          {camera && (
            <QrCameraScanner
              onCode={scan}
              onError={(message) => {
                setCameraError(message)
                setCamera(false)
              }}
            />
          )}

          <form
            className="staff-code-form staff-top-gap"
            onSubmit={(e) => {
              e.preventDefault()
              scan(code)
            }}
          >
            <label className="visually-hidden" htmlFor="usher-code">
              Ticket code
            </label>
            <input
              id="usher-code"
              ref={inputRef}
              type="text"
              value={code}
              placeholder="EH-0000-0000"
              autoComplete="off"
              autoCapitalize="characters"
              spellCheck={false}
              onChange={(e) => setCode(e.target.value.toUpperCase())}
            />
            <button type="submit" className="organizer-btn organizer-btn--primary" disabled={busy || !code.trim()}>
              {busy ? "Checking…" : "Check ticket"}
            </button>
          </form>

          {error && (
            <p className="staff-error staff-top-gap" role="alert">
              {error}
            </p>
          )}

          <div aria-live="assertive">{result && <ScanResult key={result.at} result={result} />}</div>
        </section>

        <section className="organizer-panel" aria-labelledby="checkins-title">
          <div className="organizer-panel__header">
            <h2 id="checkins-title">Checked in</h2>
            <span className="organizer-muted">Newest first</span>
          </div>
          {checkIns.length === 0 ? (
            <div className="organizer-empty">
              <p>Nobody has checked in yet.</p>
            </div>
          ) : (
            <ul className="staff-attendees">
              {checkIns.map((row) => (
                <li key={row.ticketId} className="is-in">
                  <span className="staff-person">
                    <span className="staff-person__avatar" aria-hidden="true">
                      {initials(row.attendeeName)}
                    </span>
                    <span>
                      <strong>{row.attendeeName}</strong>
                      <span className="organizer-muted">
                        {row.ticketCode} · {ticketTypesText(row.ticketTypes)} · {row.attendees}{" "}
                        {row.attendees === 1 ? "person" : "people"}
                      </span>
                      <span className="organizer-muted">
                        In at {timeOf(row.checkedInAt)}
                        {row.checkedInByName && ` · by ${row.checkedInByName}`}
                      </span>
                    </span>
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </>
  )
}

function UsherEventPage({ eventId }) {
  return (
    <StaffLayout roles={["USHER"]} active="scan" eventId={eventId}>
      {eventId ? (
        <UsherScanner eventId={eventId} />
      ) : (
        <a className="organizer-btn organizer-btn--primary" href={pageUrl("usher")}>
          Choose an event
        </a>
      )}
    </StaffLayout>
  )
}

export default UsherEventPage
