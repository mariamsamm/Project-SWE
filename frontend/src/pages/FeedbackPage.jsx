import { useEffect, useState } from "react"
import StarRating from "../Components/StarRating"
import { useSession } from "../hooks/useSession"
import { getEvent } from "../services/eventService"
import {
  EVENT_FIELDS,
  getFeedbackForm,
  listMyFeedback,
  submitFeedback,
  updateFeedback,
  WEBSITE_FIELDS,
} from "../services/feedbackService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./FeedbackPage.css"

/** Which parts the user filled: a part counts once any of its answers is given. */
function filledParts(answers) {
  const touched = (fields) => fields.some((field) => answers[field] !== null && answers[field] !== undefined && answers[field] !== "")
  return { event: touched(EVENT_FIELDS), website: touched(WEBSITE_FIELDS) }
}

/**
 * "Rate Your Experience!"
 *   ?page=feedback&id=EVENT_ID   rate an event (and optionally the website)
 *   ?page=feedback               rate only the website
 *   ?page=feedback&edit=ID       edit one of my feedbacks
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

  const targetEventId = event?.id ?? eventId

  useEffect(() => {
    if (!session) {
      goTo(pageUrl("login", { next: currentPathWithSearch() }))
      return
    }
    let active = true

    async function load() {
      const formData = await getFeedbackForm()
      let startAnswers = {}
      let id = eventId

      if (editId) {
        const mine = await listMyFeedback(session.id)
        const existing = mine.find((item) => String(item.feedbackId) === String(editId))
        if (!existing) throw new Error("This feedback was not found.")
        for (const field of [...EVENT_FIELDS, ...WEBSITE_FIELDS]) startAnswers[field] = existing[field] ?? null
        id = existing.eventId
      }

      const eventData = id ? await getEvent(id).catch(() => ({ id, title: `Event #${id}` })) : null
      if (!active) return
      setForm(formData)
      setEvent(eventData)
      setAnswers(startAnswers)
      setStatus("ready")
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

  function setAnswer(field, value) {
    setAnswers((current) => ({ ...current, [field]: value }))
    setMissing((current) => current.filter((item) => item !== field))
  }

  /** Same rules as the backend: a filled part needs all its star ratings. */
  function findMissing(sections) {
    const parts = filledParts(answers)
    const needed = []
    for (const section of sections) {
      const mustFill = section.key === "event" ? parts.event : parts.website || !targetEventId
      if (!mustFill) continue
      for (const question of section.questions) {
        if (question.required && !answers[question.field]) needed.push(question.field)
      }
    }
    return needed
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError("")
    const sections = visibleSections()
    const parts = filledParts(answers)
    if (!parts.event && !parts.website) {
      setError("Please answer at least one part of the form.")
      return
    }
    const needed = findMissing(sections)
    if (needed.length) {
      setMissing(needed)
      setError("Please give a star rating for every required question.")
      return
    }

    setSaving(true)
    try {
      const body = { ...answers, eventId: targetEventId ? Number(targetEventId) : null }
      if (editId) await updateFeedback(session.id, editId, body)
      else await submitFeedback(session.id, body)
      goTo(pageUrl("my-feedback", { saved: editId ? "updated" : "sent" }))
    } catch (err) {
      setError(err.message)
      setSaving(false)
    }
  }

  /** Without an event only the website part is shown. */
  function visibleSections() {
    if (!form) return []
    return form.sections.filter((section) => section.key !== "event" || targetEventId)
  }

  if (!session) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>

  const labels = form?.ratingScale.map((option) => option.label)

  return (
    <main className="account-page account-page--wide feedback-page">
      <h1>{form?.title ?? "Rate Your Experience!"}</h1>
      {event && <p className="account-page__intro">For <strong>{event.title}</strong></p>}

      {status === "loading" && <p role="status">Loading the form…</p>}
      {status === "error" && <p role="alert" className="form-alert">{error}</p>}

      {status === "ready" && (
        <form className="feedback-form" onSubmit={handleSubmit} noValidate>
          {visibleSections().map((section) => (
            <fieldset className="feedback-section" key={section.key}>
              <legend>{section.title}</legend>
              {section.key === "website" && targetEventId && (
                <p className="field-hint">Optional – fill this part to rate the website too.</p>
              )}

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
            <a className="btn-secondary" href={pageUrl("my-feedback")}>Cancel</a>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? "Saving…" : editId ? "Save changes" : "Send feedback"}
            </button>
          </div>
        </form>
      )}
    </main>
  )
}

export default FeedbackPage
