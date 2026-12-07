// Standing arena drawn by the organizer, seen from above, in metres.
// The stage is at the top end, the crowd stands below it.
// Every ticket type has one or more rectangles (areas) on the floor, placed anywhere.
//
//   layout = {
//     width, depth,                       the whole arena floor (stage included)
//     stage: { width, depth },            centred at the top
//     zones: [{ id, key, x, y, w, h }],   id = this area, key = its ticket type, rectangle from the top-left corner
//   }
import { ZONE_COLORS } from "../seatLayout"

export const LIMITS = {
  arenaW: [15, 120],
  arenaD: [15, 120],
  stageW: [6, 60],
  stageD: [3, 20],
  zone: 3, // smallest side of an area
}
export const PIT = 1.5 // free space between the stage and the crowd (security pit)
export const SNAP = 0.5
export const PEOPLE_PER_M2 = 2 // comfortable standing crowd

let nextId = 1
/** A new id for an area (only needs to be unique inside this page). */
export const newZoneId = () => `area-${Date.now().toString(36)}-${nextId++}`

const snap = (value) => Math.round(value / SNAP) * SNAP
const clamp = (value, [min, max]) => Math.min(max, Math.max(min, value))

/** Top of the area where people can stand (just below the stage and the pit). */
export const floorTop = (layout) => layout.stage.depth + PIT

export function zoneColor(tickets, key) {
  const index = tickets.findIndex((ticket) => ticket.key === key)
  return ZONE_COLORS[(index < 0 ? 0 : index) % ZONE_COLORS.length]
}

/**
 * First drawing: one band across the floor for each ticket type,
 * the most expensive closest to the stage, each as deep as its share of the tickets.
 */
export function makeArena(tickets) {
  const layout = { width: 40, depth: 50, stage: { width: 18, depth: 8 }, zones: [] }
  return splitIntoBands(layout, tickets)
}

/** Re-split the whole floor into bands (by price, deeper for more tickets). */
export function splitIntoBands(layout, tickets) {
  const ordered = [...tickets].sort((a, b) => (Number(b.price) || 0) - (Number(a.price) || 0))
  const top = floorTop(layout)
  const space = layout.depth - top
  const total = ordered.reduce((sum, ticket) => sum + Math.max(1, Number(ticket.capacity) || 0), 0) || 1
  let y = top
  const zones = ordered.map((ticket, index) => {
    const last = index === ordered.length - 1
    const share = (Math.max(1, Number(ticket.capacity) || 0) / total) * space
    const h = last ? layout.depth - y : Math.max(LIMITS.zone, snap(share))
    const zone = { id: newZoneId(), key: ticket.key, x: 0, y, w: layout.width, h }
    y += h
    return zone
  })
  return fitAll({ ...layout, zones })
}

/** Keep a rectangle inside the floor and at least the smallest size. */
export function fitZone(layout, zone) {
  const top = floorTop(layout)
  const w = Math.min(layout.width, Math.max(LIMITS.zone, zone.w))
  const h = Math.min(layout.depth - top, Math.max(LIMITS.zone, zone.h))
  const x = Math.min(layout.width - w, Math.max(0, zone.x))
  const y = Math.min(layout.depth - h, Math.max(top, zone.y))
  return { ...zone, x: snap(x), y: snap(y), w: snap(w), h: snap(h) }
}

const fitAll = (layout) => ({ ...layout, zones: layout.zones.map((zone) => fitZone(layout, zone)) })

/**
 * Every ticket type needs at least one area: drop the areas of deleted ticket types,
 * and give new ticket types a small area at the back of the floor.
 */
export function syncZones(layout, tickets) {
  const keys = new Set(tickets.map((ticket) => ticket.key))
  const zones = layout.zones.filter((zone) => keys.has(zone.key))
  for (const ticket of tickets) {
    if (zones.some((zone) => zone.key === ticket.key)) continue
    zones.push(newArea(layout, ticket.key))
  }
  return zones.length === layout.zones.length && zones.every((zone, i) => zone === layout.zones[i])
    ? layout
    : { ...layout, zones }
}

/** Arena size changes keep everything centred (the stage stays in the middle of the top). */
export function resizeArena(layout, width, depth) {
  width = snap(clamp(width, LIMITS.arenaW))
  depth = snap(clamp(depth, LIMITS.arenaD))
  const shift = (width - layout.width) / 2
  const stage = {
    width: Math.min(layout.stage.width, width - 2),
    depth: Math.min(layout.stage.depth, depth - LIMITS.zone - PIT),
  }
  const next = { ...layout, width, depth, stage, zones: layout.zones.map((zone) => ({ ...zone, x: zone.x + shift })) }
  return fitAll(next)
}

