import { useState } from "react"
import { rateAttendedEvent } from "../services/feedbackService"
import { formatShortDate } from "../utils/format"
import StarRating from "./StarRating"
import "./AttendedEventRating.css"

const MAX_COMMENT = 1000

/**
 * One event I went to, on the My feedback page:
 * the event, a 1-5 star rating, and under it a text box for my feedback.
 * Already rated? It shows my answer, and "Edit" opens the form again.
 */
function AttendedEventRating({ userId, item, onSaved }) {
  const [rating, setRating] = useState(item.rating ?? null)
  const [comment, setComment] = useState(item.comment ?? "")
  const [editing, setEditing] = useState(!item.feedbackId)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const [justSaved, setJustSaved] = useState(false)

  async function save(event) {
    event.preventDefault()
    if (!rating) {
      setError("Choose a star rating first.")
      return
    }
    setBusy(true)
    setError("")
    try {
      const saved = await rateAttendedEvent(userId, item.eventId, { rating, comment })
      setEditing(false)
      setJustSaved(true)
      onSaved?.(saved)
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  function cancel() {
    setRating(item.rating ?? null)
    setComment(item.comment ?? "")
    setError("")
    setEditing(false)
  }

  return (
    <li className="attended-card">
      <div className="attended-card__top">
        {item.imageUrl ? (
          <img className="attended-card__img" src={item.imageUrl} alt="" loading="lazy" />
        ) : (
          <span className="attended-card__img attended-card__img--empty" aria-hidden="true">
            ★
          </span>
        )}
        <div className="attended-card__info">
          <h3>{item.eventName}</h3>
          <p>
            {item.startDateTime && formatShortDate(item.startDateTime)}
            {item.venueName && ` · ${item.venueName}`}
          </p>
        </div>
        {item.feedbackId && !editing && <span className="attended-card__badge">Rated</span>}
      </div>

      {editing ? (
        <form className="attended-card__form" onSubmit={save}>
          <StarRating value={rating} onChange={setRating} name={`Rating for ${item.eventName}`} invalid={Boolean(error) && !rating} />

          <label className="attended-card__label" htmlFor={`comment-${item.eventId}`}>
            Your feedback <span>(optional)</span>
          </label>
          <textarea
            id={`comment-${item.eventId}`}
            rows={3}
            maxLength={MAX_COMMENT}
            placeholder="What did you like or dislike about this event?"
            value={comment}
            onChange={(e) => setComment(e.target.value)}
          />
          <div className="attended-card__footer">
            <span className="attended-card__count">
              {comment.length}/{MAX_COMMENT}
            </span>
            {item.feedbackId && (
              <button type="button" className="btn-secondary" onClick={cancel} disabled={busy}>
                Cancel
              </button>
            )}
            <button type="submit" className="btn-primary" disabled={busy}>
              {busy ? "Saving…" : item.feedbackId ? "Save changes" : "Send feedback"}
            </button>
          </div>
          {error && (
            <p role="alert" className="form-alert">
              {error}
            </p>
          )}
        </form>
      ) : (
        <div className="attended-card__done">
          <StarRating value={item.rating} />
          {item.comment ? <p className="attended-card__comment">“{item.comment}”</p> : null}
          <div className="attended-card__footer">
            {justSaved && (
              <span role="status" className="attended-card__saved">
                Saved, thank you!
              </span>
            )}
            <button
              type="button"
              className="btn-secondary"
              onClick={() => {
                setJustSaved(false)
                setEditing(true)
              }}
            >
              Edit
            </button>
          </div>
        </div>
      )}
    </li>
  )
}

export default AttendedEventRating
