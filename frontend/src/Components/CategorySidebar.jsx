import { useEffect, useRef, useState } from "react"
import SlidingPill from "./SlidingPill"
import "./CategorySidebar.css"

// Picks an icon from words in the category name, so new categories
// from the database still get a sensible icon.
const ICONS = [
  { words: ["music", "concert"], icon: "music" },
  { words: ["entertain", "party", "festival", "comedy", "show"], icon: "sparkles" },
  { words: ["sport", "match", "tournament", "football", "game"], icon: "sports" },
  { words: ["educat", "workshop", "tech", "course", "training"], icon: "laptop" },
  { words: ["talk", "seminar", "conference", "lecture", "panel"], icon: "mic" },
  { words: ["club", "social", "community", "meetup"], icon: "users" },
  { words: ["art", "culture", "theatre", "theater", "film"], icon: "palette" },
]

function iconFor(category) {
  const name = category.toLowerCase()
  return ICONS.find((item) => item.words.some((word) => name.includes(word)))?.icon ?? "star"
}

function Icon({ name }) {
  const common = {
    viewBox: "0 0 24 24",
    "aria-hidden": "true",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 2,
    strokeLinecap: "round",
    strokeLinejoin: "round",
  }

  switch (name) {
    case "all":
      return (
        <svg {...common}>
          <rect x="4" y="4" width="7" height="7" rx="2" />
          <rect x="13" y="4" width="7" height="7" rx="2" />
          <rect x="4" y="13" width="7" height="7" rx="2" />
          <rect x="13" y="13" width="7" height="7" rx="2" />
        </svg>
      )
    case "music":
      return (
        <svg {...common}>
          <path d="M9 18V5l11-2v13" />
          <circle cx="6" cy="18" r="3" />
          <circle cx="17" cy="16" r="3" />
        </svg>
      )
    case "sports":
      return (
        <svg {...common}>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 3v18M3 12h18M5.6 5.6c3.5 3.5 3.5 9.3 0 12.8M18.4 5.6c-3.5 3.5-3.5 9.3 0 12.8" />
        </svg>
      )
    case "laptop":
      return (
        <svg {...common}>
          <rect x="4" y="5" width="16" height="11" rx="2" />
          <path d="M2 19h20" />
        </svg>
      )
    case "mic":
      return (
        <svg {...common}>
          <rect x="9" y="3" width="6" height="11" rx="3" />
          <path d="M5 11a7 7 0 0 0 14 0M12 18v3" />
        </svg>
      )
    case "users":
      return (
        <svg {...common}>
          <circle cx="9" cy="8" r="3.5" />
          <path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6" />
          <circle cx="17" cy="9" r="2.5" />
          <path d="M16 14c2.8 0 5 2.2 5 5" />
        </svg>
      )
    case "sparkles":
      return (
        <svg {...common}>
          <path d="M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8z" />
          <path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8z" />
        </svg>
      )
    case "palette":
      return (
        <svg {...common}>
          <path d="M12 3a9 9 0 1 0 0 18c1.1 0 2-.9 2-2 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1.1.9-2 2-2h2.4A4.6 4.6 0 0 0 22 9.8C22 6 17.5 3 12 3z" />
          <circle cx="7.5" cy="10.5" r="1" />
          <circle cx="12" cy="7.5" r="1" />
          <circle cx="16.5" cy="10.5" r="1" />
        </svg>
      )
    default:
      return (
        <svg {...common}>
          <path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z" />
        </svg>
      )
  }
}

// Parts of the page the floating sidebar must not cover, and how far into the screen they count.
const COVERED_PARTS = [
  // The moving hero picture at the top: hide until it has scrolled above the middle of the screen.
  { selector: ".home-hero", rootMargin: "0px 0px -55% 0px" },
  // The footer: hide just as it comes up.
  { selector: ".site-footer", rootMargin: "0px 0px -80px 0px" },
]

/** True while the hero picture or the footer is on screen, so the sidebar only shows over the events. */
function useCoveringPartInView() {
  const [visible, setVisible] = useState({})

  useEffect(() => {
    if (!("IntersectionObserver" in window)) return
    // Only the floating (desktop) sidebar hides; on small screens it is a normal bar in the page.
    const floating = window.matchMedia("(min-width: 1101px)")
    const observers = COVERED_PARTS.map(({ selector, rootMargin }) => {
      const element = document.querySelector(selector)
      if (!element) return null
      const observer = new IntersectionObserver(
        ([entry]) => setVisible((current) => ({ ...current, [selector]: entry.isIntersecting && floating.matches })),
        { rootMargin },
      )
      observer.observe(element)
      return observer
    })
    return () => observers.forEach((observer) => observer?.disconnect())
  }, [])

  return Object.values(visible).some(Boolean)
}

/**
 * Floating glass sidebar with one button per event category.
 * categories: category names (built from the events, so it stays dynamic)
 * active: the selected name, or "" for All
 */
function CategorySidebar({ categories, active, onChange }) {
  const items = [{ name: "", label: "All", icon: "all" }].concat(
    categories.map((name) => ({ name, label: name, icon: iconFor(name) }))
  )
  const navRef = useRef(null)
  const itemRefs = useRef([])
  const selected = items.findIndex((item) => item.name === active)
  const hidden = useCoveringPartInView()

  return (
    <nav
      className={hidden ? "category-sidebar is-behind" : "category-sidebar"}
      aria-label="Event categories"
      aria-hidden={hidden || undefined}
      inert={hidden || undefined}
      ref={navRef}
    >
      {items.map((item, index) => (
        <button
          key={item.label}
          ref={(element) => {
            itemRefs.current[index] = element
          }}
          type="button"
          className={item.name === active ? "category-sidebar__item is-active" : "category-sidebar__item"}
          aria-pressed={item.name === active}
          onClick={() => onChange(item.name)}
        >
          <Icon name={item.icon} />
          <span>{item.label}</span>
        </button>
      ))}
      <SlidingPill
        containerRef={navRef}
        itemRefs={itemRefs}
        index={selected}
        className="category-sidebar__pill"
      />
    </nav>
  )
}

export default CategorySidebar
