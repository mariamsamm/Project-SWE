// Data for the organizer's seat layout editor.
// The layout is a grid: every cell is a seat of one section (a ticket type key) or empty (null).
// Walkways are whole columns / rows with no seats.
//   { rows, cols, aisleCols: [..], aisleRows: [..], cells: [[key | null, …], …] }
import { rowLetter, ZONE_COLORS } from "./seatLayout"

export const MAX_ROWS = 40
export const MAX_COLS = 50

const emptyRow = (cols) => Array.from({ length: cols }, () => null)

/**
 * First layout when the organizer turns the seat map on: 20 seats per row with a walkway in
 * the middle, most expensive section at the front, each section starting on a new row.
 */
export function makeLayout(tickets, seatsPerRow = 20) {
  const half = Math.ceil(seatsPerRow / 2)
  const cols = seatsPerRow + 1
  const seatCols = Array.from({ length: cols }, (_, c) => c).filter((c) => c !== half)
  const cells = []
  const ordered = [...tickets].sort((a, b) => (Number(b.price) || 0) - (Number(a.price) || 0))
  for (const ticket of ordered) {
    let left = Math.max(1, Number(ticket.capacity) || 0)
    while (left > 0 && cells.length < MAX_ROWS) {
      const row = emptyRow(cols)
      for (const c of seatCols) if (left-- > 0) row[c] = ticket.key
      cells.push(row)
    }
  }
  if (!cells.length) cells.push(emptyRow(cols))
  return { rows: cells.length, cols, aisleCols: [half], aisleRows: [], cells }
}

/** Change the grid size, keeping what was already painted. New seats get `fill`. */
export function resize(layout, rows, cols, fill) {
  rows = Math.max(1, Math.min(MAX_ROWS, rows))
  cols = Math.max(2, Math.min(MAX_COLS, cols))
  const aisleCols = layout.aisleCols.filter((c) => c < cols)
  const aisleRows = layout.aisleRows.filter((r) => r < rows)
  const cells = Array.from({ length: rows }, (_, r) =>
    Array.from({ length: cols }, (_, c) => {
      if (aisleCols.includes(c) || aisleRows.includes(r)) return null
      if (r < layout.rows && c < layout.cols) return layout.cells[r][c]
      return fill
    })
  )
  return { rows, cols, aisleCols, aisleRows, cells }
}

/** Turn a column (or row) into a walkway, or back into seats painted with `fill`. */
export function toggleWalkway(layout, kind, index, fill) {
  const key = kind === "col" ? "aisleCols" : "aisleRows"
  const on = layout[key].includes(index)
  const list = on ? layout[key].filter((i) => i !== index) : [...layout[key], index].sort((a, b) => a - b)
  const next = { ...layout, [key]: list }
  next.cells = layout.cells.map((row, r) =>
    row.map((cell, c) => {
      const hit = kind === "col" ? c === index : r === index
      if (!hit) return cell
      if (!on) return null // became a walkway
      const other = kind === "col" ? layout.aisleRows.includes(r) : layout.aisleCols.includes(c)
      return other ? null : fill
    })
  )
  return next
}

export function isWalkway(layout, r, c) {
  return layout.aisleRows.includes(r) || layout.aisleCols.includes(c)
}

/** Paint one cell (no change on walkways). Returns the same object when nothing changed. */
export function paint(layout, r, c, key) {
  if (isWalkway(layout, r, c) || layout.cells[r]?.[c] === undefined || layout.cells[r][c] === key) return layout
  const cells = layout.cells.slice()
  cells[r] = cells[r].slice()
  cells[r][c] = key
  return { ...layout, cells }
}

/** Fill every seat (or only the empty ones) with one section. */
export function fillAll(layout, key, onlyEmpty = false) {
  return {
    ...layout,
    cells: layout.cells.map((row, r) =>
      row.map((cell, c) => (isWalkway(layout, r, c) ? null : onlyEmpty && cell ? cell : key))
    ),
  }
}

/** Left wing · walkway · middle · walkway · right wing (cross walkways are kept). */
export function threeWings(layout, fill) {
  const a = Math.round(layout.cols / 4)
  const b = Math.round((layout.cols * 3) / 4) - 1
  let next = { ...layout, aisleCols: [] }
  next.cells = layout.cells.map((row, r) =>
    row.map((cell, c) => (layout.aisleRows.includes(r) ? null : layout.aisleCols.includes(c) ? fill : cell))
  )
  for (const c of [a, b]) next = toggleWalkway(next, "col", c, fill)
  return next
}

/** How many seats each section has: { ticketKey: count } */
export function countSeats(layout, tickets) {
  const counts = Object.fromEntries(tickets.map((ticket) => [ticket.key, 0]))
  for (const row of layout.cells) for (const cell of row) if (cell in counts) counts[cell]++
  return counts
}

/** Row letters for the grid: walkway rows get "" and don't use up a letter. */
export function rowLabels(layout) {
  let next = 0
  return Array.from({ length: layout.rows }, (_, r) => (layout.aisleRows.includes(r) ? "" : rowLetter(next++)))
}

export function sectionColor(tickets, key) {
  const index = tickets.findIndex((ticket) => ticket.key === key)
  return index < 0 ? null : ZONE_COLORS[index % ZONE_COLORS.length]
}

/* ---------- to / from the backend ---------- */

/** What the backend saves (see seatService.js). */
export function toPayload(seatMap, tickets) {
  if (!seatMap?.enabled || !seatMap.layout) return { enabled: false }
  const { layout } = seatMap
  const index = new Map(tickets.map((ticket, i) => [ticket.key, i]))
  return {
    enabled: true,
    rows: layout.rows,
    cols: layout.cols,
    seatsPerRow: Math.min(40, Math.max(4, layout.cols)), // for older backends
    aisleCols: layout.aisleCols,
    aisleRows: layout.aisleRows,
    sections: tickets.map((ticket) => ticket.name.trim()),
    grid: layout.cells.map((row) => row.map((cell) => (index.has(cell) ? String(index.get(cell)) : ".")).join("")),
  }
}

/** Saved layout -> editor layout. Sections are matched to ticket types by name. */
export function fromPayload(saved, tickets) {
  if (!saved?.grid?.length) return makeLayout(tickets, saved?.seatsPerRow || 20)
  const byName = new Map(tickets.map((ticket) => [ticket.name.trim().toLowerCase(), ticket.key]))
  const keys = (saved.sections ?? []).map((name) => byName.get(String(name).trim().toLowerCase()) ?? null)
  return {
    rows: saved.rows ?? saved.grid.length,
    cols: saved.cols ?? saved.grid[0].length,
    aisleCols: saved.aisleCols ?? [],
    aisleRows: saved.aisleRows ?? [],
    cells: saved.grid.map((text) => [...text].map((ch) => (ch === "." ? null : (keys[Number(ch)] ?? null)))),
  }
}

/** A seat map like the one participants get, for the organizer's 3D preview (all seats free). */
export function previewMap(layout, tickets) {
  const labels = rowLabels(layout)
  const seats = []
  layout.cells.forEach((row, r) => {
    let number = 0
    row.forEach((cell, c) => {
      if (!cell || !tickets.some((ticket) => ticket.key === cell)) return
      number++
      seats.push({ id: `${r}-${c}`, zoneId: cell, row: r, rowLabel: labels[r], number, col: c, status: "A" })
    })
  })
  return {
    enabled: true,
    cols: layout.cols,
    perRow: layout.cols,
    rows: labels,
    zones: tickets.map((ticket) => ({ id: ticket.key, name: ticket.name, price: Number(ticket.price) || 0 })),
    seats,
  }
}
