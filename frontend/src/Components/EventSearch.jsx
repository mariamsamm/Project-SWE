import { useState } from "react"
import "./EventSearch.css"
import SafeImage from "./SafeImage"

/**
 * Big glossy search bar (home page hero).
 * Searches the events it is given by title, location and category.
 * status: "loading" | "ready" | "error"
 */
function EventSearch({ events = [], status = "ready" }) {
  const [query, setQuery] = useState("")
  const normalizedQuery = query.trim().toLowerCase()

  const results = normalizedQuery
    ? events
        .filter((event) =>
          `${event.title} ${event.location ?? ""} ${event.category ?? ""}`
            .toLowerCase()
            .includes(normalizedQuery)
        )
        .slice(0, 6)
    : []

  return (
    <div
      className="event-search"
      role="search"
      aria-label="Search events"
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setQuery("")
      }}
      onKeyDown={(e) => {
        if (e.key === "Escape") setQuery("")
      }}
    >
      <label className="event-search__label" htmlFor="event-search">
        Search by event, artist or venue
      </label>

      <div className="event-search__bar">
        <input
          id="event-search"
          type="search"
          value={query}
          placeholder="Search by event, artist or venue"
          autoComplete="off"
          onChange={(e) => setQuery(e.target.value)}
        />
        <span className="event-search__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.5-3.5" />
          </svg>
        </span>
      </div>

      {normalizedQuery && (
        <div className="event-search__results">
          {status === "loading" && <p role="status">Loading events…</p>}
          {status === "error" && <p role="status">Search is unavailable right now.</p>}
          {status === "ready" && results.length === 0 && (
            <p role="status">No matching events.</p>
          )}

          {results.length > 0 && (
            <ul aria-label="Matching events">
              {results.map((event) => (
                <li key={event.id}>
                  <a href={`/?event=${encodeURIComponent(event.id)}`}>
                    <SafeImage src={event.imageUrl} />
                    <span>
                      <strong>{event.title}</strong>
                      <small>{event.location}</small>
                    </span>
                  </a>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}

export default EventSearch
