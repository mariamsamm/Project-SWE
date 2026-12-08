import "./EventGridCard.css"
import SafeImage from "./SafeImage"

/** Lowest ticket price, or null when the event has no ticket types. */
function lowestPrice(event) {
  const prices = (event.ticketCategories ?? []).map((ticket) => ticket.price)
  return prices.length ? Math.min(...prices) : null
}

/**
 * Event card for the main events grid (TickPick-style):
 * picture on top, then the name, date and venue, price and a round arrow.
 */
function EventGridCard({ event }) {
  const date = new Date(event.startDate).toLocaleString("en-GB", {
    weekday: "short",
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
      className="grid-card"
      href={`/?event=${encodeURIComponent(event.id)}`}
      aria-label={`View tickets for ${event.title}`}
    >
      <span className="grid-card__media">
        <SafeImage
          src={event.imageUrl}
          loading="lazy"
          fallback={
            <span className="grid-card__placeholder" aria-hidden="true">
              {event.title.slice(0, 2).toUpperCase()}
            </span>
          }
        />
        {soldOut && <span className="grid-card__tag grid-card__tag--hot">Sold out</span>}
        {almostGone && <span className="grid-card__tag grid-card__tag--hot">{seatsLeft} left</span>}
      </span>

      <span className="grid-card__body">
        <span className="grid-card__text">
          <strong className="grid-card__title">{event.title}</strong>
          <span className="grid-card__meta">
            {date} · {event.location}
          </span>
          <span className="grid-card__chips">
            {event.category && <span className="chip">{event.category}</span>}
            {price !== null && (
              <span className="chip chip--accent">{price === 0 ? "Free" : `from ${price.toLocaleString("en-US")} EGP`}</span>
            )}
          </span>
        </span>

        <span className="grid-card__go" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="m10 6 6 6-6 6" />
          </svg>
        </span>
      </span>
    </a>
  )
}

export default EventGridCard
