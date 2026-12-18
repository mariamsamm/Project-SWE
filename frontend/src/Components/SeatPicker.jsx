import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from "react"
import { useSession } from "../hooks/useSession"
import { bookSeats, getSeatMap, holdSeats, releaseSeats, SEAT } from "../services/seatService"
import { formatPrice } from "../utils/format"
import { currentPathWithSearch, pageUrl } from "../utils/navigation"
import { mapWidth, rowInfo, seatX, zoneColor } from "./seatLayout"
import SlidingPill from "./SlidingPill"
import "./SeatPicker.css"

// The 3D view loads three.js only when a seat map is shown (keeps the rest of the site fast).
const SeatView3D = lazy(() => import("./SeatView3D"))

const REFRESH_MS = 5000 // how often the map checks for seats other people took
const SEAT_GAP = 22 // 2D map: distance between seats
const ZONE_GAP = 14
const PAD = 40
const STAGE_H = 56

// Some old computers / browsers can't draw 3D: they get the 2D map only.
const HAS_3D = (() => {
  try {
    return !!document.createElement("canvas").getContext("webgl2")
  } catch {
    return false
  }
})()

/** A good first seat to show in 3D: the middle of the row about a third of the way back. */
function middleSeat(map) {
  if (!map.seats.length) return null
  const rowsWithSeats = [...new Set(map.seats.map((seat) => seat.row))].sort((a, b) => a - b)
  const row = rowsWithSeats[Math.floor(rowsWithSeats.length / 3)]
  const inRow = map.seats.filter((seat) => seat.row === row)
  const middle = mapWidth(map) / 2
  return inRow.reduce((best, seat) => (Math.abs(seatX(seat, map) - middle) < Math.abs(seatX(best, map) - middle) ? seat : best))
}

