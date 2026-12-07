// Standing arena drawn by the organizer, seen from above, in metres.
// The stage is at the top end, the crowd stands below it.
//
//   layout = {
//     width, depth,                         the whole arena floor (stage included)
//     stage: { width, depth, shape, runway: { width, length } }
//                                           centred at the top; shape "rect" | "round" | "thrust" (runway into the crowd)
//     zones:   [{ id, key, label, shape, x, y, w, h }]
//                                           key = ticket type, label = own name (optional), shape "rect" | "ellipse"
//     objects: [{ id, type, label, x, y, w, h }]
//                                           bar, toilets, entrance, exit, merch, first aid
//   }
import { ZONE_COLORS } from "../seatLayout"

export const LIMITS = {
  arenaW: [15, 120],
  arenaD: [15, 120],
  stageW: [6, 60],
  stageD: [3, 20],
  zone: 3, // smallest side of an area
  object: 1, // smallest side of a venue object
}
export const PIT = 1.5 // free space between the stage and the crowd (security pit)
export const SNAP = 0.5
export const PEOPLE_PER_M2 = 2 // comfortable standing crowd

export const STAGE_SHAPES = [
  ["rect", "Straight"],
  ["round", "Rounded front"],
  ["thrust", "With a runway"],
]

/** Venue objects: name, size when added, sign text. */
export const OBJECT_TYPES = {
  bar: { name: "Bar", w: 6, h: 2.5, sign: "BAR" },
  toilets: { name: "Toilets", w: 4, h: 3, sign: "WC" },
  entrance: { name: "Entrance", w: 5, h: 1.5, sign: "ENTRANCE" },
  exit: { name: "Exit", w: 4, h: 1.5, sign: "EXIT" },
  merch: { name: "Merch", w: 4, h: 2.5, sign: "MERCH" },
  firstaid: { name: "First aid", w: 3, h: 2.5, sign: "FIRST AID" },
}

const snap = (value) => Math.round(value / SNAP) * SNAP
const clamp = (value, [min, max]) => Math.min(max, Math.max(min, value))

let nextId = 1
export const newId = (prefix = "area") => `${prefix}-${Date.now().toString(36)}-${nextId++}`
export const newZoneId = () => newId("area")

/** Top of the floor where people can stand (just below the stage and the pit). */
export const floorTop = (layout) => layout.stage.depth + PIT

export function zoneColor(tickets, key) {
  const index = tickets.findIndex((ticket) => ticket.key === key)
  return ZONE_COLORS[(index < 0 ? 0 : index) % ZONE_COLORS.length]
}

/** Fills in anything missing in a layout made by the older version (stage shape, objects, names). */
export function complete(layout) {
  if (layout.objects && layout.stage?.shape && layout.stage?.runway) return layout
  const stage = layout.stage ?? {}
  return {
    ...layout,
    stage: {
      width: stage.width ?? 18,
      depth: stage.depth ?? 8,
      shape: stage.shape ?? "rect",
      runway: { width: stage.runway?.width ?? 3, length: stage.runway?.length ?? 8 },
    },
    zones: (layout.zones ?? []).map((zone) => ({ label: "", shape: "rect", ...zone })),
    objects: layout.objects ?? [],
  }
}

export function makeArena(tickets) {
  return splitIntoBands(complete({ width: 40, depth: 50, stage: { width: 18, depth: 8 }, zones: [] }), tickets)
}

/** Re-split the whole floor into bands (by price, deeper for more tickets). Objects stay. */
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
    const zone = { id: newZoneId(), key: ticket.key, label: "", shape: "rect", x: 0, y, w: layout.width, h }
    y += h
    return zone
  })
  return fitAll({ ...layout, zones })
}

/** Keep an area inside the floor and at least the smallest size. */
export function fitZone(layout, zone) {
  const top = floorTop(layout)
  const w = Math.min(layout.width, Math.max(LIMITS.zone, zone.w))
  const h = Math.min(layout.depth - top, Math.max(LIMITS.zone, zone.h))
  const x = Math.min(layout.width - w, Math.max(0, zone.x))
  const y = Math.min(layout.depth - h, Math.max(top, zone.y))
  return { ...zone, x: snap(x), y: snap(y), w: snap(w), h: snap(h) }
}

/** Keep a venue object inside the arena, off the stage. */
export function fitObject(layout, object) {
  const w = Math.min(layout.width, Math.max(LIMITS.object, object.w))
  const h = Math.min(layout.depth - layout.stage.depth, Math.max(LIMITS.object, object.h))
  const x = Math.min(layout.width - w, Math.max(0, object.x))
  const y = Math.min(layout.depth - h, Math.max(layout.stage.depth, object.y))
  return { ...object, x: snap(x), y: snap(y), w: snap(w), h: snap(h) }
}

const fitAll = (layout) => ({
  ...layout,
  zones: layout.zones.map((zone) => fitZone(layout, zone)),
  objects: (layout.objects ?? []).map((object) => fitObject(layout, object)),
})

