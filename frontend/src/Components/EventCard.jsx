import "./EventCard.css"
import SafeImage from "./SafeImage"

/** Lowest ticket price, or null when the event has no ticket types. */
function lowestPrice(event) {
  const prices = (event.ticketCategories ?? []).map((ticket) => ticket.price)
  return prices.length ? Math.min(...prices) : null
}

function EventCard({ event }) {
  const formattedDate = new Date(event.startDate).toLocaleString("en-GB", {
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "Africa/Cairo",
  })

  const price = lowestPrice(event)
  const seatsLeft = event.seatsLeft
  const soldOut = seatsLeft === 0
  const almostGone = seatsLeft > 0 && seatsLeft <= 25

  return (
    <a
      className="event-card"
      href={`/?event=${encodeURIComponent(event.id)}`}
      aria-label={`View tickets for ${event.title}`}
    >
      <SafeImage
        className="event-card__thumb"
        src={event.imageUrl}
        loading="lazy"
        fallback={<span className="event-card__thumb" aria-hidden="true" />}
      />

      <span className="event-card__body">
        <strong className="event-card__title">{event.title}</strong>
        <time className="event-card__date" dateTime={event.startDate}>
          {formattedDate} · {event.location}
        </time>

        <span className="event-card__chips">
          {event.category && <span className="chip">{event.category}</span>}
          {price !== null && (
            <span className="chip chip--accent">{price === 0 ? "Free" : `from ${price.toLocaleString("en-US")} EGP`}</span>
          )}
          {soldOut && <span className="chip chip--hot">Sold out</span>}
          {almostGone && <span className="chip chip--hot">{seatsLeft} left</span>}
        </span>
      </span>

      <svg className="event-card__arrow" viewBox="0 0 24 24" aria-hidden="true">
        <path d="m10 6 6 6-6 6" />
      </svg>
    </a>
  )
}

export default EventCard
