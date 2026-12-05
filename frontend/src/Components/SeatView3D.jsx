import { useEffect, useRef } from "react"
import { SEAT } from "../services/seatService"
import { zoneColor } from "./seatLayout"
import TheatreScene from "./venue3d/TheatreScene"

const CHAIR_RED = "#7a1626"
const TAKEN = "#2b2a33"
const MINE = "#e4ff8a"

/** Mix two hex colours (amount 0 = a, 1 = b). */
function mix(a, b, amount) {
  const pa = parseInt(a.slice(1), 16)
  const pb = parseInt(b.slice(1), 16)
  const ch = (shift) => Math.round(((pa >> shift) & 255) * (1 - amount) + ((pb >> shift) & 255) * amount)
  return `#${((ch(16) << 16) | (ch(8) << 8) | ch(0)).toString(16).padStart(6, "0")}`
}

/**
 * Realistic 3D theatre built from the event's seat map.
 * mode "map": see the whole hall from above and click chairs to pick them.
 * mode "seat": sit in `focusSeat` and look at the stage.
 */
function SeatView3D({ map, title, focusSeat, hoverId, mode = "seat", onSeatClick, onSeatHover, className = "" }) {
  const hostRef = useRef(null)
  const sceneRef = useRef(null)
  // Keep the newest callbacks without rebuilding the 3D scene.
  const handlers = useRef({ onSeatClick, onSeatHover })
  useEffect(() => {
    handlers.current = { onSeatClick, onSeatHover }
  })

  useEffect(() => {
    const scene = new TheatreScene(hostRef.current, {
      onSeatClick: (id) => handlers.current.onSeatClick?.(id),
      onSeatHover: (id) => handlers.current.onSeatHover?.(id),
    })
    sceneRef.current = scene
    return () => {
      scene.dispose()
      sceneRef.current = null
    }
  }, [])

  useEffect(() => {
    sceneRef.current?.setLayout(map, title || "Tonight · Live")
  }, [map, title])

  // Seat colours: price zone colour on a red chair, grey when taken, light green when yours.
  useEffect(() => {
    const byId = new Map(map.seats.map((seat) => [seat.id, seat]))
    sceneRef.current?.paint((id) => {
      const seat = byId.get(id)
      if (!seat) return CHAIR_RED
      if (seat.status === SEAT.MINE || seat.status === SEAT.MY_BOOKED) return MINE
      if (seat.status !== SEAT.AVAILABLE) return TAKEN
      const zoned = mix(CHAIR_RED, zoneColor(map, seat.zoneId), 0.6)
      return id === hoverId ? mix(zoned, "#ffffff", 0.45) : zoned
    })
  }, [map, hoverId])

  useEffect(() => {
    sceneRef.current?.setFocus(focusSeat?.id)
  }, [focusSeat?.id])

  useEffect(() => {
    sceneRef.current?.setMode(mode)
  }, [mode])

  return (
    <div
      ref={hostRef}
      className={`seat-view3d ${className}`}
      role="img"
      aria-label={
        mode === "map"
          ? "3D view of the hall. Use the 2D map to choose seats with the keyboard."
          : `3D view of the stage${focusSeat ? ` from row ${focusSeat.rowLabel}, seat ${focusSeat.number}` : ""}`
      }
    />
  )
}

export default SeatView3D
