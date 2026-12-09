import { useCallback, useEffect, useState } from "react"
import AttendedEventRating from "../Components/AttendedEventRating"
import ConfirmationModal from "../Components/ConfirmationModal"
import FeedbackCard from "../Components/FeedbackCard"
import { useSession } from "../hooks/useSession"
import { deleteFeedback, listAttendedEvents, listMyFeedback } from "../services/feedbackService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./FeedbackPage.css"

const SAVED_NOTES = { sent: "Thanks! Your feedback was sent.", updated: "Your feedback was updated." }

/**
 * ?page=my-feedback
 *   1. "Rate the events you went to": every past event I had a confirmed ticket for,
 *      with stars and a text box (no QR scan needed).
 *   2. Everything I rated, with edit and delete.
 */
function MyFeedbackPage({ saved }) {
  const session = useSession()
  const [list, setList] = useState([])
  const [attended, setAttended] = useState([])
  const [status, setStatus] = useState("loading")
  const [toDelete, setToDelete] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")

  useEffect(() => {
    if (!session) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    let active = true
    Promise.all([listMyFeedback(session.id), listAttendedEvents(session.id)])
      .then(([items, events]) => {
        if (!active) return
        setList(items)
        setAttended(events)
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [session])

  /** After rating an event: update its card and refresh the list below. */
  const handleRated = useCallback(
    (saved) => {
      setAttended((items) => items.map((item) => (item.eventId === saved.eventId ? saved : item)))
      listMyFeedback(session.id)
        .then(setList)
        .catch(() => {})
    },
    [session],
  )

  async function confirmDelete() {
    setBusy(true)
    setError("")
    try {
      await deleteFeedback(session.id, toDelete.feedbackId)
      setList((items) => items.filter((item) => item.feedbackId !== toDelete.feedbackId))
      // the event goes back to "not rated yet"
      setAttended((items) =>
        items.map((item) =>
          item.feedbackId === toDelete.feedbackId ? { ...item, feedbackId: null, rating: null, comment: null } : item,
        ),
      )
      setToDelete(null)
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  if (!session) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>

  return (
    <main className="account-page account-page--wide">
      <h1>My feedback</h1>
      <p className="account-page__intro">Your ratings of events you attended, and of the website.</p>

      {SAVED_NOTES[saved] && <p role="status" className="field-hint">{SAVED_NOTES[saved]}</p>}
      {error && <p role="alert" className="form-alert">{error}</p>}
      {status === "loading" && <p role="status">Loading your feedback…</p>}
      {status === "error" && <p role="alert">We couldn&apos;t load your feedback. Please refresh.</p>}

      {status === "ready" && (
        <>
          <h2 className="my-feedback__heading">Rate the events you went to</h2>
          <p className="my-feedback__note">Events show up here automatically once their date has passed.</p>
          {attended.length === 0 ? (
            <div className="empty-state">
              <p>No past events yet. After an event you booked has ended, you can rate it here.</p>
              <a className="btn-primary" href="/">Explore events</a>
            </div>
          ) : (
            <ul className="attended-list">
              {attended.map((item) => (
                <AttendedEventRating
                  key={`${item.eventId}-${item.feedbackId ?? "new"}`}
                  userId={session.id}
                  item={item}
                  onSaved={handleRated}
                />
              ))}
            </ul>
          )}

          <h2 className="my-feedback__heading">All my feedback</h2>
          {list.length === 0 && (
            <p className="my-feedback__note">You haven&apos;t sent any feedback yet.</p>
          )}
        </>
      )}

      {status === "ready" && list.length > 0 && (
        <ul className="feedback-list">
          {list.map((feedback) => (
            <FeedbackCard
              key={feedback.feedbackId}
              feedback={feedback}
              showEvent
              actions={
                <>
                  <a
                    className="btn-secondary"
                    href={pageUrl(feedback.eventId ? "feedback" : "website-feedback", { edit: feedback.feedbackId })}
                  >
                    Edit
                  </a>
                  <button type="button" className="btn-secondary" onClick={() => setToDelete(feedback)}>
                    Delete
                  </button>
                </>
              }
            />
          ))}
        </ul>
      )}

      {toDelete && (
        <ConfirmationModal
          title="Delete this feedback?"
          message="This can't be undone."
          confirmLabel="Delete"
          busy={busy}
          onConfirm={confirmDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </main>
  )
}

export default MyFeedbackPage
