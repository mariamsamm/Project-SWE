import { useSession } from "../hooks/useSession"
import { pageUrl } from "../utils/navigation"
import "./Footer.css"

const REPO_URL = "https://github.com/mariamsamm/Project-SWE"
const YEAR = new Date().getFullYear()

/** Links for each column. Participants get their account pages, staff get their dashboard. */
function getColumns(session) {
  const account = !session
    ? [
        { label: "Log in", href: pageUrl("login") },
        { label: "Sign up", href: pageUrl("signup") },
      ]
    : session.role === "ORGANIZER"
      ? [
          { label: "Dashboard", href: pageUrl("organizer") },
          { label: "Create event", href: pageUrl("create-event") },
          { label: "My activity", href: pageUrl("history") },
          { label: "My profile", href: pageUrl("profile") },
        ]
      : session.role === "ADMIN"
        ? [
            { label: "Admin dashboard", href: pageUrl("admin") },
            { label: "Activity log", href: pageUrl("admin-history") },
          ]
        : [
            { label: "My tickets", href: pageUrl("registrations") },
            { label: "My feedback", href: pageUrl("my-feedback") },
            { label: "My activity", href: pageUrl("history") },
            { label: "My profile", href: pageUrl("profile") },
          ]

  return [
    { title: "Explore", links: [{ label: "All events", href: "/" }] },
    { title: "Account", links: account },
    {
      title: "Help us improve",
      links: [
        { label: "Rate our website", href: pageUrl("website-feedback") },
        { label: "Project on GitHub", href: REPO_URL, external: true },
      ],
    },
  ]
}

/** Bottom of every public page. */
function Footer() {
  const session = useSession()

  return (
    <footer className="site-footer">
      <div className="site-footer__inner">
        <div className="site-footer__about">
          <a className="site-footer__brand" href="/">
            Event<span>Hub</span>
          </a>
          <p>Discover and book university events in one place.</p>
        </div>

        {getColumns(session).map((column) => (
          <nav className="site-footer__column" key={column.title} aria-label={column.title}>
            <h2>{column.title}</h2>
            <ul>
              {column.links.map((link) => (
                <li key={link.label}>
                  <a
                    href={link.href}
                    {...(link.external ? { target: "_blank", rel: "noopener noreferrer" } : {})}
                  >
                    {link.label}
                  </a>
                </li>
              ))}
            </ul>
          </nav>
        ))}
      </div>

      <p className="site-footer__bottom">
        © {YEAR} EventHub · Software Engineering course project, Nile University
      </p>
    </footer>
  )
}

export default Footer
