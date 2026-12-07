import { useCallback, useEffect, useState } from "react"
import HistoryList from "../Components/HistoryList"
import StaffLayout, { StaffHeader } from "../Components/StaffLayout"
import { useSession } from "../hooks/useSession"
import { listUsers } from "../services/authService"
import { getAllHistory } from "../services/historyService"
import { pageUrl } from "../utils/navigation"
import "./OrganizerPages.css"
import "./StaffPages.css"
import "../Components/HistoryList.css"

/**
 * ?page=admin-history            everybody's activity
 * ?page=admin-history&user=ID    one user's activity (opened from the Users page)
 */
function ActivityLog({ userId }) {
  const session = useSession()
  const [users, setUsers] = useState([])
  const [chosen, setChosen] = useState(userId ?? "")

  useEffect(() => {
    listUsers()
      .then(setUsers)
      .catch(() => setUsers([]))
  }, [])

  function chooseUser(value) {
    setChosen(value)
    // Keep the address in sync so the page can be refreshed or shared.
    window.history.replaceState(null, "", value ? pageUrl("admin-history", { user: value }) : pageUrl("admin-history"))
  }

  const load = useCallback(
    (params) => getAllHistory(session.id, { ...params, userId: chosen || null }),
    [session.id, chosen],
  )

  const person = users.find((user) => String(user.id) === String(chosen))

  return (
    <>
      <StaffHeader eyebrow="Admin" title={person ? `Activity of ${person.name}` : "Activity log"}>
        <p className="organizer-muted staff-header-note">Who did what on the platform, newest first.</p>
      </StaffHeader>

      <section className="organizer-panel" aria-label="Activity log">
        <label className="history__filter history__filter--user">
          User
          <select value={chosen} onChange={(e) => chooseUser(e.target.value)}>
            <option value="">Everybody</option>
            {users.map((user) => (
              <option key={user.id} value={user.id}>
                {user.name} ({user.email})
              </option>
            ))}
          </select>
        </label>

        {/* key: start again from page 1 when another user is picked */}
        <HistoryList key={chosen} load={load} showUser={!chosen} />
      </section>
    </>
  )
}

function AdminHistoryPage({ userId }) {
  return (
    <StaffLayout roles={["ADMIN"]} active="history">
      <ActivityLog userId={userId} />
    </StaffLayout>
  )
}

export default AdminHistoryPage
