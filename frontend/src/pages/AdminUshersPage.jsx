import { useCallback, useEffect, useState } from "react"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import StatusBadge from "../Components/StatusBadge"
import Toast from "../Components/Toast"
import { useToast } from "../hooks/useToast"
import { listUsers } from "../services/authService"
import { createUsher, listUshers, promoteToUsher } from "../services/usherManagementService"
import { initials } from "../utils/initials"
import "./OrganizerPages.css"
import "./StaffPages.css"
import "./UsherManagement.css"

/*
 * ?page=admin-ushers — the admin creates usher accounts (or turns a participant into an usher).
 * Organizers then choose which ushers work at each of their events (Manage event → Ushers).
 */

const EMPTY = { fullName: "", email: "", phone: "", password: "", confirmPassword: "" }

function CreateUsherForm({ onCreated, setToast }) {
  const [values, setValues] = useState(EMPTY)
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)

  function field(name, label, type = "text", extra = {}) {
    return (
      <label className="staff-field">
        <span>
          {label} {extra.optional ? <small>(optional)</small> : <b aria-label="required">*</b>}
        </span>
        <input
          type={type}
          name={name}
          value={values[name]}
          autoComplete={extra.autoComplete ?? "off"}
          aria-invalid={Boolean(errors[name])}
          onChange={(e) => {
            setValues({ ...values, [name]: e.target.value })
            setErrors({ ...errors, [name]: undefined })
          }}
        />
        {errors[name] && <small className="staff-error">{errors[name]}</small>}
      </label>
    )
  }

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    try {
      const usher = await createUsher(values)
      setValues(EMPTY)
      setErrors({})
      setToast(`${usher.fullName} can now log in as an usher.`)
      onCreated()
    } catch (caught) {
      if (caught.fieldErrors) setErrors(caught.fieldErrors)
      else if (caught.status === 409) setErrors({ email: caught.message })
      else setToast(caught.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="usher-form" onSubmit={submit} noValidate>
      {field("fullName", "Full name")}
      {field("email", "Email", "email")}
      {field("phone", "Phone", "tel", { optional: true })}
      {field("password", "Password", "password", { autoComplete: "new-password" })}
      {field("confirmPassword", "Confirm password", "password", { autoComplete: "new-password" })}
      <p className="organizer-muted usher-form__hint">
        8+ characters with an uppercase letter, a lowercase letter, a number and a symbol. The usher can log in at once.
      </p>
      <button type="submit" className="organizer-btn organizer-btn--primary" disabled={busy}>
        {busy ? "Creating…" : "Create usher"}
      </button>
    </form>
  )
}

function PromoteForm({ participants, onPromoted, setToast }) {
  const [userId, setUserId] = useState("")
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    if (!userId) return
    setBusy(true)
    try {
      const usher = await promoteToUsher(userId)
      setUserId("")
      setToast(`${usher.fullName} is now an usher.`)
      onPromoted()
    } catch (caught) {
      setToast(caught.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="usher-promote" onSubmit={submit}>
      <label className="staff-field">
        <span>Participant</span>
        <select value={userId} onChange={(e) => setUserId(e.target.value)}>
          <option value="">Choose a participant…</option>
          {participants.map((user) => (
            <option key={user.id} value={user.id}>
              {user.name} ({user.email})
            </option>
          ))}
        </select>
      </label>
      <button type="submit" className="organizer-btn organizer-btn--primary" disabled={busy || !userId}>
        {busy ? "Saving…" : "Make usher"}
      </button>
    </form>
  )
}

/** All ushers + all users (to pick a participant to make an usher). */
function fetchUshersAndUsers() {
  return Promise.all([listUshers(), listUsers()])
}

function AdminUshers() {
  const [ushers, setUshers] = useState(null)
  const [participants, setParticipants] = useState([])
  const [error, setError] = useState("")
  const [toast, setToast] = useToast()

  const show = useCallback(([list, users]) => {
    setUshers([...list].sort((a, b) => a.fullName.localeCompare(b.fullName)))
    setParticipants(users.filter((user) => user.role === "PARTICIPANT" && !user.suspended))
  }, [])

  const load = useCallback(async () => {
    try {
      show(await fetchUshersAndUsers())
    } catch (caught) {
      setError(caught.message)
    }
  }, [show])

  // First load: set the lists only if the page is still open when the answer arrives.
  useEffect(() => {
    let active = true
    fetchUshersAndUsers()
      .then((lists) => active && show(lists))
      .catch((caught) => active && setError(caught.message))
    return () => {
      active = false
    }
  }, [show])

  return (
    <>
      <StaffHeader eyebrow="Admin" title="Ushers">
        <p className="organizer-muted staff-header-note">
          Ushers scan tickets at the door. Organizers choose which ushers work at each of their events.
        </p>
      </StaffHeader>

      <section className="organizer-panel" aria-labelledby="ushers-title">
        <div className="organizer-panel__header">
          <h2 id="ushers-title">
            All ushers {ushers && <span className="staff-panel-count">({ushers.length})</span>}
          </h2>
        </div>
        {error && <p role="alert">{error}</p>}
        {!error && ushers === null && <p role="status">Loading ushers…</p>}
        {ushers?.length === 0 && (
          <div className="organizer-empty">
            <p>No ushers yet. Create one below.</p>
          </div>
        )}
        {ushers?.length > 0 && (
          <div className="organizer-table-wrap">
            <table className="organizer-table staff-table">
              <thead>
                <tr>
                  <th scope="col">Usher</th>
                  <th scope="col">Phone</th>
                  <th scope="col">Events</th>
                  <th scope="col">Status</th>
                </tr>
              </thead>
              <tbody>
                {ushers.map((usher) => (
                  <tr key={usher.id}>
                    <th scope="row">
                      <span className="staff-person">
                        <span className="staff-person__avatar" aria-hidden="true">
                          {initials(usher.fullName)}
                        </span>
                        <span>
                          {usher.fullName}
                          <span className="organizer-muted">{usher.email}</span>
                        </span>
                      </span>
                    </th>
                    <td>{usher.phone || "—"}</td>
                    <td>
                      {usher.eventIds.length === 0
                        ? "Not assigned yet"
                        : `${usher.eventIds.length} ${usher.eventIds.length === 1 ? "event" : "events"}`}
                    </td>
                    <td>
                      <StatusBadge status={usher.active ? "Active" : "Suspended"} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <div className="usher-admin-forms">
        <section className="organizer-panel" aria-labelledby="create-usher-title">
          <div className="organizer-panel__header">
            <h2 id="create-usher-title">Create an usher account</h2>
          </div>
          <CreateUsherForm onCreated={load} setToast={setToast} />
        </section>

        <section className="organizer-panel" aria-labelledby="promote-title">
          <div className="organizer-panel__header">
            <h2 id="promote-title">Make a participant an usher</h2>
          </div>
          <p className="organizer-muted staff-tab-intro">
            For someone who already has a participant account.
          </p>
          {participants.length === 0 ? (
            <p className="organizer-muted">No participants to choose from.</p>
          ) : (
            <PromoteForm participants={participants} onPromoted={load} setToast={setToast} />
          )}
        </section>
      </div>

      <Toast message={toast} onDismiss={() => setToast("")} />
    </>
  )
}

function AdminUshersPage() {
  return (
    <StaffLayout roles={["ADMIN"]} active="ushers">
      <AdminUshers />
    </StaffLayout>
  )
}

export default AdminUshersPage