/** Every ticket type needs at least one area. */
export function syncZones(stored, tickets) {
  const layout = complete(stored)
  const keys = new Set(tickets.map((ticket) => ticket.key))
  const zones = layout.zones.filter((zone) => keys.has(zone.key))
  for (const ticket of tickets) {
    if (!zones.some((zone) => zone.key === ticket.key)) zones.push(newArea(layout, ticket.key))
  }
  const same = zones.length === layout.zones.length && zones.every((zone, i) => zone === layout.zones[i])
  return same ? layout : { ...layout, zones }
}

/** Arena size changes keep everything centred. */
export function resizeArena(layout, width, depth) {
  width = snap(clamp(width, LIMITS.arenaW))
  depth = snap(clamp(depth, LIMITS.arenaD))
  const shift = (width - layout.width) / 2
  const stage = {
    ...layout.stage,
    width: Math.min(layout.stage.width, width - 2),
    depth: Math.min(layout.stage.depth, depth - LIMITS.zone - PIT),
  }
  const move = (item) => ({ ...item, x: item.x + shift })
  const next = { ...layout, width, depth, stage, zones: layout.zones.map(move), objects: layout.objects.map(move) }
  return fitAll({ ...next, stage: { ...stage, runway: fitRunway(next, stage.runway) } })
}

export function resizeStage(layout, width, depth) {
  const stage = {
    ...layout.stage,
    width: snap(clamp(width, [LIMITS.stageW[0], Math.min(LIMITS.stageW[1], layout.width - 2)])),
    depth: snap(clamp(depth, [LIMITS.stageD[0], Math.min(LIMITS.stageD[1], layout.depth - LIMITS.zone - PIT)])),
  }
  return fitAll({ ...layout, stage: { ...stage, runway: fitRunway({ ...layout, stage }, stage.runway) } })
}

function fitRunway(layout, runway) {
  const maxLength = Math.max(2, layout.depth - layout.stage.depth - 4)
  return {
    width: snap(clamp(runway.width, [2, Math.min(12, layout.stage.width)])),
    length: snap(clamp(runway.length, [2, maxLength])),
  }
}

export const setStageShape = (layout, shape) => ({ ...layout, stage: { ...layout.stage, shape } })

export const resizeRunway = (layout, width, length) => ({
  ...layout,
  stage: { ...layout.stage, runway: fitRunway(layout, { width, length }) },
})

function newArea(layout, key) {
  const w = Math.min(10, layout.width)
  const h = 6
  return fitZone(layout, { id: newZoneId(), key, label: "", shape: "rect", x: (layout.width - w) / 2, y: layout.depth - h, w, h })
}

export const addArea = (layout, key) => ({ ...layout, zones: [...layout.zones, newArea(layout, key)] })

/** Remove one area (a ticket type always keeps at least one). */
export function removeArea(layout, id) {
  const zone = layout.zones.find((item) => item.id === id)
  if (!zone || layout.zones.filter((item) => item.key === zone.key).length < 2) return layout
  return { ...layout, zones: layout.zones.filter((item) => item.id !== id) }
}

export function moveZone(layout, id, change) {
  return { ...layout, zones: layout.zones.map((zone) => (zone.id === id ? fitZone(layout, { ...zone, ...change }) : zone)) }
}

/* ---------- venue objects ---------- */

export function addObject(layout, type) {
  const kind = OBJECT_TYPES[type]
  const object = fitObject(layout, {
    id: newId("obj"),
    type,
    label: "",
    // spread new objects along the back of the arena instead of stacking them
    x: (layout.width - kind.w) / 2 + ((layout.objects.length % 5) - 2) * 7,
    y: layout.depth - kind.h - 1 - Math.floor(layout.objects.length / 5) * 4,
    w: kind.w,
    h: kind.h,
  })
  return { ...layout, objects: [...layout.objects, object] }
}

export function moveObject(layout, id, change) {
  return {
    ...layout,
    objects: layout.objects.map((object) => (object.id === id ? fitObject(layout, { ...object, ...change }) : object)),
  }
}

export const removeObject = (layout, id) => ({ ...layout, objects: layout.objects.filter((object) => object.id !== id) })

/* ---------- areas or objects, by id ---------- */

export function findItem(layout, id) {
  const zone = layout.zones.find((item) => item.id === id)
  if (zone) return { kind: "zone", item: zone }
  const object = layout.objects.find((item) => item.id === id)
  return object ? { kind: "object", item: object } : null
}

export function moveItem(layout, id, change) {
  const found = findItem(layout, id)
  if (!found) return layout
  return found.kind === "zone" ? moveZone(layout, id, change) : moveObject(layout, id, change)
}

/** Own name, e.g. "Golden Circle Left". Empty = default name. */
export function renameItem(layout, id, label) {
  const clean = label.trim().slice(0, 40)
  const rename = (item) => (item.id === id ? { ...item, label: clean } : item)
  return { ...layout, zones: layout.zones.map(rename), objects: layout.objects.map(rename) }
}

export const setZoneShape = (layout, id, shape) => ({
  ...layout,
  zones: layout.zones.map((zone) => (zone.id === id ? { ...zone, shape } : zone)),
})

