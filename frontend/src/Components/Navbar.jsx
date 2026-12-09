import { useEffect, useRef, useState } from "react"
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

/**
 * The name button on the right. Clicking it opens the profile menu
 * (Activity + Log out), so those links don't crowd the main tabs.
 */
function ProfileMenu({ session, page }) {
  const [open, setOpen] = useState(false)
  const boxRef = useRef(null)

  // Close the menu when clicking outside it or pressing Escape.
  useEffect(() => {
    if (!open) return
    function onClick(event) {
      if (!boxRef.current?.contains(event.target)) setOpen(false)
    }
    function onKey(event) {
      if (event.key === "Escape") setOpen(false)
    }
    document.addEventListener("mousedown", onClick)
    document.addEventListener("keydown", onKey)
    return () => {
      document.removeEventListener("mousedown", onClick)
      document.removeEventListener("keydown", onKey)
    }
  }, [open])

  const name = session.name || "Profile"
  const isParticipant = session.role !== "ORGANIZER" && session.role !== "ADMIN"

  return (
    <div className="profile-menu" ref={boxRef}>
      <button
        type="button"
        className={open ? "profile-menu__trigger is-open" : "profile-menu__trigger"}
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen(!open)}
      >
        <span className="profile-menu__avatar" aria-hidden="true">
          {name.trim().charAt(0).toUpperCase()}
        </span>
        <span className="profile-menu__name">{name.split(" ")[0]}</span>
        <svg className="profile-menu__chevron" viewBox="0 0 24 24" aria-hidden="true">
          <path d="m6 9 6 6 6-6" />
        </svg>
      </button>

      {open && (
        <div className="profile-menu__list" role="menu">
          <p className="profile-menu__who">
            <strong>{name}</strong>
            {session.email && <span>{session.email}</span>}
          </p>
          {isParticipant && (
            <a
              role="menuitem"
              className={page === "history" ? "profile-menu__item is-active" : "profile-menu__item"}
              href={pageUrl("history")}
            >
              Activity
            </a>
          )}
          <button
            type="button"
            role="menuitem"
            className="profile-menu__item profile-menu__item--logout"
            onClick={() => {
              logout()
              window.location.assign("/")
            }}
          >
            Log out
          </button>
        </div>
      )}
    </div>
  )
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
            <ProfileMenu session={session} page={page} />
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
