import SafeImage from "../SafeImage"
import StarRating from "../StarRating"

function shortDate(date) {
  return date ? new Date(date).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" }) : ""
}

/**
 * A grid of event tiles.
 *   variant "stamp"   an attended event: tilted like a stamp, with the stars the user gave it
 *   variant "card"    an event to come (Interested or Upcoming)
 * Each item: { eventId, eventName, imageUrl, category, date, rating?, href? }
 */
function EventTiles({ items, variant = "card", empty }) {
  if (items.length === 0) return <p className="profile-section__note">{empty}</p>

  return (
    <ul className={`event-tiles event-tiles--${variant}`}>
      {items.map((item) => (
        <li key={item.key ?? item.eventId} className="event-tile">
          <a href={item.href ?? `/?event=${encodeURIComponent(item.eventId)}`}>
            <SafeImage
              src={item.imageUrl}
              loading="lazy"
              fallback={<span className="event-tile__placeholder" aria-hidden="true">{item.eventName.slice(0, 2)}</span>}
            />
            <span className="event-tile__body">
              {item.category && <span className="event-tile__category">{item.category}</span>}
              <strong>{item.eventName}</strong>
              <span className="event-tile__date">{item.label ?? shortDate(item.date)}</span>
              {variant === "stamp" &&
                (item.rating ? (
                  <StarRating value={item.rating} />
                ) : (
                  <span className="event-tile__rate">Not rated yet</span>
                ))}
            </span>
          </a>
        </li>
      ))}
    </ul>
  )
}

export default EventTiles
