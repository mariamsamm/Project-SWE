import { useEffect, useState } from "react"
import StarRating from "../Components/StarRating"
import { useSession } from "../hooks/useSession"
import { getFeedbackForm, listMyFeedback, submitFeedback, updateFeedback, WEBSITE_FIELDS } from "../services/feedbackService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./FeedbackPage.css"

/**
 * Rate the website itself (opened from the footer). Any logged-in user can send one.
 *   ?page=website-feedback           new review
 *   ?page=website-feedback&edit=ID   edit one of my website reviews
 */
function WebsiteFeedbackPage({ editId }) {
  const session = useSession()
  const [form, setForm] = useState(null)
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
      const [formData, mine] = await Promise.all([getFeedbackForm("website"), editId ? listMyFeedback(session.id) : []])
      const startAnswers = {}
      if (editId) {
        const existing = mine.find((item) => String(item.feedbackId) === String(editId) && !item.eventId)
        if (!existing) throw new Error("This review was not found.")
        for (const field of WEBSITE_FIELDS) startAnswers[field] = existing[field] ?? null
      }
      if (!active) return
      setForm(formData)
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
  }, [session, editId])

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
      setError("Please give a star rating for every question.")
      return
    }

    setSaving(true)
    try {
      const body = { ...answers, eventId: null }
      if (editId) await updateFeedback(session.id, editId, body)
      else await submitFeedback(session.id, body)
      goTo(pageUrl("my-feedback", { saved: editId ? "updated" : "sent" }))
    } catch (err) {
      setError(err.message)
      setSaving(false)
    }
  }

  if (!session) return <main className="account-page"><p role="status">Redirecting to log in…</p></main>

  const labels = form?.ratingScale.map((option) => option.label)

  return (
    <main className="account-page account-page--wide feedback-page">
      <h1>Rate our website</h1>
      <p className="account-page__intro">Tell us how easy EventHub is to use. It takes a minute.</p>

      {status === "loading" && <p role="status">Loading…</p>}
      {status === "error" && <p role="alert" className="form-alert">{error}</p>}

      {status === "ready" && (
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
            <a className="btn-secondary" href="/">Cancel</a>
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? "Saving…" : editId ? "Save changes" : "Send review"}
            </button>
          </div>
        </form>
      )}
    </main>
  )
}

export default WebsiteFeedbackPage
