import { useEffect, useRef, useState } from "react"
import EventCard from "../Components/EventCard"
import EventGridCard from "../Components/EventGridCard"
import EventSearch from "../Components/EventSearch"
import CategorySidebar from "../Components/CategorySidebar"
import { getEvents } from "../services/eventService"
import "./HomePage.css"
import "./Home.css"

const SLIDE_MS = 6000
const PAGE_SIZE = 8 // cards shown at first, and added by "Load more"
const WEEK_MS = 7 * 24 * 60 * 60 * 1000

function lowestPrice(event) {
  const prices = (event.ticketCategories ?? []).map((ticket) => ticket.price)
  return prices.length ? Math.min(...prices) : 0
}

function HomePage() {
  const [events, setEvents] = useState([])
  const [now] = useState(() => Date.now()) // read the clock once, when the page opens ("This week" filter)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const [slide, setSlide] = useState(0)
  const [category, setCategory] = useState("")
  const [sort, setSort] = useState("soonest")
  const [onlyThisWeek, setOnlyThisWeek] = useState(false)
  const [onlyFree, setOnlyFree] = useState(false)
  const [visible, setVisible] = useState(PAGE_SIZE)
  const [canGoBack, setCanGoBack] = useState(false)
  const [canGoForward, setCanGoForward] = useState(false)
  const suggestedRef = useRef(null)

  // Dark glossy theme for the whole page while the home page is open.
  useEffect(() => {
    document.body.classList.add("theme-dark")
    return () => document.body.classList.remove("theme-dark")
  }, [])

  useEffect(() => {
    let active = true

    async function loadEvents() {
      try {
        const data = await getEvents()
        if (active) setEvents(data)
      } catch {
        if (active) setError("Unable to load events. Please try again later.")
      } finally {
        if (active) setLoading(false)
      }
    }

    loadEvents()

    return () => {
      active = false
    }
  }, [])

  // Hero background slides through the event posters.
  // Pictures that failed to load are left out of the slideshow instead of showing a dark slide.
  const [brokenImages, setBrokenImages] = useState(() => new Set())
  const slides = events.filter((event) => event.imageUrl && !brokenImages.has(event.id))
  const featured = slides[slide % Math.max(slides.length, 1)]

  useEffect(() => {
    if (slides.length < 2) return
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return

    const timer = setInterval(() => setSlide((i) => (i + 1) % slides.length), SLIDE_MS)
    return () => clearInterval(timer)
  }, [slides.length])

  // Sidebar categories come from the events themselves.
  const categories = [...new Set(events.map((event) => event.category).filter(Boolean))]

  // Category + quick filters + sort, then show the first `visible` cards.
  const filtered = events
    .filter((event) => !category || event.category === category)
    .filter((event) => {
      if (!onlyThisWeek) return true
      const start = new Date(event.startDate).getTime()
      return start >= now && start <= now + WEEK_MS
    })
    .filter((event) => !onlyFree || lowestPrice(event) === 0)
    .sort((a, b) =>
      sort === "price"
        ? lowestPrice(a) - lowestPrice(b)
        : String(a.startDate).localeCompare(String(b.startDate))
    )
  const shownEvents = filtered.slice(0, visible)

  // Suggested: the most popular upcoming events (biggest share of seats taken).
  const fillRate = (event) => (event.capacity ? event.registrations / event.capacity : 0)
  const suggested = events
    .filter((event) => new Date(event.startDate).getTime() >= now)
    .sort((a, b) => fillRate(b) - fillRate(a))
    .slice(0, 8)

  // Arrows for the Suggested row.
  useEffect(() => {
    const row = suggestedRef.current
    if (!row) return

    function updateArrows() {
      const maxScroll = row.scrollWidth - row.clientWidth
      setCanGoBack(row.scrollLeft > 2)
      setCanGoForward(row.scrollLeft < maxScroll - 2)
    }

    updateArrows()
    row.addEventListener("scroll", updateArrows, { passive: true })
    const observer = new ResizeObserver(updateArrows)
    observer.observe(row)
    return () => {
      row.removeEventListener("scroll", updateArrows)
      observer.disconnect()
    }
  }, [suggested.length, loading, error])

  function moveSuggested(direction) {
    const row = suggestedRef.current
    const card = row?.querySelector(".event-card")
    if (!card) return
    const gap = parseFloat(getComputedStyle(row).columnGap) || 0
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
    row.scrollBy({
      left: direction * (card.getBoundingClientRect().width + gap),
      behavior: reduceMotion ? "auto" : "smooth",
    })
  }

  // Changing a filter starts the list from the top again.
  function changeFilter(update) {
    update()
    setVisible(PAGE_SIZE)
  }

  return (
    <>
      <section className="home-hero" aria-label="Find events">
        <div className="home-hero__media" aria-hidden="true">
          {slides.map((event, index) => (
            <img
              key={event.id}
              src={event.imageUrl}
              alt=""
              className={index === slide % slides.length ? "is-visible" : ""}
              onError={() => setBrokenImages((current) => new Set(current).add(event.id))}
            />
          ))}
          <span className="home-hero__glow home-hero__glow--purple" />
          <span className="home-hero__glow home-hero__glow--pink" />
        </div>

        <div className="home-hero__content">
          {featured && (
            <a className="home-hero__badge" href={`/?event=${encodeURIComponent(featured.id)}`}>
              <span className="home-hero__dot" aria-hidden="true" />
              Featured · {featured.title}
            </a>
          )}

          <h1>Find it. Pick your seat. Go.</h1>

          <EventSearch
            events={events}
            status={loading ? "loading" : error ? "error" : "ready"}
          />

          <p className="home-hero__tagline">No hidden fees · Pick your own seat</p>

          {slides.length > 1 && (
            <div className="home-hero__dots">
              {slides.map((event, index) => (
                <button
                  key={event.id}
                  type="button"
                  aria-label={`Show ${event.title}`}
                  aria-pressed={index === slide % slides.length}
                  onClick={() => setSlide(index)}
                />
              ))}
            </div>
          )}
        </div>
      </section>

      <main className="home-main">
        {categories.length > 0 && (
          <CategorySidebar
            categories={categories}
            active={category}
            onChange={(name) => changeFilter(() => setCategory(name))}
          />
        )}

        {!loading && !error && suggested.length > 0 && (
          <section className="suggested" aria-labelledby="suggested-title">
            <div className="suggested__header">
              <h2 id="suggested-title">Suggested</h2>
              <div className="carousel-controls">
                <button
                  type="button"
                  aria-label="Previous suggested events"
                  aria-controls="suggested-row"
                  disabled={!canGoBack}
                  onClick={() => moveSuggested(-1)}
                >
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <path d="m14 6-6 6 6 6" />
                  </svg>
                </button>
                <button
                  type="button"
                  aria-label="Next suggested events"
                  aria-controls="suggested-row"
                  disabled={!canGoForward}
                  onClick={() => moveSuggested(1)}
                >
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <path d="m10 6 6 6-6 6" />
                  </svg>
                </button>
              </div>
            </div>
            <div id="suggested-row" className="event-carousel" ref={suggestedRef} tabIndex={0}>
              {suggested.map((event) => (
                <EventCard key={event.id} event={event} />
              ))}
            </div>
          </section>
        )}

        <div className="events-toolbar" id="upcoming-events">
          <div>
            <h2 id="upcoming-events-title">{category || "Upcoming events"}</h2>
            {!loading && !error && (
              <p className="events-toolbar__count">
                {filtered.length} {filtered.length === 1 ? "event" : "events"}
              </p>
            )}
          </div>

          <div className="event-filters" role="group" aria-label="Sort and filter events">
            <button
              type="button"
              aria-pressed={sort === "soonest"}
              onClick={() => changeFilter(() => setSort("soonest"))}
            >
              Soonest
            </button>
            <button
              type="button"
              aria-pressed={sort === "price"}
              onClick={() => changeFilter(() => setSort("price"))}
            >
              Lowest price
            </button>
            <button
              type="button"
              aria-pressed={onlyThisWeek}
              onClick={() => changeFilter(() => setOnlyThisWeek((on) => !on))}
            >
              This week
            </button>
            <button
              type="button"
              aria-pressed={onlyFree}
              onClick={() => changeFilter(() => setOnlyFree((on) => !on))}
            >
              Free
            </button>
          </div>
        </div>

        {loading && <p role="status">Loading events…</p>}
        {error && <p role="alert">{error}</p>}

        {!loading && !error && (
          filtered.length === 0 ? (
            <p className="events-empty">No events match. Try another category or filter.</p>
          ) : (
            <>
              <section className="event-grid" aria-labelledby="upcoming-events-title">
                {shownEvents.map((event) => (
                  <EventGridCard key={event.id} event={event} />
                ))}
              </section>

              {visible < filtered.length && (
                <div className="event-grid__more">
                  <button type="button" onClick={() => setVisible((count) => count + PAGE_SIZE)}>
                    Load more events
                  </button>
                </div>
              )}
            </>
          )
        )}
      </main>
    </>
  )
}

export default HomePage
