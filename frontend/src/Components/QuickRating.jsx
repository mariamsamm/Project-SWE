import { useEffect, useState } from "react"
import { useSession } from "../hooks/useSession"
import { listMyFeedback, submitFeedback, updateFeedback } from "../services/feedbackService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import StarRating from "./StarRating"
import "./QuickRating.css"

/**
 * Star rating right on the page opened by scanning a ticket's QR code.
 * Rates the event and its organizer in one tap each; the comment is optional.
 *   canRate   the ticket was checked in at the entrance (the backend checks this too)
 * If the person already rated the event, their stars are shown and can be changed.
 */
function QuickRating({ eventId, canRate }) {
  const session = useSession()
  const userId = session?.id
  const [existingId, setExistingId] = useState(null)
  const [answers, setAnswers] = useState({ eventRating: null, organizerRating: null, eventComment: "" })
  const [status, setStatus] = useState("idle") // idle | saving | saved
  const [error, setError] = useState("")

  // Load the person's earlier rating of this event, if any.
  useEffect(() => {
    if (!userId || !canRate) return
    let active = true
    listMyFeedback(userId)
      .then((mine) => {
        const existing = mine.find((item) => String(item.eventId) === String(eventId))
        if (!active || !existing) return
        setExistingId(existing.feedbackId)
        setAnswers({
          eventRating: existing.eventRating,
          organizerRating: existing.organizerRating,
          eventComment: existing.eventComment ?? "",
          // keep the other answers so saving does not erase them
          organizerComment: existing.organizerComment,
          websiteRating: existing.websiteRating,
          bookingEaseRating: existing.bookingEaseRating,
          navigationRating: existing.navigationRating,
          websiteComment: existing.websiteComment,
        })
      })
      .catch(() => {})
    return () => {
      active = false
    }
  }, [userId, canRate, eventId])

  function set(field, value) {
    setAnswers((current) => ({ ...current, [field]: value }))
    setStatus("idle")
    setError("")
  }

  async function send() {
    if (!userId) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    if (!answers.eventRating || !answers.organizerRating) {
      setError("Tap the stars for both the event and the organizer.")
      return
    }
    setStatus("saving")
    try {
      const body = { ...answers, eventId: Number(eventId) }
      const saved = existingId
        ? await updateFeedback(userId, existingId, body)
        : await submitFeedback(userId, body)
      setExistingId(saved?.feedbackId ?? existingId)
      setStatus("saved")
    } catch (err) {
      setError(err.message)
      setStatus("idle")
    }
  }

  if (!canRate) {
    return (
      <div className="quick-rating is-locked">
        <h2>Rate this event</h2>
        <StarRating value={0} />
        <p className="quick-rating__note">Rating opens after this ticket is scanned at the entrance.</p>
      </div>
    )
  }

  return (
    <div className="quick-rating">
      <h2>{existingId ? "Your rating" : "How was it?"}</h2>

      <div className="quick-rating__row">
        <span>The event</span>
        <StarRating name="Rate the event" value={answers.eventRating} onChange={(stars) => set("eventRating", stars)} />
      </div>
      <div className="quick-rating__row">
        <span>The organizer</span>
        <StarRating
          name="Rate the organizer"
          value={answers.organizerRating}
          onChange={(stars) => set("organizerRating", stars)}
        />
      </div>

      <label className="quick-rating__comment">
        <span>Anything to add? (optional)</span>
        <textarea
          rows={2}
          maxLength={1000}
          value={answers.eventComment ?? ""}
          onChange={(e) => set("eventComment", e.target.value)}
        />
      </label>

      {error && (
        <p className="form-alert" role="alert">
          {error}
        </p>
      )}
      {status === "saved" && (
        <p className="quick-rating__saved" role="status">
          ✓ Thanks! Your rating was saved.
        </p>
      )}

      <button type="button" className="btn-primary" disabled={status === "saving"} onClick={send}>
        {!userId
          ? "Log in to send"
          : status === "saving"
            ? "Sending…"
            : existingId
              ? "Update rating"
              : "Send rating"}
      </button>
    </div>
  )
}

export default QuickRating
