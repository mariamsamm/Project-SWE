import { useEffect, useState } from "react"
import ConfirmationModal from "../Components/ConfirmationModal"
import FeedbackCard from "../Components/FeedbackCard"
import { useSession } from "../hooks/useSession"
import { deleteFeedback, listMyFeedback } from "../services/feedbackService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./FeedbackPage.css"

const SAVED_NOTES = { sent: "Thanks! Your feedback was sent.", updated: "Your feedback was updated." }

/** ?page=my-feedback — everything I rated, with edit and delete. */
function MyFeedbackPage({ saved }) {
  const session = useSession()
  const [list, setList] = useState([])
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
    listMyFeedback(session.id)
      .then((items) => {
        if (!active) return
        setList(items)
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [session])

  async function confirmDelete() {
    setBusy(true)
    setError("")
    try {
      await deleteFeedback(session.id, toDelete.feedbackId)
      setList((items) => items.filter((item) => item.feedbackId !== toDelete.feedbackId))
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

      {status === "ready" && list.length === 0 && (
        <div className="empty-state">
          <p>You haven&apos;t sent any feedback yet. You can rate an event from its ticket after you attend it.</p>
          <a className="btn-primary" href={pageUrl("registrations")}>Go to My tickets</a>
        </div>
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
