import { useCallback, useEffect, useState } from "react"
import { assignUsher, listAvailableUshers, listEventUshers, removeUsher } from "../services/usherManagementService"
import { initials } from "../utils/initials"
import "../pages/UsherManagement.css"

/** The ushers working at this event + every usher the organizer can choose from. */
function fetchUshers(eventId) {
  return Promise.all([listEventUshers(eventId), listAvailableUshers()])
}

/**
 * "Ushers" tab of the Manage event page: the organizer chooses which ushers scan tickets
 * at the door of this event. Several ushers can work at the same event.
 * `onMessage(text)` shows a toast on the page.
 */
function EventUshersTab({ event, onMessage }) {
  const [working, setWorking] = useState(null)
  const [everyone, setEveryone] = useState([])
  const [choice, setChoice] = useState("")
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")

  const show = useCallback(([mine, all]) => {
    setWorking(mine)
    setEveryone(all.filter((usher) => usher.active))
  }, [])

  const load = useCallback(async () => {
    try {
      show(await fetchUshers(event.id))
    } catch (caught) {
      setError(caught.message)
    }
  }, [event.id, show])

  // First load: set the lists only if this tab is still open when the answer arrives.
  useEffect(() => {
    let active = true
    fetchUshers(event.id)
      .then((lists) => active && show(lists))
      .catch((caught) => active && setError(caught.message))
    return () => {
      active = false
    }
  }, [event.id, show])

  async function run(action, message) {
    setBusy(true)
    try {
      await action()
      await load()
      onMessage(message)
    } catch (caught) {
      onMessage(caught.message)
    } finally {
      setBusy(false)
    }
  }

  if (error) return <p role="alert">{error}</p>
  if (working === null) return <p role="status">Loading ushers…</p>

  const workingIds = new Set(working.map((usher) => usher.id))
  const free = everyone.filter((usher) => !workingIds.has(usher.id))

  return (
    <div className="usher-tab">
      <p className="organizer-muted staff-tab-intro">
        Ushers scan tickets at the door from their own phone. They only see the events you add them to.
      </p>

      <form
        className="usher-promote"
        onSubmit={(e) => {
          e.preventDefault()
          const usher = free.find((item) => String(item.id) === choice)
          if (!usher) return
          run(async () => {
            await assignUsher(event.id, usher.id)
            setChoice("")
          }, `${usher.fullName} will scan tickets at "${event.title}".`)
        }}
      >
        <label className="staff-field">
          <span>Add an usher</span>
          <select value={choice} disabled={free.length === 0} onChange={(e) => setChoice(e.target.value)}>
            <option value="">{free.length === 0 ? "Every usher already works here" : "Choose an usher…"}</option>
            {free.map((usher) => (
              <option key={usher.id} value={usher.id}>
                {usher.fullName} ({usher.email})
              </option>
            ))}
          </select>
        </label>
        <button type="submit" className="organizer-btn organizer-btn--primary" disabled={busy || !choice}>
          Add
        </button>
      </form>
      {everyone.length === 0 && (
        <p className="organizer-muted">There are no usher accounts yet. Ask the admin to create some.</p>
      )}

      <h3 className="staff-subtitle">Working at this event ({working.length})</h3>
      {working.length === 0 ? (
        <p className="organizer-muted">No ushers yet. You can still check tickets in yourself from the Check-in page.</p>
      ) : (
        <ul className="staff-attendees">
          {working.map((usher) => (
            <li key={usher.id}>
              <span className="staff-person">
                <span className="staff-person__avatar" aria-hidden="true">
                  {initials(usher.fullName)}
                </span>
                <span>
                  <strong>{usher.fullName}</strong>
                  <span className="organizer-muted">
                    {usher.email}
                    {usher.phone && ` · ${usher.phone}`}
                  </span>
                </span>
              </span>
              <button
                type="button"
                className="organizer-btn staff-btn--danger-outline"
                disabled={busy}
                aria-label={`Remove ${usher.fullName} from this event`}
                onClick={() => run(() => removeUsher(event.id, usher.id), `${usher.fullName} was removed from this event.`)}
              >
                Remove
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

export default EventUshersTab
