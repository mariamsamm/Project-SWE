import { useEffect, useState } from "react"
import EventGridCard from "../Components/EventGridCard"
import SafeImage from "../Components/SafeImage"
import { FollowButton } from "../Components/SocialButtons"
import StarRating from "../Components/StarRating"
import {
  formatRating,
  getOrganizerHistory,
  getOrganizerProfile,
  getOrganizerUpcoming,
} from "../services/organizerPublicService"
import { formatShortDate } from "../utils/format"
import { initials } from "../utils/initials"
import "./Home.css"
import "./OrganizerPublicPage.css"

/*
 * ?page=organizer-profile&id=2 — the page opened when someone taps the organizer's name on an event.
 * Shows who they are, how people rated them, their upcoming events and their finished events.
 */

function Rating({ value, count, showNumber = true }) {
  if (value == null) return <span className="org-muted">No ratings yet</span>
  return (
    <span className="org-rating">
      <StarRating value={value} labels={["", "", "", "", ""]} />
      {showNumber && <strong>{formatRating(value)}</strong>}
      {count != null && <span className="org-muted">({count} {count === 1 ? "rating" : "ratings"})</span>}
    </span>
  )
}

function PastEvent({ item }) {
  const { event } = item
  return (
    <li className="org-past">
      <a href={`/?event=${encodeURIComponent(event.id)}`} className="org-past__media" tabIndex={-1} aria-hidden="true">
        <SafeImage src={event.imageUrl} loading="lazy" />
      </a>
      <div className="org-past__body">
        <a href={`/?event=${encodeURIComponent(event.id)}`} className="org-past__title">
          {event.title}
        </a>
        <span className="org-muted">
          {formatShortDate(event.startDate)} · {event.location}
        </span>
        {item.feedbackCount > 0 ? (
          <dl className="org-past__ratings">
            <div>
              <dt>Event</dt>
              <dd>
                <Rating value={item.averageEventRating} />
              </dd>
            </div>
            <div>
              <dt>Organizer</dt>
              <dd>
                <Rating value={item.averageOrganizerRating} />
              </dd>
            </div>
            <div>
              <dt>Reviews</dt>
              <dd>{item.feedbackCount}</dd>
            </div>
          </dl>
        ) : (
          <span className="org-muted">Not rated yet</span>
        )}
      </div>
    </li>
  )
}

function OrganizerPublicPage({ organizerId }) {
  const [profile, setProfile] = useState(null)
  const [upcoming, setUpcoming] = useState([])
  const [history, setHistory] = useState([])
  const [status, setStatus] = useState("loading")

  useEffect(() => {
    let active = true
    Promise.all([
      getOrganizerProfile(organizerId),
      getOrganizerUpcoming(organizerId).catch(() => []),
      getOrganizerHistory(organizerId).catch(() => []),
    ])
      .then(([found, next, past]) => {
        if (!active) return
        if (!found) return setStatus("missing")
        setProfile(found)
        setUpcoming(next)
        setHistory(past)
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [organizerId])

  if (status === "loading") return <main className="org-page"><p role="status">Loading organizer…</p></main>
  if (status === "error") return <main className="org-page"><p role="alert">We couldn&apos;t load this organizer. Please try again.</p></main>
  if (status === "missing") {
    return (
      <main className="org-page">
        <h1>Organizer not found</h1>
        <p className="org-muted">This organizer doesn&apos;t exist or is no longer active.</p>
        <a className="btn-primary" href="/">
          Browse events
        </a>
      </main>
    )
  }

  const displayName = profile.organizationName || profile.fullName

  return (
    <main className="org-page">
      <header className="org-hero">
        <span className="org-hero__avatar" aria-hidden="true">
          {initials(displayName)}
        </span>
        <div className="org-hero__text">
          <p className="org-hero__eyebrow">Organizer</p>
          <h1>{displayName}</h1>
          <p className="org-muted">
            {profile.organizationName && profile.fullName !== profile.organizationName && <>Run by {profile.fullName}</>}
            {profile.department && <> · {profile.department}</>}
          </p>
          {profile.bio && <p className="org-hero__bio">{profile.bio}</p>}
        </div>
        <div className="org-hero__follow">
          <FollowButton organizerId={profile.organizerId} />
        </div>
      </header>

      <section className="org-stats" aria-label="Organizer summary">
        <div>
          <span className="org-stats__value">{upcoming.length}</span>
          <span className="org-muted">Upcoming {upcoming.length === 1 ? "event" : "events"}</span>
        </div>
        <div>
          <span className="org-stats__value">{profile.finishedEventsCount}</span>
          <span className="org-muted">Past {profile.finishedEventsCount === 1 ? "event" : "events"}</span>
        </div>
        <div>
          <span className="org-stats__value">{formatRating(profile.averageOrganizerRating) ?? "–"}</span>
          <span className="org-muted">Organizer rating</span>
          <Rating value={profile.averageOrganizerRating} count={profile.organizerRatingCount} showNumber={false} />
        </div>
      </section>

      <section aria-labelledby="org-upcoming-title">
        <h2 id="org-upcoming-title" className="org-section-title">
          Upcoming events
        </h2>
        {upcoming.length === 0 ? (
          <p className="org-muted">No upcoming events right now. Follow {displayName} to hear about the next one.</p>
        ) : (
          <div className="event-grid">
            {upcoming.map((event) => (
              <EventGridCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </section>

      <section aria-labelledby="org-past-title">
        <h2 id="org-past-title" className="org-section-title">
          Past events
        </h2>
        {history.length === 0 ? (
          <p className="org-muted">No finished events yet.</p>
        ) : (
          <ul className="org-past-list">
            {history.map((item) => (
              <PastEvent key={item.event.id} item={item} />
            ))}
          </ul>
        )}
      </section>
    </main>
  )
}

export default OrganizerPublicPage
