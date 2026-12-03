import { useEffect, useRef, useState } from "react"
import EventCard from "../Components/EventCard"
import EventSearch from "../Components/EventSearch"
import CategorySidebar from "../Components/CategorySidebar"
import { getEvents } from "../services/eventService"
import "./HomePage.css"
import "./Home.css"

const SLIDE_MS = 6000

function HomePage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const [slide, setSlide] = useState(0)
  const [category, setCategory] = useState("")
  const [canGoBack, setCanGoBack] = useState(false)
  const [canGoForward, setCanGoForward] = useState(false)
  const carouselRef = useRef(null)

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
  const slides = events.filter((event) => event.imageUrl)
  const featured = slides[slide % Math.max(slides.length, 1)]

  useEffect(() => {
    if (slides.length < 2) return
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return

    const timer = setInterval(() => setSlide((i) => (i + 1) % slides.length), SLIDE_MS)
    return () => clearInterval(timer)
  }, [slides.length])

  // Sidebar categories come from the events themselves.
  const categories = [...new Set(events.map((event) => event.category).filter(Boolean))]
  const shownEvents = category ? events.filter((event) => event.category === category) : events

  useEffect(() => {
    const carousel = carouselRef.current
    if (!carousel) return

    function updateArrows() {
      const maxScroll = carousel.scrollWidth - carousel.clientWidth
      setCanGoBack(carousel.scrollLeft > 2)
      setCanGoForward(carousel.scrollLeft < maxScroll - 2)
    }

    updateArrows()
    carousel.addEventListener("scroll", updateArrows, { passive: true })

    const observer = new ResizeObserver(updateArrows)
    observer.observe(carousel)

    return () => {
      carousel.removeEventListener("scroll", updateArrows)
      observer.disconnect()
    }
  }, [shownEvents.length, loading, error])

  function moveUpcoming(direction) {
    const carousel = carouselRef.current
    const card = carousel?.querySelector(".event-card")
    if (!card) return

    const gap = parseFloat(getComputedStyle(carousel).columnGap) || 0
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches

    carousel.scrollBy({
      left: direction * (card.getBoundingClientRect().width + gap),
      behavior: reduceMotion ? "auto" : "smooth",
    })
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

          <h1>Every campus event, one tap away</h1>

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
          <CategorySidebar categories={categories} active={category} onChange={setCategory} />
        )}

        <div className="events-toolbar" id="upcoming-events">
          <h2 id="upcoming-events-title">{category || "Upcoming events"}</h2>

          {!loading && !error && shownEvents.length > 0 && (
            <div className="carousel-controls">
              <button
                type="button"
                aria-label="Previous events"
                aria-controls="events-carousel"
                disabled={!canGoBack}
                onClick={() => moveUpcoming(-1)}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="m14 6-6 6 6 6" />
                </svg>
              </button>

              <button
                type="button"
                aria-label="Next events"
                aria-controls="events-carousel"
                disabled={!canGoForward}
                onClick={() => moveUpcoming(1)}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="m10 6 6 6-6 6" />
                </svg>
              </button>
            </div>
          )}
        </div>

        {loading && <p role="status">Loading events…</p>}
        {error && <p role="alert">{error}</p>}

        {!loading && !error && (
          shownEvents.length === 0 ? (
            <p>No events here yet. Check back soon.</p>
          ) : (
            <section
              id="events-carousel"
              className="event-carousel"
              aria-labelledby="upcoming-events-title"
              tabIndex={0}
              ref={carouselRef}
            >
              {shownEvents.map((event) => (
                <EventCard key={event.id} event={event} />
              ))}
            </section>
          )
        )}
      </main>
    </>
  )
}

export default HomePage
