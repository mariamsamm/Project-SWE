import { useEffect, useState } from "react"
import ArenaPreview from "../Components/arena/ArenaPreview"
import { arenaForEvent } from "../Components/arena/arenaModel"
import SeatPicker from "../Components/SeatPicker"
import TicketBooking from "../Components/TicketBooking"
import { getEvents } from "../services/eventService"
import { getArenaMap } from "../services/arenaService"
import { getSeatMap } from "../services/seatService"
import SafeImage from "../Components/SafeImage"
import { FollowButton, InterestButton } from "../Components/SocialButtons"
import { pageUrl } from "../utils/navigation"

function EventDetailsPage({ eventId }) {
  const [event, setEvent] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const [seatMap, setSeatMap] = useState(null)
  const [arena, setArena] = useState(null)

  useEffect(() => {
    let active = true

    async function loadEvent() {
      try {
        const events = await getEvents()
        const match = events.find((item) => String(item.id) === eventId)

        // Events with a seat map show the seat picker instead of the ticket counter.
        // If the seat map can't load, the normal ticket counter still works.
        // Standing arenas show the arena in 3D above the normal ticket counter.
        const [map, arenaMap] = match
          ? await Promise.all([
              getSeatMap(match.id).catch(() => null),
              getArenaMap(match.id).catch(() => null),
            ])
          : [null, null]

        if (active) {
          setEvent(match ?? null)
          setSeatMap(map?.enabled ? map : null)
          setArena(map?.enabled || !match ? null : arenaForEvent(arenaMap, match.ticketCategories ?? []))
        }
      } catch {
        if (active) {
          setError("We couldn't load this event. Please try again.")
        }
      } finally {
        if (active) setLoading(false)
      }
    }

    loadEvent()

    return () => {
      active = false
    }
  }, [eventId])

  return (
    <main className="event-details">
        
      {loading && <p role="status">Loading event…</p>}
      {error && <p role="alert">{error}</p>}
      {!loading && !error && !event && <h1>Event not found</h1>}

      {!loading && !error && event && (
        <article className={seatMap ? "event-details__card has-seat-map" : "event-details__card"}>
          <SafeImage src={event.imageUrl} />

          {arena && <ArenaPreview arena={arena} title={event.title} />}

          <div className="event-details__body">
            <span>{event.category}</span>
            <h1>{event.title}</h1>
            <div className="event-organizer">
              {event.organizerId && (
                <>
                  <span>
                    By <a href={pageUrl("organizer-profile", { id: event.organizerId })}>{event.organizerName || "the organizer"}</a>
                  </span>
                  <FollowButton organizerId={event.organizerId} />
                </>
              )}
              <InterestButton eventId={event.id} />
            </div>
            <p>{event.description}</p>

            <dl>
              <dt>Date and time</dt>
              <dd>
                <time dateTime={event.startDate}>
                  {new Date(event.startDate).toLocaleString("en-GB", {
                    dateStyle: "long",
                    timeStyle: "short",
                    timeZone: "Africa/Cairo",
                  })}
                </time>
                {" · Cairo time"}
              </dd>

              <dt>Location</dt>
              <dd>{event.location}</dd>

              <dt>Registration approval</dt>
              <dd>
                {event.approvalMode === "MANUAL"
                  ? "Requires organizer approval"
                  : "Automatic approval"}
              </dd>
            </dl>

          </div>

          {seatMap ? (
            <SeatPicker event={event} initialMap={seatMap} />
          ) : (
            <TicketBooking key={event.id} event={event} />
          )}

        </article>
      )}
    </main>
  )
}

export default EventDetailsPage