export function resizeStage(layout, width, depth) {
  const stage = {
    width: snap(clamp(width, [LIMITS.stageW[0], Math.min(LIMITS.stageW[1], layout.width - 2)])),
    depth: snap(clamp(depth, [LIMITS.stageD[0], Math.min(LIMITS.stageD[1], layout.depth - LIMITS.zone - PIT)])),
  }
  return fitAll({ ...layout, stage })
}

/** A small new area for a ticket type, at the back of the floor in the middle. */
function newArea(layout, key) {
  const w = Math.min(10, layout.width)
  const h = 6
  return fitZone(layout, { id: newZoneId(), key, x: (layout.width - w) / 2, y: layout.depth - h, w, h })
}

/** One more area for a ticket type. */
export function addArea(layout, key) {
  return { ...layout, zones: [...layout.zones, newArea(layout, key)] }
}

/** Remove one area (a ticket type always keeps at least one). */
export function removeArea(layout, id) {
  const zone = layout.zones.find((item) => item.id === id)
  if (!zone || layout.zones.filter((item) => item.key === zone.key).length < 2) return layout
  return { ...layout, zones: layout.zones.filter((item) => item.id !== id) }
}

/** Move / resize one area (by its id). */
export function moveZone(layout, id, change) {
  return {
    ...layout,
    zones: layout.zones.map((zone) => (zone.id === id ? fitZone(layout, { ...zone, ...change }) : zone)),
  }
}

/** All areas of a ticket type together: total m² and how many people fit. */
export function categorySize(layout, key) {
  const area = layout.zones.filter((zone) => zone.key === key).reduce((sum, zone) => sum + zone.w * zone.h, 0)
  return { area, fits: Math.floor(area * PEOPLE_PER_M2) }
}

/** Area in m² and a rough number of people who fit comfortably. */
export function zoneSize(zone) {
  const area = zone.w * zone.h
  return { area, fits: Math.floor(area * PEOPLE_PER_M2) }
}

/** Pairs of areas (ids) that overlap. */
export function overlaps(layout) {
  const pairs = []
  layout.zones.forEach((a, i) =>
    layout.zones.slice(i + 1).forEach((b) => {
      if (a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h) pairs.push([a.id, b.id])
    })
  )
  return pairs
}

/* ---------- to / from the backend (areas are matched to ticket types by name) ---------- */

export function toArenaPayload(arena, tickets) {
  if (!arena?.enabled || !arena.layout) return { enabled: false }
  const layout = { ...arena.layout, zones: syncZones(arena.layout, tickets).zones }
  const names = new Map(tickets.map((ticket) => [ticket.key, ticket.name.trim()]))
  return {
    enabled: true,
    layout: {
      width: layout.width,
      depth: layout.depth,
      stage: layout.stage,
      zones: layout.zones.map(({ key, x, y, w, h }) => ({ section: names.get(key) ?? "", x, y, w, h })),
    },
  }
}

export function fromArenaPayload(saved, tickets) {
  const data = saved?.layout
  if (!data?.zones) return makeArena(tickets)
  const byName = new Map(tickets.map((ticket) => [ticket.name.trim().toLowerCase(), ticket.key]))
  const layout = {
    width: Number(data.width) || 40,
    depth: Number(data.depth) || 50,
    stage: { width: Number(data.stage?.width) || 18, depth: Number(data.stage?.depth) || 8 },
    zones: data.zones
      .map((zone) => ({ ...zone, key: byName.get(String(zone.section ?? "").trim().toLowerCase()) }))
      .filter((zone) => zone.key)
      .map(({ key, x, y, w, h }) => ({ id: newZoneId(), key, x: Number(x), y: Number(y), w: Number(w), h: Number(h) })),
  }
  return syncZones(layout, tickets)
}

/**
 * The saved arena of a published event, joined with its ticket types (by name),
 * for the 3D view on the event page. Each area gets its own key (a ticket type can have several areas);
 * categoryId says which ticket type it belongs to.
 */
export function arenaForEvent(saved, categories) {
  const data = saved?.layout
  if (!saved?.enabled || !data?.zones) return null
  const byName = new Map(categories.map((category, index) => [category.name.trim().toLowerCase(), { category, index }]))
  const zones = data.zones
    .map((zone, position) => {
      const match = byName.get(String(zone.section ?? "").trim().toLowerCase())
      if (!match) return null
      return {
        key: `${match.category.id}-${position}`,
        categoryId: String(match.category.id),
        name: match.category.name,
        price: Number(match.category.price) || 0,
        capacity: Number(match.category.capacity ?? match.category.available) || 0,
        color: ZONE_COLORS[match.index % ZONE_COLORS.length],
        x: Number(zone.x),
        y: Number(zone.y),
        w: Number(zone.w),
        h: Number(zone.h),
      }
    })
    .filter(Boolean)
  if (!zones.length) return null
  return {
    width: Number(data.width) || 40,
    depth: Number(data.depth) || 50,
    stage: { width: Number(data.stage?.width) || 18, depth: Number(data.stage?.depth) || 8 },
    zones,
  }
}