function mmss(seconds) {
  const s = Math.max(0, Math.floor(seconds))
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`
}

/**
 * Pick your exact seat (theatre layout).
 * Click a free seat to hold it for 10 minutes, click it again to give it back,
 * then "Book" turns the held seats into a normal booking with a ticket code.
 */
function SeatPicker({ event, initialMap }) {
  const session = useSession()
  const isParticipant = session?.role === "PARTICIPANT"

  const [map, setMap] = useState(initialMap)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState("")
  const [focusId, setFocusId] = useState(null)
  const [hoverId, setHoverId] = useState(null)
  const [booking, setBooking] = useState(null)
  const [deadline, setDeadline] = useState(() =>
    initialMap.secondsLeft != null ? Date.now() + initialMap.secondsLeft * 1000 : null,
  )
  const [now, setNow] = useState(() => Date.now())
  const [view, setView] = useState(HAS_3D ? "3d" : "2d") // big area: realistic 3D hall or flat 2D map
  const [camera, setCamera] = useState("map") // 3D: "map" = whole hall, "seat" = sitting in the focus seat
  const busyRef = useRef(false)
  const tabsRef = useRef(null)
  const tabRefs = useRef([])

  // Remember when my hold ends (the backend sends "seconds left").
  const applyMap = useCallback((next) => {
    setMap(next)
    setDeadline(next.secondsLeft != null ? Date.now() + next.secondsLeft * 1000 : null)
  }, [])

  // Keep the map fresh so seats other people take turn grey without reloading.
  useEffect(() => {
    const timer = setInterval(() => {
      if (document.hidden || busyRef.current) return
      getSeatMap(event.id)
        .then(applyMap)
        .catch(() => {})
    }, REFRESH_MS)
    return () => clearInterval(timer)
  }, [event.id, applyMap])

  // Countdown for the 10-minute hold. When the time runs out, ask the backend again (it frees the seats).
  useEffect(() => {
    if (!deadline) return
    const timer = setInterval(() => {
      const time = Date.now()
      setNow(time)
      if (time >= deadline) {
        clearInterval(timer)
        setMessage("Your 10 minutes ran out, so the seats were released. You can choose them again.")
        getSeatMap(event.id)
          .then(applyMap)
          .catch(() => {})
      }
    }, 1000)
    return () => clearInterval(timer)
  }, [deadline, event.id, applyMap])

  const secondsLeft = deadline ? Math.max(0, (deadline - now) / 1000) : null

  const rows = useMemo(() => rowInfo(map), [map])
  const seatsById = useMemo(() => new Map(map.seats.map((seat) => [seat.id, seat])), [map])
  const zonesById = useMemo(() => new Map(map.zones.map((zone) => [zone.id, zone])), [map])
  const mine = map.seats.filter((seat) => seat.status === SEAT.MINE)
  const total = mine.reduce((sum, seat) => sum + (zonesById.get(seat.zoneId)?.price ?? 0), 0)

  // What the 3D camera looks from: the seat I clicked, else my newest seat, else the middle of the front area.
  const focusSeat =
    seatsById.get(focusId) ??
    mine[mine.length - 1] ??
    middleSeat(map) ??
    map.seats[0]

  async function run(action) {
    busyRef.current = true
    setBusy(true)
    setMessage("")
    try {
      await action()
    } catch (caught) {
      setMessage(caught.message || "Something went wrong. Please try again.")
      getSeatMap(event.id)
        .then(applyMap)
        .catch(() => {})
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  function clickSeat(seat) {
    setFocusId(seat.id)
    if (!session) {
      setMessage("login")
      return
    }
    if (!isParticipant) {
      setMessage("Only participant accounts can book seats. You can still look around.")
      return
    }
    if (busy) return
    if (seat.status === SEAT.AVAILABLE) run(async () => applyMap(await holdSeats(event.id, [seat.id])))
    else if (seat.status === SEAT.MINE) run(async () => applyMap(await releaseSeats(event.id, [seat.id])))
  }

  // Clicks and hovers from the 3D view arrive as seat ids.
  function clickSeatId(id) {
    const seat = seatsById.get(id)
    if (seat) clickSeat(seat)
  }

  /** Sit in a seat in the big 3D view. */
  function viewFrom(seat) {
    setFocusId(seat.id)
    setView("3d")
    setCamera("seat")
  }

  function book() {
    run(async () => {
      const result = await bookSeats(event.id)
      setBooking({ ...result, seats: mine })
      applyMap(await getSeatMap(event.id))
    })
  }

  // ----- 2D map geometry -----
  const lastGap = rows.length ? rows[rows.length - 1].gaps : 0
  const width = PAD * 2 + mapWidth(map) * SEAT_GAP
  const height = PAD + STAGE_H + 30 + (rows.length - 1) * SEAT_GAP + lastGap * ZONE_GAP + PAD

  function seatXY(seat) {
    return {
      x: PAD + seatX(seat, map) * SEAT_GAP,
      y: PAD + STAGE_H + 30 + seat.row * SEAT_GAP + rows[seat.row].gaps * ZONE_GAP,
    }
  }

  const hovered = seatsById.get(hoverId) ?? focusSeat
  const hoveredZone = hovered ? zonesById.get(hovered.zoneId) : null
  const freeCount = map.seats.filter((seat) => seat.status === SEAT.AVAILABLE).length

  if (booking) {
    return (
      <section className="seat-picker seat-picker--done" aria-live="polite">
        <span className="seat-picker__done-icon" aria-hidden="true">
          ✓
        </span>
        <h2>{booking.status === "PENDING" ? "Booking sent!" : "You're going!"}</h2>
        <p>
          {booking.seats.map((seat) => `${seat.rowLabel}${seat.number}`).join(", ")} · Ticket code{" "}
          <strong>{booking.ticketCode}</strong>
        </p>
        {booking.status === "PENDING" && (
          <p className="seat-picker__muted">The organizer approves each booking. You'll get a notification.</p>
        )}
        <a className="btn-primary" href={pageUrl("registrations")}>
          See my tickets
        </a>
      </section>
    )
  }

  return (
    <section className="seat-picker" aria-labelledby="seat-picker-title">
      <header className="seat-picker__head">
        <div>
          <h2 id="seat-picker-title">Choose your seats</h2>
          <p className="seat-picker__muted">
            {freeCount.toLocaleString("en-GB")} seats free · click a seat to hold it for 10 minutes · see the stage from any seat
          </p>
        </div>
        <ul className="seat-picker__legend" aria-label="Seat colours">
          {map.zones.map((zone) => (
            <li key={zone.id}>
              <span className="seat-dot" style={{ background: zoneColor(map, zone.id) }} />
              {zone.name} · {zone.price > 0 ? formatPrice(zone.price) : "Free"}
            </li>
          ))}
          <li>
            <span className="seat-dot seat-dot--mine" /> Your seats
          </li>
          <li>
            <span className="seat-dot seat-dot--taken" /> Taken
          </li>
        </ul>
      </header>

      <div className="seat-picker__body">
        <div className="seat-picker__main">
          {HAS_3D && (
            <div className="seat-picker__tabs" ref={tabsRef} role="group" aria-label="Map style">
              {[
                ["3d", "3D view"],
                ["2d", "2D map"],
              ].map(([key, label], index) => (
                <button
                  key={key}
                  ref={(el) => (tabRefs.current[index] = el)}
                  type="button"
                  className={view === key ? "is-active" : ""}
                  aria-pressed={view === key}
                  onClick={() => setView(key)}
                >
                  {label}
                </button>
              ))}
              <SlidingPill
                containerRef={tabsRef}
                itemRefs={tabRefs}
                index={view === "3d" ? 0 : 1}
                className="seat-picker__tabs-pill"
              />
            </div>
          )}

          {view === "3d" ? (
            <div className="seat-picker__hall">
              <Suspense fallback={<div className="seat-view3d seat-view3d--big seat-view3d--loading">Loading 3D view…</div>}>
                <SeatView3D
                  className="seat-view3d--big"
                  map={map}
                  title={event.title}
                  mode={camera}
                  focusSeat={focusSeat}
                  hoverId={hoverId}
                  onSeatClick={clickSeatId}
                  onSeatHover={setHoverId}
                />
              </Suspense>

              <div className="seat-picker__cams" role="group" aria-label="Camera">
                <button type="button" aria-pressed={camera === "map"} onClick={() => setCamera("map")}>
                  Whole hall
                </button>
                <button type="button" aria-pressed={camera === "seat"} onClick={() => setCamera("seat")} disabled={!focusSeat}>
                  View from seat
                </button>
              </div>

              <p className="seat-picker__view-label" aria-live="polite">
                {camera === "seat" && focusSeat ? (
                  <>
                    View from{" "}
                    <strong>
                      Row {focusSeat.rowLabel} · Seat {focusSeat.number}
                    </strong>
                    <span>Drag to look around</span>
                  </>
                ) : (
                  <>
                    <strong>Click a chair to pick it</strong>
                    <span>Drag to tilt · scroll to zoom</span>
                  </>
                )}
              </p>
            </div>
          ) : (
            <div className="seat-picker__map">
              <svg viewBox={`0 0 ${width} ${height}`} role="group" aria-label="Seat map. The stage is at the top.">
                <rect className="seat-map__stage" x={PAD} y={PAD - 10} width={width - PAD * 2} height={STAGE_H} rx="14" />
                <text className="seat-map__stage-label" x={width / 2} y={PAD - 10 + STAGE_H / 2} dominantBaseline="central">
                  STAGE
                </text>

                {map.rows.map((label, index) => {
                  const y = PAD + STAGE_H + 30 + index * SEAT_GAP + rows[index].gaps * ZONE_GAP
                  if (!label) return null // walkway row
                  return (
                    <g key={label} className="seat-map__row-label">
                      <text x={PAD - 22} y={y} dominantBaseline="central">
                        {label}
                      </text>
                      <text x={width - PAD + 22} y={y} dominantBaseline="central">
                        {label}
                      </text>
                    </g>
                  )
                })}

                {map.seats.map((seat) => {
                  const { x, y } = seatXY(seat)
                  const zone = zonesById.get(seat.zoneId)
                  const free = seat.status === SEAT.AVAILABLE
                  const mineSeat = seat.status === SEAT.MINE || seat.status === SEAT.MY_BOOKED
                  const label = `Row ${seat.rowLabel}, seat ${seat.number}, ${zone?.name ?? ""}, ${
                    zone?.price > 0 ? formatPrice(zone.price) : "free"
                  }${free ? "" : mineSeat ? ", yours" : ", taken"}`
                  return (
                    <circle
                      key={seat.id}
                      cx={x}
                      cy={y}
                      r={free || mineSeat ? 7.5 : 6}
                      className={`seat-map__seat seat-map__seat--${seat.status}${seat.id === focusSeat?.id ? " is-focus" : ""}`}
                      style={
                        free
                          ? { fill: zoneColor(map, seat.zoneId) }
                          : mineSeat
                            ? { fill: zoneColor(map, seat.zoneId) }
                            : undefined
                      }
                      role="button"
                      tabIndex={free || seat.status === SEAT.MINE ? 0 : -1}
                      aria-label={label}
                      aria-pressed={seat.status === SEAT.MINE}
                      onClick={() => clickSeat(seat)}
                      onKeyDown={(e) => {
                        if (e.key === "Enter" || e.key === " ") {
                          e.preventDefault()
                          clickSeat(seat)
                        }
                      }}
                      onMouseEnter={() => setHoverId(seat.id)}
                      onMouseLeave={() => setHoverId(null)}
                      onFocus={() => setHoverId(seat.id)}
                    />
                  )
                })}
                {/* middle aisle (simple layouts; drawn layouts show their walkways as gaps) */}
                {!map.cols && (
                  <line
                    className="seat-map__aisle"
                    x1={PAD + Math.ceil(map.perRow / 2) * SEAT_GAP}
                    x2={PAD + Math.ceil(map.perRow / 2) * SEAT_GAP}
                    y1={PAD + STAGE_H + 18}
                    y2={height - PAD + 10}
                  />
                )}
              </svg>
            </div>
          )}
        </div>

        <aside className="seat-picker__side">
          {/* With the 2D map, a small 3D window shows the view from the seat you picked */}
          {view === "2d" && HAS_3D && (
            <div className="seat-picker__view">
              <Suspense fallback={<div className="seat-view3d seat-view3d--loading">Loading 3D view…</div>}>
                <SeatView3D map={map} title={event.title} mode="seat" focusSeat={focusSeat} />
              </Suspense>
              {focusSeat && (
                <p className="seat-picker__view-label">
                  View from{" "}
                  <strong>
                    Row {focusSeat.rowLabel} · Seat {focusSeat.number}
                  </strong>
                  <span>Drag to look around</span>
                </p>
              )}
            </div>
          )}

          {hovered && hoveredZone && (
            <p className="seat-picker__hover" aria-live="polite">
              Row {hovered.rowLabel} · Seat {hovered.number} · {hoveredZone.name} ·{" "}
              {hoveredZone.price > 0 ? formatPrice(hoveredZone.price) : "Free"}
            </p>
          )}

          <div className="seat-picker__summary">
            <div className="seat-picker__summary-top">
              <strong>
                {mine.length ? `${mine.length} ${mine.length === 1 ? "seat" : "seats"} held` : "No seats chosen yet"}
              </strong>
              {secondsLeft != null && mine.length > 0 && (
                <span className={secondsLeft < 60 ? "seat-timer is-urgent" : "seat-timer"} aria-live="off">
                  ⏱ {mmss(secondsLeft)}
                </span>
              )}
            </div>

            {mine.length > 0 && (
              <ul className="seat-picker__chosen">
                {mine.map((seat) => (
                  <li key={seat.id}>
                    <span className="seat-dot" style={{ background: zoneColor(map, seat.zoneId) }} />
                    Row {seat.rowLabel} · Seat {seat.number}
                    <span>{formatPrice(zonesById.get(seat.zoneId)?.price ?? 0)}</span>
                    {HAS_3D && (
                      <button
                        type="button"
                        className="seat-picker__see"
                        aria-label={`See the stage from row ${seat.rowLabel} seat ${seat.number}`}
                        onClick={() => viewFrom(seat)}
                      >
                        View
                      </button>
                    )}
                    <button
                      type="button"
                      aria-label={`Remove row ${seat.rowLabel} seat ${seat.number}`}
                      onClick={() => clickSeat(seat)}
                    >
                      ×
                    </button>
                  </li>
                ))}
              </ul>
            )}

            {message === "login" ? (
              <p className="seat-picker__message">
                <a href={pageUrl("login", { next: currentPathWithSearch() })}>Log in</a> to choose seats.
              </p>
            ) : (
              message && (
                <p className="seat-picker__message" role="alert">
                  {message}
                </p>
              )
            )}

            <button type="button" className="btn-primary seat-picker__book" disabled={!mine.length || busy} onClick={book}>
              {busy ? "Please wait…" : mine.length ? `Book ${mine.length} · ${formatPrice(total)}` : "Pick seats on the map"}
            </button>
          </div>
        </aside>
      </div>
    </section>
  )
}

export default SeatPicker
