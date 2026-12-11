import { useEffect } from "react"
import { useSession } from "../hooks/useSession"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import AdminSidebar from "./AdminSidebar"
import OrganizerSidebar from "./OrganizerSidebar"
import UsherSidebar from "./UsherSidebar"

const ROLE_WORDS = { ORGANIZER: "event organizers", ADMIN: "admins", USHER: "ushers" }

function initials(name) {
  return name
    .split(" ")
    .map((word) => word[0])
    .join("")
    .slice(0, 2)
    .toUpperCase()
}

/** Title row at the top of an organizer or admin page, with the logged-in user on the right.
 * `aside` is an optional extra (for example a notification bell) shown beside the user. */
export function StaffHeader({ eyebrow, title, badge, aside, children }) {
  const session = useSession()
  return (
    <header className="organizer__header">
      <div>
        <p className="organizer__eyebrow">{eyebrow}</p>
        <h1>
          {title} {badge}
        </h1>
        {children}
      </div>
      {session && (
        <div className="staff-header-side">
          {aside}
          <div className="organizer__profile">
            <span className="organizer__avatar" aria-hidden="true">
              {initials(session.name)}
            </span>
            <span>
              {session.name}
              <small>{session.email}</small>
            </span>
          </div>
        </div>
      )}
    </header>
  )
}

/**
 * Page frame for organizer, admin and usher pages: checks who is logged in,
 * shows the right side menu, and only then shows the page (`children`).
 * `roles` lists who may open the page, for example ["ADMIN"].
 */
function StaffLayout({ roles, active, pendingCount, eventId, children }) {
  const session = useSession()
  const allowed = Boolean(session) && roles.includes(session.role)

  // Not logged in: send them to log in, then come back here.
  useEffect(() => {
    if (!session) goTo(pageUrl("login", { next: currentPathWithSearch() }))
  }, [session])

  if (!session) {
    return (
      <main className="organizer organizer--message">
        <p role="status">Redirecting to log in…</p>
      </main>
    )
  }

  if (!allowed) {
    const who = roles.map((role) => ROLE_WORDS[role]).join(" and ")
    return (
      <main className="organizer organizer--message">
        <div className="organizer-panel">
          <h1>{roles.length === 1 && roles[0] === "ADMIN" ? "Admins only" : "Staff only"}</h1>
          <p className="organizer-muted">
            You are logged in as {session.name}. This page is for {who}.
          </p>
          <a className="organizer-btn organizer-btn--primary" href="/">
            Back to events
          </a>
        </div>
      </main>
    )
  }

  return (
    <main className="organizer">
      {session.role === "ADMIN" ? (
        <AdminSidebar active={active} pendingCount={pendingCount} />
      ) : session.role === "USHER" ? (
        <UsherSidebar active={active} eventId={eventId} />
      ) : (
        <OrganizerSidebar active={active} />
      )}
      <div className="organizer__content">{children}</div>
    </main>
  )
}

export default StaffLayout
