import { lazy, Suspense, useEffect, useMemo, useRef, useState } from "react"
import {
  countSeats,
  fillAll,
  isWalkway,
  MAX_COLS,
  MAX_ROWS,
  paint,
  previewMap,
  resize,
  rowLabels,
  sectionColor,
  threeWings,
  toggleWalkway,
} from "./seatEditorModel"
import "./SeatLayoutEditor.css"

const SeatView3D = lazy(() => import("./SeatView3D"))

/**
 * The organizer draws the hall on a grid:
 * pick a section as the brush and drag over seats to paint them,
 * click a column number or row letter to turn it into a walkway,
 * and check the result in 3D.
 */
function SeatLayoutEditor({ layout, tickets, title, onChange }) {
  const [brush, setBrush] = useState(tickets[0]?.key ?? null)
  const [preview, setPreview] = useState(false)
  const [camera, setCamera] = useState("map")
  const painting = useRef(false)
  const latest = useRef(layout)

  useEffect(() => {
    latest.current = layout
  }, [layout])

  // If the brush's section was removed, pick the first section again.
  const brushKey = brush === null || tickets.some((ticket) => ticket.key === brush) ? brush : (tickets[0]?.key ?? null)

  const labels = useMemo(() => rowLabels(layout), [layout])
  const counts = useMemo(() => countSeats(layout, tickets), [layout, tickets])
  const total = Object.values(counts).reduce((sum, n) => sum + n, 0)
  const preview3d = useMemo(() => (preview ? previewMap(layout, tickets) : null), [preview, layout, tickets])

  // Seat numbers inside each row (walkways and empty cells are skipped), for screen readers.
  const numbers = useMemo(
    () =>
      layout.cells.map((row) => {
        let n = 0
        return row.map((cell) => (cell ? ++n : 0))
      }),
    [layout]
  )

  function paintAt(target) {
    const cell = target?.closest?.("[data-r]")
    if (!cell) return
    const next = paint(latest.current, Number(cell.dataset.r), Number(cell.dataset.c), brushKey)
    if (next !== latest.current) {
      latest.current = next
      onChange(next)
    }
  }

  function down(event) {
    if (event.button !== undefined && event.button !== 0) return
    if (!event.target.closest("[data-r]")) return
    event.preventDefault()
    painting.current = true
    event.currentTarget.setPointerCapture?.(event.pointerId)
    paintAt(event.target)
  }

  function move(event) {
    if (!painting.current) return
    paintAt(document.elementFromPoint(event.clientX, event.clientY))
  }

  function up() {
    painting.current = false
  }

  function setSize(rows, cols) {
    onChange(resize(layout, rows, cols, brushKey))
  }

  const brushName = tickets.find((ticket) => ticket.key === brushKey)?.name || "No seat"

  return (
    <div className="seat-editor">
      <div className="seat-editor__sizes">
        <label>
          Rows
          <input
            type="number"
            min="1"
            max={MAX_ROWS}
            inputMode="numeric"
            value={layout.rows}
            onChange={(event) => setSize(Number(event.target.value) || 1, layout.cols)}
          />
        </label>
        <span aria-hidden="true">×</span>
        <label>
          Seats across
          <input
            type="number"
            min="2"
            max={MAX_COLS}
            inputMode="numeric"
            value={layout.cols}
            onChange={(event) => setSize(layout.rows, Number(event.target.value) || 2)}
          />
        </label>
        <p className="seat-editor__total">
          <strong>{total.toLocaleString("en-GB")}</strong> seats
        </p>
      </div>

      <div className="seat-editor__brushes" role="radiogroup" aria-label="Paint with">
        {tickets.map((ticket) => (
          <button
            key={ticket.key}
            type="button"
            role="radio"
            aria-checked={brushKey === ticket.key}
            className="seat-editor__brush"
            onClick={() => setBrush(ticket.key)}
          >
            <span className="seat-editor__dot" style={{ background: sectionColor(tickets, ticket.key) }} />
            {ticket.name.trim() || "Unnamed"}
            <small>{counts[ticket.key] ?? 0}</small>
          </button>
        ))}
        <button
          type="button"
          role="radio"
          aria-checked={brushKey === null}
          className="seat-editor__brush"
          onClick={() => setBrush(null)}
        >
          <span className="seat-editor__dot seat-editor__dot--none" />
          No seat
        </button>
      </div>

      <p className="seat-editor__help">
        Drag over seats to paint them with <strong>{brushName}</strong>. Click a column number or row letter to make a
        walkway.
      </p>

      <div className="seat-editor__scroll">
        <div className="seat-editor__stage">STAGE</div>
        <div
          className="seat-editor__grid"
          style={{ gridTemplateColumns: `28px repeat(${layout.cols}, var(--cell))` }}
          onPointerDown={down}
          onPointerMove={move}
          onPointerUp={up}
          onPointerCancel={up}
          role="grid"
          aria-label="Seat layout. The stage is at the top."
        >
          {/* column numbers: click to toggle a walkway */}
          <span />
          {Array.from({ length: layout.cols }, (_, c) => (
            <button
              key={`c${c}`}
              type="button"
              className={layout.aisleCols.includes(c) ? "seat-editor__head is-walkway" : "seat-editor__head"}
              aria-pressed={layout.aisleCols.includes(c)}
              aria-label={`Column ${c + 1}: ${layout.aisleCols.includes(c) ? "walkway, click to add seats" : "click to make a walkway"}`}
              onClick={() => onChange(toggleWalkway(layout, "col", c, brushKey))}
            >
              {c + 1}
            </button>
          ))}

          {layout.cells.map((row, r) => (
            <div key={r} className="seat-editor__row" role="row">
              <button
                type="button"
                className={layout.aisleRows.includes(r) ? "seat-editor__head is-walkway" : "seat-editor__head"}
                aria-pressed={layout.aisleRows.includes(r)}
                aria-label={`Row ${labels[r] || r + 1}: ${layout.aisleRows.includes(r) ? "walkway, click to add seats" : "click to make a walkway"}`}
                onClick={() => onChange(toggleWalkway(layout, "row", r, brushKey))}
              >
                {labels[r] || "↔"}
              </button>
              {row.map((cell, c) => {
                if (isWalkway(layout, r, c)) return <span key={c} className="seat-editor__walk" aria-hidden="true" />
                const color = cell ? sectionColor(tickets, cell) : null
                const name = tickets.find((ticket) => ticket.key === cell)?.name
                return (
                  <button
                    key={c}
                    type="button"
                    data-r={r}
                    data-c={c}
                    className={color ? "seat-editor__cell" : "seat-editor__cell is-empty"}
                    style={color ? { "--seat": color } : undefined}
                    aria-label={
                      color ? `Row ${labels[r]}, seat ${numbers[r][c]}: ${name}` : `Row ${labels[r]}, place ${c + 1}: no seat`
                    }
                    onKeyDown={(event) => {
                      if (event.key === "Enter" || event.key === " ") {
                        event.preventDefault()
                        onChange(paint(layout, r, c, brushKey))
                      }
                    }}
                  />
                )
              })}
            </div>
          ))}
        </div>
      </div>

      <div className="seat-editor__tools">
        <button type="button" onClick={() => onChange(threeWings(layout, brushKey))}>
          Left · middle · right wings
        </button>
        <button type="button" onClick={() => onChange(fillAll(layout, brushKey, true))}>
          Fill empty places
        </button>
        <button type="button" onClick={() => onChange(fillAll(layout, brushKey))}>
          Paint everything
        </button>
        <button type="button" className="seat-editor__preview-btn" aria-expanded={preview} onClick={() => setPreview(!preview)}>
          {preview ? "Hide 3D preview" : "Preview in 3D"}
        </button>
      </div>

      {preview && preview3d && (
        <div className="seat-editor__preview">
          {preview3d.seats.length ? (
            <>
              <Suspense fallback={<div className="seat-view3d seat-view3d--loading">Loading 3D view…</div>}>
                <SeatView3D
                  className="seat-editor__view"
                  map={preview3d}
                  title={title || "Your event"}
                  mode={camera}
                  focusSeat={preview3d.seats[Math.floor(preview3d.seats.length / 2)]}
                />
              </Suspense>
              <div className="seat-editor__cams" role="group" aria-label="Camera">
                <button type="button" aria-pressed={camera === "map"} onClick={() => setCamera("map")}>
                  Whole hall
                </button>
                <button type="button" aria-pressed={camera === "seat"} onClick={() => setCamera("seat")}>
                  From a middle seat
                </button>
              </div>
            </>
          ) : (
            <p className="seat-editor__help">Paint some seats first.</p>
          )}
        </div>
      )}
    </div>
  )
}

export default SeatLayoutEditor
