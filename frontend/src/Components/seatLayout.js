// Shared seat positions for the 2D map and the 3D view (theatre layout):
// rows go from the stage (row 0) to the back, each row has `perRow` seats
// with an aisle in the middle, and a small gap between price areas (zones).

export const ZONE_COLORS = ["#c6ff3d", "#3de8ff", "#ff7ab6", "#ffc53d", "#b48cff", "#7dffb0"]

/** For every row: its zone index (0 = front / most expensive) and how many zone gaps are in front of it. */
export function rowInfo(map) {
  const zoneIndex = new Map(map.zones.map((zone, index) => [zone.id, index]))
  const rows = map.rows.map(() => ({ zone: 0, gaps: 0 }))
  for (const seat of map.seats) rows[seat.row].zone = zoneIndex.get(seat.zoneId) ?? 0

  let gaps = 0
  rows.forEach((row, index) => {
    if (index > 0 && row.zone !== rows[index - 1].zone) gaps++
    row.gaps = gaps
  })
  return rows
}

/** Column (0-based) and whether the seat is right of the middle aisle. */
export function column(seat, perRow) {
  const col = seat.number - 1
  return { col, rightSide: col >= Math.ceil(perRow / 2) }
}

export function zoneColor(map, zoneId) {
  const index = map.zones.findIndex((zone) => zone.id === zoneId)
  return ZONE_COLORS[(index < 0 ? 0 : index) % ZONE_COLORS.length]
}
