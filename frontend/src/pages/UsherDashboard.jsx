import { useEffect, useState } from "react"
import DashboardCard from "../Components/DashboardCard"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import StatusBadge from "../Components/StatusBadge"
import { getAllStats, listMyUsherEvents } from "../services/usherService"
import { formatEventDate } from "../utils/format"
import { pageUrl } from "../utils/navigation"
import "./OrganizerPages.css"
import "./StaffPages.css"
import "./UsherPages.css"

/*
 * ?page=usher — the usher's home: the events the organizer assigned them to,
 * with the check-in numbers of each. Picking an event opens its scanner.
 */

function UsherEvents() {
  const [events, setEvents] = useState(null)
  const [stats, setStats] = useState({})
  const [error, setError] = useState("")

  useEffect(() => {
    let active = true
    Promise.all([listMyUsherEvents(), getAllStats().catch(() => [])])
      .then(([list, numbers]) => {
        if (!active) return
        setEvents([...list].sort((a, b) => String(a.startDateTime).localeCompare(String(b.startDateTime))))
        setStats(Object.fromEntries(numbers.map((item) => [item.eventId, item])))
      })
      .catch((caught) => active && setError(caught.message))
    return () => {
      active = false
    }
  }, [])

  const all = Object.values(stats)
  const sum = (key) => all.reduce((total, item) => total + (item[key] ?? 0), 0)

  return (
    <>
      <StaffHeader eyebrow="Usher" title="My events">
        <p className="organizer-muted staff-header-note">Choose an event to open its ticket scanner.</p>
      </StaffHeader>

      {all.length > 0 && (
        <section className="dashboard-cards" aria-label="Totals for all my events">
          <DashboardCard label="My events" value={events?.length ?? 0} note="Assigned by the organizer" />
          <DashboardCard label="People checked in" value={sum("checkedInAttendees")} note={`of ${sum("totalAttendees")} expected`} />
          <DashboardCard label="Scanned by me" value={sum("scannedByMe")} note="Tickets I checked in" />
        </section>
      )}

      <section className="organizer-panel">
        {error && <p role="alert">{error}</p>}
        {!error && events === null && <p role="status">Loading your events…</p>}
        {events?.length === 0 && (
          <div className="organizer-empty">
            <p>You are not assigned to any event yet. The organizer adds ushers on the Manage event page.</p>
          </div>
        )}
        {events?.length > 0 && (
          <div className="staff-picker">
            {events.map((event) => {
              const numbers = stats[event.eventId]
              return (
                <a key={event.eventId} href={pageUrl("usher-event", { id: event.eventId })}>
                  <StatusBadge status={event.status} />
                  <strong>{event.name}</strong>
                  <span className="organizer-muted">{formatEventDate(event.startDateTime)}</span>
                  <span className="organizer-muted">
                    {[event.venueName, event.venueLocation].filter(Boolean).join(" · ")}
                  </span>
                  {numbers && (
                    <span className="usher-event-count">
                      {numbers.checkedInAttendees} / {numbers.totalAttendees} people in
                    </span>
                  )}
                </a>
              )
            })}
          </div>
        )}
      </section>
    </>
  )
}

function UsherDashboard() {
  return (
    <StaffLayout roles={["USHER"]} active="events">
      <UsherEvents />
    </StaffLayout>
  )
}

export default UsherDashboard