/** Paste a copied area/object (same size, shape, ticket type) 2 m to the side. Returns { layout, id }. */
export function pasteItem(layout, copied) {
  if (!copied) return { layout, id: null }
  const { kind, item } = copied
  // a copy gets the default name ("Fan Pit 2"), not the same own name
  const copy = { ...item, id: newId(kind === "zone" ? "area" : "obj"), label: "", x: item.x + 2, y: item.y + 2 }
  if (kind === "zone") {
    if (!layout.zones.some((zone) => zone.key === item.key)) return { layout, id: null } // its ticket type was deleted
    const fitted = fitZone(layout, copy)
    return { layout: { ...layout, zones: [...layout.zones, fitted] }, id: fitted.id }
  }
  const fitted = fitObject(layout, copy)
  return { layout: { ...layout, objects: [...layout.objects, fitted] }, id: fitted.id }
}

export const duplicateItem = (layout, id) => pasteItem(layout, findItem(layout, id))

/** Give an area the same size as the copied one (keeps its place). */
export function pasteSize(layout, id, copied) {
  if (!copied) return layout
  return moveItem(layout, id, { w: copied.item.w, h: copied.item.h })
}

export function removeItem(layout, id) {
  const found = findItem(layout, id)
  if (!found) return layout
  return found.kind === "zone" ? removeArea(layout, id) : removeObject(layout, id)
}

/* ---------- sizes and checks ---------- */

export const zoneArea = (zone) => (zone.shape === "ellipse" ? (Math.PI / 4) * zone.w * zone.h : zone.w * zone.h)

export function categorySize(layout, key) {
  const area = layout.zones.filter((zone) => zone.key === key).reduce((sum, zone) => sum + zoneArea(zone), 0)
  return { area, fits: Math.floor(area * PEOPLE_PER_M2) }
}

/** Pairs of areas (ids) that overlap (outer rectangles). */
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
  const layout = syncZones(arena.layout, tickets)
  const names = new Map(tickets.map((ticket) => [ticket.key, ticket.name.trim()]))
  return {
    enabled: true,
    layout: {
      width: layout.width,
      depth: layout.depth,
      stage: layout.stage,
      zones: layout.zones.map(({ key, label, shape, x, y, w, h }) => ({
        section: names.get(key) ?? "",
        ...(label ? { label } : {}),
        shape,
        x,
        y,
        w,
        h,
      })),
      objects: layout.objects.map(({ type, label, x, y, w, h }) => ({ type, ...(label ? { label } : {}), x, y, w, h })),
    },
  }
}

const readStage = (data) => ({
  width: Number(data?.stage?.width) || 18,
  depth: Number(data?.stage?.depth) || 8,
  shape: ["rect", "round", "thrust"].includes(data?.stage?.shape) ? data.stage.shape : "rect",
  runway: { width: Number(data?.stage?.runway?.width) || 3, length: Number(data?.stage?.runway?.length) || 8 },
})

const readObjects = (data) =>
  (data?.objects ?? [])
    .filter((object) => OBJECT_TYPES[object.type])
    .map((object) => ({
      id: newId("obj"),
      type: object.type,
      label: object.label ?? "",
      x: Number(object.x),
      y: Number(object.y),
      w: Number(object.w),
      h: Number(object.h),
    }))

/**
 * A saved arena (this event's, or one reused from another event) for the editor, matched to these ticket types by name.
 * Areas of ticket names that don't exist here go to the ticket type in the same price order (so a reused arena keeps its areas).
 */
export function fromArenaPayload(saved, tickets) {
  const data = saved?.layout
  if (!data?.zones) return makeArena(tickets)
  const byName = new Map(tickets.map((ticket) => [ticket.name.trim().toLowerCase(), ticket.key]))
  const sections = [...new Set(data.zones.map((zone) => String(zone.section ?? "").trim().toLowerCase()))]
  const unmatched = sections.filter((name) => !byName.has(name))
  const free = tickets.filter((ticket) => !sections.includes(ticket.name.trim().toLowerCase()))
  unmatched.forEach((name, i) => free[i] && byName.set(name, free[i].key))
  const layout = complete({
    width: Number(data.width) || 40,
    depth: Number(data.depth) || 50,
    stage: readStage(data),
    zones: data.zones
      .map((zone) => ({ ...zone, key: byName.get(String(zone.section ?? "").trim().toLowerCase()) }))
      .filter((zone) => zone.key)
      .map(({ key, label, shape, x, y, w, h }) => ({
        id: newZoneId(),
        key,
        label: label ?? "",
        shape: shape === "ellipse" ? "ellipse" : "rect",
        x: Number(x),
        y: Number(y),
        w: Number(w),
        h: Number(h),
      })),
    objects: readObjects(data),
  })
  return syncZones(layout, tickets)
}

/** The saved arena of a published event joined with its ticket types, for the 3D view on the event page. */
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
        label: zone.label ?? "",
        shape: zone.shape === "ellipse" ? "ellipse" : "rect",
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
    stage: readStage(data),
    zones,
    objects: readObjects(data),
  }
}
