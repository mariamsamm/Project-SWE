import { useRef, useState } from "react"
import { logout } from "../services/authService"
import { useSession } from "../hooks/useSession"
import { currentPathWithSearch, pageUrl } from "../utils/navigation"
import SlidingPill from "./SlidingPill"
import ThemeToggle from "./ThemeToggle"
import "./Navbar.css"

// How long the pill slides before the next page opens (ms).
const SLIDE_MS = 260

/**
 * Tabs in the middle of the floating navbar (like TickPick's Buy / Sell / Create).
 * Each role sees its own tabs. "Create" stays organizer-only.
 */
function getTabs(session, page) {
  const tabs = [{ label: "Explore", href: "/", active: !page }]

  if (session?.role === "ORGANIZER") {
    tabs.push({
      label: "Dashboard",
      href: pageUrl("organizer"),
      active: ["organizer", "manage-event", "check-in"].includes(page),
    })
    tabs.push({
      label: "Create",
      href: pageUrl("create-event"),
      active: page === "create-event",
    })
  } else if (session?.role === "USHER") {
    tabs.push({
      label: "Ushers",
      href: pageUrl("usher"),
      active: page === "usher" || page === "usher-event",
    })
  } else if (session?.role === "ADMIN") {
    tabs.push({
      label: "Admin",
      href: pageUrl("admin"),
      active: page?.startsWith("admin") || page === "review-event",
    })
  } else {
    tabs.push({
      label: "My tickets",
      href: session
        ? pageUrl("registrations")
        : pageUrl("login", { next: pageUrl("registrations") }),
      active: page === "registrations" || page === "ticket",
    })
    if (session) {
      tabs.push({
        label: "Feedback",
        href: pageUrl("my-feedback"),
        active: ["my-feedback", "feedback", "website-feedback"].includes(page),
      })
    }
  }

  return tabs
}

function Navbar() {
  const session = useSession()
  const page = new URLSearchParams(window.location.search).get("page")
  const tabs = getTabs(session, page)

  const [selected, setSelected] = useState(() => tabs.findIndex((tab) => tab.active))
  const tabsRef = useRef(null)
  const tabRefs = useRef([])

  function openTab(event, index, href) {
    // Let ctrl/cmd-click open a new browser tab as usual.
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.button !== 0) return
    if (index === selected) return

    event.preventDefault()
    setSelected(index)

    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches
    setTimeout(() => window.location.assign(href), reduceMotion ? 0 : SLIDE_MS)
  }

  return (
    <header className="site-header">
      <nav className="site-nav" aria-label="Main navigation">
        <a className="site-brand" href="/">
          Event<span>Hub</span>
        </a>

        <div className="site-tabs" ref={tabsRef}>
          {tabs.map((tab, index) => (
            <a
              key={tab.label}
              ref={(element) => {
                tabRefs.current[index] = element
              }}
              className={index === selected ? "site-tabs__tab is-active" : "site-tabs__tab"}
              href={tab.href}
              aria-current={tab.active ? "page" : undefined}
              onClick={(event) => openTab(event, index, tab.href)}
            >
              {tab.label}
            </a>
          ))}
          <SlidingPill
            containerRef={tabsRef}
            itemRefs={tabRefs}
            index={selected}
            className="site-tabs__pill"
          />
        </div>

        <div className="site-nav__actions">
          <ThemeToggle />
          {session ? (
            <>
              <a
                className="site-nav__link"
                href={pageUrl("profile")}
                aria-current={page === "profile" ? "page" : undefined}
                title="My profile"
              >
                {session.name?.split(" ")[0] || "Profile"}
              </a>
              <button
                type="button"
                className="site-nav__button"
                onClick={() => {
                  logout()
                  window.location.assign("/")
                }}
              >
                Log out
              </button>
            </>
          ) : (
            <>
              <a className="site-nav__link" href={pageUrl("signup")}>
                Sign up
              </a>
              <a
                className="site-nav__button"
                href={pageUrl("login", { next: currentPathWithSearch() })}
              >
                Log in
              </a>
            </>
          )}
        </div>
      </nav>
    </header>
  )
}

export default Navbar
