import { useEffect, useState } from "react"
import { ACTION_LABELS, actionLabel } from "../services/historyService"
import "./HistoryList.css"

function formatWhen(iso) {
  return new Date(iso).toLocaleString("en-GB", { dateStyle: "medium", timeStyle: "short" })
}

/**
 * The activity list with an action filter and Newer / Older buttons.
 * `load({ action, page })` must return one page from the history API.
 * `showUser` adds the user's name to each line (admin view).
 */
function HistoryList({ load, showUser = false }) {
  const [action, setAction] = useState("")
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [status, setStatus] = useState("loading")

  useEffect(() => {
    let active = true
    load({ action, page })
      .then((result) => {
        if (!active) return
        setData(result)
        setStatus("ready")
      })
      .catch(() => active && setStatus("error"))
    return () => {
      active = false
    }
  }, [load, action, page])

  function changeAction(value) {
    setStatus("loading")
    setAction(value)
    setPage(0)
  }

  function goToPage(number) {
    setStatus("loading")
    setPage(number)
  }

  return (
    <div className="history">
      <div className="history__bar">
        <label className="history__filter">
          Show
          <select value={action} onChange={(e) => changeAction(e.target.value)}>
            <option value="">All actions</option>
            {Object.entries(ACTION_LABELS).map(([code, label]) => (
              <option key={code} value={code}>
                {label}
              </option>
            ))}
          </select>
        </label>
        {data && <span className="history__count">{data.totalItems} in total</span>}
      </div>

      {status === "loading" && <p role="status">Loading activity…</p>}
      {status === "error" && <p role="alert">We couldn&apos;t load the activity. Please refresh.</p>}
      {status === "ready" && data.items.length === 0 && <p className="history__empty">Nothing here yet.</p>}

      {status === "ready" && data.items.length > 0 && (
        <ol className="history__list">
          {data.items.map((item) => (
            <li key={item.id} className={item.success ? "history__item" : "history__item history__item--failed"}>
              <span className="history__dot" aria-hidden="true" />
              <div className="history__body">
                <p className="history__title">
                  {actionLabel(item.action)}
                  {!item.success && <span className="history__tag">Failed</span>}
                </p>
                {item.description && <p className="history__text">{item.description}</p>}
                <p className="history__meta">
                  {showUser && item.userName && <strong>{item.userName} · </strong>}
                  <time dateTime={item.createdAt}>{formatWhen(item.createdAt)}</time>
                </p>
              </div>
            </li>
          ))}
        </ol>
      )}

      {data && data.totalPages > 1 && (
        <nav className="history__pager" aria-label="Activity pages">
          <button type="button" className="btn-secondary" disabled={page === 0} onClick={() => goToPage(page - 1)}>
            ← Newer
          </button>
          <span>
            Page {page + 1} of {data.totalPages}
          </span>
          <button
            type="button"
            className="btn-secondary"
            disabled={page + 1 >= data.totalPages}
            onClick={() => goToPage(page + 1)}
          >
            Older →
          </button>
        </nav>
      )}
    </div>
  )
}

export default HistoryList
