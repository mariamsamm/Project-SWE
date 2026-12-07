import { useEffect, useState } from "react"
import StarRating from "../Components/StarRating"
import { useSession } from "../hooks/useSession"
import {
  canRateEvent,
  EVENT_FIELDS,
  getFeedbackForm,
  listMyFeedback,
  submitFeedback,
  updateFeedback,
  WEBSITE_FIELDS,
} from "../services/feedbackService"
import { listMyRegistrations } from "../services/registrationService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./FeedbackPage.css"

/**
 * Rate an event and its organizer. Opened from a ticket:
 *   ?page=feedback&id=EVENT_ID   new feedback
 *   ?page=feedback&edit=ID       edit one of my feedbacks
 * Only someone whose ticket was checked in at the event (they attended) can rate it.
 */
function FeedbackPage({ eventId, editId }) {
  const session = useSession()
  const [form, setForm] = useState(null)
  const [event, setEvent] = useState(null)
  const [answers, setAnswers] = useState({})
  const [status, setStatus] = useState("loading")
  const [error, setError] = useState("")
  const [missing, setMissing] = useState([])
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!session) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    let active = true

    async function load() {
      const [formData, mine, registrations] = await Promise.all([
        getFeedbackForm("event"),
        listMyFeedback(session.id),
        listMyRegistrations(session.id),
      ])

      const existing = editId
        ? mine.find((item) => String(item.feedbackId) === String(editId))
        : mine.find((item) => String(item.eventId) === String(eventId))
      const id = existing?.eventId ?? eventId
      const ticket = registrations.find((item) => String(item.eventId) === String(id) && canRateEvent(item))

      if (!active) return
      if (!id || (!existing && !ticket)) {
        setStatus("no-ticket")
        return
      }

      // Keep any website answers of an older feedback, so saving does not erase them.
      const startAnswers = {}
      if (existing) for (const field of [...EVENT_FIELDS, ...WEBSITE_FIELDS]) startAnswers[field] = existing[field] ?? null
      setForm(formData)
      setEvent({ id, title: ticket?.event.title ?? existing?.eventName ?? `Event #${id}` })
      setAnswers(startAnswers)
      // Already rated: open it for editing instead of sending a second one.
      setStatus(existing ? { editing: existing.feedbackId } : "ready")
    }

    load().catch((err) => {
      if (!active) return
      setError(err.message)
      setStatus("error")
    })
    return () => {
      active = false
    }
  }, [session, eventId, editId])

  const feedbackId = status?.editing ?? null
  const ready = status === "ready" || Boolean(feedbackId)

  function setAnswer(field, value) {
    setAnswers((current) => ({ ...current, [field]: value }))
    setMissing((current) => current.filter((item) => item !== field))
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError("")
    const needed = form.sections
      .flatMap((section) => section.questions)
      .filter((question) => question.required && !answers[question.field])
      .map((question) => question.field)
    if (needed.length) {
      setMissing(needed)
      setError("Please give a star rating for the event and the organizer.")
      return
    }

    setSaving(true)
    try {
      const body = { ...answers, eventId: Number(event.id) }
      if (feedbackId) await updateFeedback(session.id, feedbackId, body)
      else await submitFeedback(session.id, body)
      goTo(pageUrl("my-feedback", { saved: feedbackId ? "updated" : "sent" }))
    } catch (err) {
      setError(err.message)
      setSaving(false)
    }
  }

  if (!session) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>

  const labels = form?.ratingScale.map((option) => option.label)

  return (
    <main className="account-page account-page--wide feedback-page">
      <h1>Rate this event</h1>
      {event && <p className="account-page__intro">How was <strong>{event.title}</strong>?</p>}

      {status === "loading" && <p role="status">Loading…</p>}
      {status === "error" && <p role="alert" className="form-alert">{error}</p>}

      {status === "no-ticket" && (
        <div className="empty-state">
          <p>You can rate an event from your ticket, after it is scanned at the entrance.</p>
          <a className="btn-primary" href={pageUrl("registrations")}>Go to My tickets</a>
        </div>
      )}

      {ready && (
        <form className="feedback-form" onSubmit={handleSubmit} noValidate>
          {form.sections.map((section) => (
            <fieldset className="feedback-section" key={section.key}>
              <legend>{section.title}</legend>

              {section.questions.map((question) => (
                <div className="feedback-question" key={question.field}>
                  <label htmlFor={question.field}>{question.text}</label>
                  {question.type === "RATING" ? (
                    <StarRating
                      name={question.text}
                      labels={labels}
                      value={answers[question.field] ?? null}
                      onChange={(stars) => setAnswer(question.field, stars)}
                      invalid={missing.includes(question.field)}
                    />
                  ) : (
                    <textarea
                      id={question.field}
                      rows={3}
                      maxLength={1000}
                      value={answers[question.field] ?? ""}
                      onChange={(e) => setAnswer(question.field, e.target.value)}
                    />
                  )}
                </div>
              ))}
            </fieldset>
          ))}

          {error && <p role="alert" className="form-alert">{error}</p>}

          <div className="feedback-form__actions">
            <a className="btn-secondary" href={pageUrl("registrations")}>Cancel</a>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? "Saving…" : feedbackId ? "Save changes" : "Send feedback"}
            </button>
          </div>
        </form>
      )}
    </main>
  )
}

export default FeedbackPage
