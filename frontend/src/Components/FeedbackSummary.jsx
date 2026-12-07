import { useEffect, useState } from "react"
import { getFeedbackStats, listEventFeedback, listWebsiteFeedback } from "../services/feedbackService"
import FeedbackCard from "./FeedbackCard"
import StarRating from "./StarRating"
import "../pages/FeedbackPage.css"

const EVENT_AVERAGES = [
  ["averageEventRating", "Event"],
  ["averageOrganizerRating", "Organizer"],
]
const WEBSITE_AVERAGES = [
  ["averageWebsiteRating", "Website"],
  ["averageBookingEaseRating", "Booking"],
  ["averageNavigationRating", "Navigation"],
]

/**
 * Average stars + the list of feedback.
 *   <FeedbackSummary eventId={5} />   one event (organizer's manage page)
 *   <FeedbackSummary />               the whole website (admin)
 */
function FeedbackSummary({ eventId }) {
  const [stats, setStats] = useState(null)
  const [list, setList] = useState([])
  const [status, setStatus] = useState("loading")

  useEffect(() => {
    let active = true
    Promise.all([getFeedbackStats(eventId), eventId ? listEventFeedback(eventId) : listWebsiteFeedback()])
      .then(([statsData, items]) => {
        if (!active) return
        setStats(statsData)
        setList(items)
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [eventId])

  if (status === "loading") return <p role="status">Loading feedback…</p>
  if (status === "error") return <p role="alert">We couldn&apos;t load the feedback. Please refresh.</p>

  const averages = eventId ? EVENT_AVERAGES : [...EVENT_AVERAGES, ...WEBSITE_AVERAGES]
  const count = eventId ? stats.eventFeedbackCount : stats.totalFeedback

  return (
    <div className="feedback-summary">
      <p className="organizer-muted staff-tab-intro">
        {count} {count === 1 ? "response" : "responses"}
        {!eventId && ` · ${stats.websiteFeedbackCount} about the website`}
      </p>

      <dl className="feedback-card__ratings">
        {averages.map(([field, label]) => (
          <div key={field} style={{ display: "contents" }}>
            <dt>{label}</dt>
            <dd>
              {stats[field] == null ? (
                <span className="organizer-muted">No ratings yet</span>
              ) : (
                <>
                  <StarRating value={stats[field]} /> <strong>{stats[field].toFixed(1)}</strong>
                </>
              )}
            </dd>
          </div>
        ))}
      </dl>

      {!eventId && <h3>Website feedback</h3>}
      {list.length === 0 ? (
        <p className="organizer-muted">No feedback yet.</p>
      ) : (
        <ul className="feedback-list">
          {list.map((feedback) => (
            <FeedbackCard key={feedback.feedbackId} feedback={feedback} showAuthor showEvent={!eventId} />
          ))}
        </ul>
      )}
    </div>
  )
}

export default FeedbackSummary
