import { useCallback, useEffect } from "react"
import HistoryList from "../Components/HistoryList"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import { useSession } from "../hooks/useSession"
import { getMyHistory } from "../services/historyService"
import { currentPathWithSearch, goTo, pageUrl } from "../utils/navigation"
import "./AccountPages.css"
import "./OrganizerPages.css"
import "./StaffPages.css"

const INTRO = "Everything you did on EventHub, newest first."

/**
 * ?page=history — "My activity".
 * Organizers and ushers see it inside their dashboard frame, participants as a normal page.
 * Admins are sent to the full activity log.
 */
function MyHistoryPage() {
  const session = useSession()
  const userId = session?.id
  const load = useCallback((params) => getMyHistory(userId, params), [userId])

  useEffect(() => {
    if (!session) goTo(pageUrl("login", { next: currentPathWithSearch() }))
    else if (session.role === "ADMIN") goTo(pageUrl("admin-history", { user: session.id }))
  }, [session])

  if (!session || session.role === "ADMIN") {
    return <main className="account-page"><p role="status">Redirecting…</p></main>
  }

  if (session.role === "ORGANIZER" || session.role === "USHER") {
    return (
      <StaffLayout roles={[session.role]} active="history">
        <StaffHeader eyebrow={session.role === "USHER" ? "Usher" : "Organizer"} title="My activity">
          <p className="organizer-muted staff-header-note">{INTRO}</p>
        </StaffHeader>
        <section className="organizer-panel" aria-label="My activity">
          <HistoryList load={load} />
        </section>
      </StaffLayout>
    )
  }

  return (
    <main className="account-page account-page--wide">
      <h1>My activity</h1>
      <p className="account-page__intro">{INTRO}</p>
      <HistoryList load={load} />
    </main>
  )
}

export default MyHistoryPage
