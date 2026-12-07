import { formatShortDate } from "../utils/format"
import StarRating from "./StarRating"

const RATINGS = [
  ["eventRating", "Event"],
  ["organizerRating", "Organizer"],
  ["websiteRating", "Website"],
  ["bookingEaseRating", "Booking"],
  ["navigationRating", "Navigation"],
]

const COMMENTS = ["eventComment", "organizerComment", "websiteComment"]

/**
 * One feedback (FeedbackResponse). Shows only the parts that were answered.
 * `showAuthor` for organizer/admin lists, `showEvent` for "My feedback", `actions` for buttons.
 */
function FeedbackCard({ feedback, showAuthor = false, showEvent = false, actions }) {
  const title = showEvent ? feedback.eventName ?? "Website feedback" : showAuthor ? feedback.userName : null
  const answered = RATINGS.filter(([field]) => feedback[field])
  const comments = COMMENTS.map((field) => feedback[field]).filter(Boolean)

  return (
    <li className="registration-card feedback-card">
      <div className="registration-card__top">
        {title && <h2>{title}</h2>}
        <span className="registration-card__meta">{formatShortDate(feedback.updatedAt ?? feedback.createdAt)}</span>
      </div>
      {showEvent && showAuthor && <p className="registration-card__meta">by {feedback.userName}</p>}

      <dl className="feedback-card__ratings">
        {answered.map(([field, label]) => (
          <div key={field} style={{ display: "contents" }}>
            <dt>{label}</dt>
            <dd>
              <StarRating value={feedback[field]} />
            </dd>
          </div>
        ))}
      </dl>

      {comments.map((comment, index) => (
        <p className="feedback-card__comment" key={index}>“{comment}”</p>
      ))}

      {actions && <div className="feedback-card__actions">{actions}</div>}
    </li>
  )
}

export default FeedbackCard
