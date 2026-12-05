// Turns the event's seat map (rows × seats per row, split into price zones)
// into real 3D positions: curved rows around the stage, each row a bit higher.
import { column, rowInfo } from "../seatLayout"

const SEAT_W = 0.6 // seat to seat along a row
const ROW_D = 0.95 // row to row
const RISE = 0.24 // each row is higher than the one in front
const AISLE = 1.1 // middle aisle width
const ZONE_GAP = 0.7 // walkway between price zones
const CENTRE_Z = -3 // rows curve around this point (just behind the stage edge)

/**
 * map: { perRow, rows: ["A", "B", …], zones, seats: [{ id, row, number, zoneId }] }
 * returns {
 *   seats: [{ id, x, y, z, rot }]   rot = turn so the chair faces the stage
 *   focus: { x, y, z }               the point every seat looks at
 *   width                            how wide the hall is (for the stage)
 *   centre, radius                   middle of the audience and its size (for the camera)
 * }
 */
export function theatreLayout(map) {
  const rows = rowInfo(map)
  const perRow = Math.max(1, map.perRow)
  const rowLength = (perRow - 1) * SEAT_W + AISLE
  // Front row radius: big enough that the whole row fits in a ~140° curve.
  const firstRadius = Math.max(11.5, rowLength / ((140 * Math.PI) / 180))

  const seats = map.seats.map((seat) => {
    const { col, rightSide } = column(seat, perRow)
    const info = rows[seat.row] ?? { gaps: 0 }
    const radius = firstRadius + seat.row * ROW_D + info.gaps * ZONE_GAP
    // distance from the middle of the row (negative = left when you face the stage)
    const along = col * SEAT_W + (rightSide ? AISLE : 0) - rowLength / 2
    const angle = Math.PI / 2 + along / radius
    const x = -radius * Math.cos(angle)
    const z = CENTRE_Z + radius * Math.sin(angle)
    return {
      id: seat.id,
      x,
      y: seat.row * RISE + info.gaps * RISE,
      z,
      rot: Math.atan2(-x, CENTRE_Z - z),
    }
  })

  let minX = Infinity
  let maxX = -Infinity
  let maxZ = -Infinity
  for (const s of seats) {
    minX = Math.min(minX, s.x)
    maxX = Math.max(maxX, s.x)
    maxZ = Math.max(maxZ, s.z)
  }
  const width = Math.max(18, Math.min(40, maxX - minX + 4))
  const centre = { x: 0, y: 0, z: (firstRadius + CENTRE_Z + maxZ) / 2 }
  const radius = Math.max(maxX - minX, maxZ - (firstRadius + CENTRE_Z)) / 2 + 2

  return { seats, focus: { x: 0, y: 3.6, z: -3 }, width, centre, radius }
}
