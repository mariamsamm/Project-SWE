// Shared seat positions for the 2D map, the 3D view and the organizer's layout editor.
// Two kinds of seat maps:
//   - drawn layout (map.cols is set): the organizer drew it on a grid. Every seat has a grid
//     column `col`; walkways are just empty columns / rows, so positions come straight from the grid.
//   - simple layout (older events): `perRow` seats per row, one aisle in the middle,
//     and a small gap between price zones.

export const ZONE_COLORS = ["#c6ff3d", "#3de8ff", "#ff7ab6", "#ffc53d", "#b48cff", "#7dffb0"]

/** For every row: how many zone gaps are in front of it (simple layout only). */
export function rowInfo(map) {
  if (map.cols) return map.rows.map(() => ({ zone: 0, gaps: 0 }))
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

/** Simple layout: column (0-based) and whether the seat is right of the middle aisle. */
export function column(seat, perRow) {
  const col = seat.number - 1
  return { col, rightSide: col >= Math.ceil(perRow / 2) }
}

/** Left-to-right position of a seat, in seat widths (walkways included). */
export function seatX(seat, map) {
  if (map.cols) return seat.col
  const { col, rightSide } = column(seat, map.perRow)
  return col + (rightSide ? 1 : 0) // the middle aisle is one seat wide
}

/** Position of the right-most seat, in seat widths. */
export function mapWidth(map) {
  return map.cols ? map.cols - 1 : map.perRow
}

export function zoneColor(map, zoneId) {
  const index = map.zones.findIndex((zone) => zone.id === zoneId)
  return ZONE_COLORS[(index < 0 ? 0 : index) % ZONE_COLORS.length]
}

/** Row letters: A … Z, AA, AB … */
export function rowLetter(index) {
  let label = ""
  let n = index + 1
  while (n > 0) {
    label = String.fromCharCode(65 + ((n - 1) % 26)) + label
    n = Math.floor((n - 1) / 26)
  }
  return label
}
