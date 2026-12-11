import { logout } from "../services/authService"
import { pageUrl } from "../utils/navigation"

const ICONS = {
  events: "M5 6h14v14H5zM5 10h14M9 3v4M15 3v4",
  scan: "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h2v2h-2zM18 18h2v2h-2zM18 14h2M14 18v2",
  history: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2",
  profile: "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0",
  logout: "M15 4h4v16h-4M10 8l-4 4 4 4M6 12h10",
}

function Icon({ name }) {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d={ICONS[name]} />
    </svg>
  )
}

/** Side menu shared by every usher page. `eventId` adds a link back to the scanner of that event. */
function UsherSidebar({ active, eventId }) {
  const links = [
    { id: "events", label: "My events", href: pageUrl("usher") },
    ...(eventId ? [{ id: "scan", label: "Scanner", href: pageUrl("usher-event", { id: eventId }) }] : []),
    { id: "history", label: "My activity", href: pageUrl("history") },
    { id: "profile", label: "My profile", href: pageUrl("profile") },
  ]

  return (
    <aside className="organizer-sidebar">
      <p className="organizer-sidebar__title">Usher</p>
      <nav aria-label="Usher menu">
        <ul>
          {links.map((link) => (
            <li key={link.id}>
              <a
                href={link.href}
                className="organizer-sidebar__link"
                aria-current={active === link.id ? "page" : undefined}
              >
                <Icon name={link.id} />
                {link.label}
              </a>
            </li>
          ))}
        </ul>
      </nav>
      <button
        type="button"
        className="organizer-sidebar__link organizer-sidebar__logout"
        onClick={() => {
          logout()
          window.location.assign("/")
        }}
      >
        <Icon name="logout" />
        Log out
      </button>
    </aside>
  )
}

export default UsherSidebar
