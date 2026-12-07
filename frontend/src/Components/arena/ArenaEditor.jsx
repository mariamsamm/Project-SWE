import { lazy, Suspense, useMemo, useRef, useState } from "react"
import {
  addArea,
  categorySize,
  floorTop,
  LIMITS,
  moveZone,
  overlaps,
  PEOPLE_PER_M2,
  PIT,
  removeArea,
  resizeArena,
  resizeStage,
  splitIntoBands,
  syncZones,
  zoneColor,
} from "./arenaModel"
import "./ArenaEditor.css"

const ArenaView3D = lazy(() => import("./ArenaView3D"))

const M = 3 // margin around the arena in the drawing (metres), room for the handles
const EDGE = 0.9 // how thick the invisible "grab here to resize" strips are (metres)
const CURSORS = { n: "ns-resize", s: "ns-resize", e: "ew-resize", w: "ew-resize", ne: "nesw-resize", sw: "nesw-resize", nw: "nwse-resize", se: "nwse-resize" }
const fmt = (value) => (Number.isInteger(value) ? value : value.toFixed(1))

/**
 * The organizer draws the standing arena seen from above, with the mouse:
 *   drag the arena's edges to change its size,
 *   drag the stage's edges to change the stage,
 *   drag an area to move it, drag its edges or corners to resize it.
 * A ticket type can have as many areas as the organizer wants ("+ Add area"), placed anywhere.
 * Keyboard: pick an area, then arrows move it (Shift + arrows resize it).
 */
function ArenaEditor({ layout: stored, tickets, title, onChange }) {
  const layout = useMemo(() => syncZones(stored, tickets), [stored, tickets])
  const [selected, setSelected] = useState(null)
  const [preview, setPreview] = useState(false)
  const [camera, setCamera] = useState("map")
  const svgRef = useRef(null)
  const drag = useRef(null)

  const selectedId = layout.zones.some((zone) => zone.id === selected) ? selected : (layout.zones[0]?.id ?? null)
  const selectedZone = layout.zones.find((zone) => zone.id === selectedId)
  const nameOf = (key) => tickets.find((ticket) => ticket.key === key)?.name.trim() || "Unnamed"
  const capacityOf = (key) => Number(tickets.find((ticket) => ticket.key === key)?.capacity) || 0
  // "Golden Circle 2" when a ticket type has several areas
  const areaName = (zone) => {
    const same = layout.zones.filter((item) => item.key === zone.key)
    return same.length > 1 ? `${nameOf(zone.key)} ${same.indexOf(zone) + 1}` : nameOf(zone.key)
  }
  const areaNameById = (id) => {
    const zone = layout.zones.find((item) => item.id === id)
    return zone ? areaName(zone) : ""
  }
  const clash = useMemo(() => overlaps(layout), [layout])
  const top = floorTop(layout)
  const stageX = (layout.width - layout.stage.width) / 2

  const arena3d = useMemo(
    () =>
      preview
        ? {
            ...layout,
            zones: layout.zones.map((zone) => ({
              ...zone,
              key: zone.id, // the 3D view picks areas, not ticket types
              name: nameOf(zone.key),
              color: zoneColor(tickets, zone.key),
              capacity: capacityOf(zone.key),
            })),
          }
        : null,
    [preview, layout, tickets]
  )

  /* ----- mouse / touch dragging ----- */

  // Screen pixels -> metres. During a drag we keep the scale from the start of the drag,
  // otherwise growing the arena would zoom the drawing out and the edge would run away.
  function toMetres(event, matrix = svgRef.current.getScreenCTM().inverse()) {
    const point = svgRef.current.createSVGPoint()
    point.x = event.clientX
    point.y = event.clientY
    return point.matrixTransform(matrix)
  }

  function down(event) {
    const handle = event.target.closest("[data-drag]")
    if (!handle || (event.button !== undefined && event.button !== 0)) return
    event.preventDefault()
    const { drag: kind, id } = handle.dataset
    if (id) setSelected(id)
    const matrix = svgRef.current.getScreenCTM().inverse()
    drag.current = { kind, id, matrix, from: toMetres(event, matrix), start: layout }
    svgRef.current.setPointerCapture?.(event.pointerId)
  }

  function move(event) {
    const d = drag.current
    if (!d) return
    const p = toMetres(event, d.matrix)
    const dx = p.x - d.from.x
    const dy = p.y - d.from.y
    const L = d.start
    const [what, side] = d.kind.split(":")
    let next = L

    if (what === "arena") {
      const width = L.width + (side.includes("e") ? 2 * dx : side.includes("w") ? -2 * dx : 0)
      const depth = L.depth + (side.includes("s") ? dy : 0)
      next = resizeArena(L, width, depth)
    } else if (what === "stage") {
      const width = L.stage.width + (side.includes("e") ? 2 * dx : side.includes("w") ? -2 * dx : 0)
      const depth = L.stage.depth + (side.includes("s") ? dy : 0)
      next = resizeStage(L, width, depth)
    } else if (what === "zone") {
      const zone = L.zones.find((item) => item.id === d.id)
      if (!zone) return
      if (side === "move") {
        next = moveZone(L, d.id, { x: zone.x + dx, y: zone.y + dy })
      } else {
        // move one or two edges; the opposite edges stay where they are
        let { x, y, w, h } = zone
        const right = zone.x + zone.w
        const bottom = zone.y + zone.h
        if (side.includes("e")) w = zone.w + dx
        if (side.includes("s")) h = zone.h + dy
        if (side.includes("w")) {
          x = Math.min(zone.x + dx, right - LIMITS.zone)
          w = right - x
        }
        if (side.includes("n")) {
          y = Math.min(zone.y + dy, bottom - LIMITS.zone)
          h = bottom - y
        }
        next = moveZone(L, d.id, { x, y, w, h })
      }
    }
    if (next !== layout) onChange(next)
  }

  function up() {
    drag.current = null
  }

  /* ----- keyboard ----- */

  function onZoneKey(event, zone) {
    const steps = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }
    const step = steps[event.key]
    if (!step) return
    event.preventDefault()
    const [sx, sy] = step
    const change = event.shiftKey
      ? { w: zone.w + sx * 0.5, h: zone.h + sy * 0.5 }
      : { x: zone.x + sx * 0.5, y: zone.y + sy * 0.5 }
    onChange(moveZone(layout, zone.id, change))
  }

  /* ----- drawing helpers ----- */

  // Invisible strips along the edges of a rectangle (and squares on its corners) to grab.
  // outside = true puts the strips just outside the border (used for the arena itself,
  // so areas touching the arena's edge can still be resized from the inside).
  function grips(kind, rect, sides, id, outside = false) {
    const { x, y, w, h } = rect
    const half = EDGE / 2
    const shapes = outside
      ? {
          s: [x, y + h, w, EDGE],
          w: [x - EDGE, y, EDGE, h],
          e: [x + w, y, EDGE, h],
          sw: [x - EDGE, y + h, EDGE, EDGE],
          se: [x + w, y + h, EDGE, EDGE],
        }
      : {
      n: [x + half, y - half, w - EDGE, EDGE],
      s: [x + half, y + h - half, w - EDGE, EDGE],
      w: [x - half, y + half, EDGE, h - EDGE],
      e: [x + w - half, y + half, EDGE, h - EDGE],
      nw: [x - half, y - half, EDGE, EDGE],
      ne: [x + w - half, y - half, EDGE, EDGE],
      sw: [x - half, y + h - half, EDGE, EDGE],
      se: [x + w - half, y + h - half, EDGE, EDGE],
        }
    return sides.map((side) => {
      const [gx, gy, gw, gh] = shapes[side]
      return (
        <rect
          key={`${kind}-${side}`}
          className="arena-editor__grip"
          data-drag={`${kind}:${side}`}
          data-id={id}
          x={gx}
          y={gy}
          width={Math.max(0.1, gw)}
          height={Math.max(0.1, gh)}
          style={{ cursor: CURSORS[side] }}
        />
      )
    })
  }

  const handleDot = (x, y, kind, side, label) => (
    <g key={`${kind}-${side}-dot`} className="arena-editor__handle" data-drag={`${kind}:${side}`} style={{ cursor: CURSORS[side] }}>
      <circle cx={x} cy={y} r={0.75} />
      {label && <title>{label}</title>}
    </g>
  )

  const totalTickets = tickets.reduce((sum, ticket) => sum + (Number(ticket.capacity) || 0), 0)

  return (
    <div className="arena-editor">
      <div className="arena-editor__sizes">
        <fieldset>
          <legend>Arena</legend>
          <label>
            Width
            <input
              type="number"
              min={LIMITS.arenaW[0]}
              max={LIMITS.arenaW[1]}
              step="0.5"
              value={layout.width}
              onChange={(event) => onChange(resizeArena(layout, Number(event.target.value) || 0, layout.depth))}
            />
            m
          </label>
          <label>
            Length
            <input
              type="number"
              min={LIMITS.arenaD[0]}
              max={LIMITS.arenaD[1]}
              step="0.5"
              value={layout.depth}
              onChange={(event) => onChange(resizeArena(layout, layout.width, Number(event.target.value) || 0))}
            />
            m
          </label>
        </fieldset>
        <fieldset>
          <legend>Stage</legend>
          <label>
            Width
            <input
              type="number"
              min={LIMITS.stageW[0]}
              step="0.5"
              value={layout.stage.width}
              onChange={(event) => onChange(resizeStage(layout, Number(event.target.value) || 0, layout.stage.depth))}
            />
            m
          </label>
          <label>
            Depth
            <input
              type="number"
              min={LIMITS.stageD[0]}
              step="0.5"
              value={layout.stage.depth}
              onChange={(event) => onChange(resizeStage(layout, layout.stage.width, Number(event.target.value) || 0))}
            />
            m
          </label>
        </fieldset>
      </div>

      <p className="arena-editor__help">
        <strong>Drag the edges</strong> of the arena, the stage or an area to resize them. <strong>Drag an area</strong>{" "}
        to move it. Keyboard: pick an area, then arrows move it and Shift + arrows resize it.
      </p>

      <div className="arena-editor__canvas">
        <svg
          ref={svgRef}
          viewBox={`${-M} ${-M} ${layout.width + 2 * M} ${layout.depth + 2 * M}`}
          onPointerDown={down}
          onPointerMove={move}
          onPointerUp={up}
          onPointerCancel={up}
          role="group"
          aria-label={`Arena ${fmt(layout.width)} by ${fmt(layout.depth)} metres, stage at the top`}
        >
          {/* arena floor */}
          <rect className="arena-editor__floor" x={0} y={0} width={layout.width} height={layout.depth} rx={0.6} />
          <line className="arena-editor__pit" x1={0} x2={layout.width} y1={top} y2={top} />

          {/* stage */}
          <rect
            className="arena-editor__stage"
            x={stageX}
            y={0}
            width={layout.stage.width}
            height={layout.stage.depth}
            rx={0.4}
          />
          <text className="arena-editor__stage-text" x={layout.width / 2} y={layout.stage.depth / 2}>
            STAGE {fmt(layout.stage.width)} × {fmt(layout.stage.depth)} m
          </text>

          {/* ticket areas */}
          {layout.zones.map((zone) => {
            const color = zoneColor(tickets, zone.key)
            const isSelected = zone.id === selectedId
            const small = Math.min(zone.w, zone.h) < 5
            return (
              <g key={zone.id} className={isSelected ? "arena-editor__zone is-selected" : "arena-editor__zone"}>
                <rect
                  className="arena-editor__zone-box"
                  data-drag="zone:move"
                  data-id={zone.id}
                  x={zone.x}
                  y={zone.y}
                  width={zone.w}
                  height={zone.h}
                  rx={0.3}
                  style={{ "--zone": color }}
                  tabIndex={0}
                  role="button"
                  aria-pressed={isSelected}
                  aria-label={`${areaName(zone)}: ${fmt(zone.w)} by ${fmt(zone.h)} metres. Arrows move it, Shift and arrows resize it.`}
                  onFocus={() => setSelected(zone.id)}
                  onKeyDown={(event) => onZoneKey(event, zone)}
                />
                <text className="arena-editor__zone-name" x={zone.x + zone.w / 2} y={zone.y + zone.h / 2 - (small ? 0 : 0.7)}>
                  {areaName(zone)}
                </text>
                {!small && (
                  <text className="arena-editor__zone-size" x={zone.x + zone.w / 2} y={zone.y + zone.h / 2 + 1.1}>
                    {fmt(zone.w)} × {fmt(zone.h)} m
                  </text>
                )}
                {grips(`zone`, zone, ["n", "s", "e", "w", "nw", "ne", "sw", "se"], zone.id)}
              </g>
            )
          })}

          {/* stage + arena grips go last so they are on top */}
          {grips("stage", { x: stageX, y: 0, w: layout.stage.width, h: layout.stage.depth }, ["s", "e", "w"])}
          {grips("arena", { x: 0, y: 0, w: layout.width, h: layout.depth }, ["s", "e", "w", "se", "sw"], undefined, true)}

          {handleDot(layout.width / 2, layout.stage.depth, "stage", "s", "Drag to change the stage depth")}
          {handleDot(stageX + layout.stage.width, layout.stage.depth / 2, "stage", "e", "Drag to change the stage width")}
          {handleDot(layout.width + EDGE / 2, layout.depth / 2, "arena", "e", "Drag to change the arena width")}
          {handleDot(layout.width / 2, layout.depth + EDGE / 2, "arena", "s", "Drag to change the arena length")}
          {handleDot(layout.width + EDGE / 2, layout.depth + EDGE / 2, "arena", "se", "Drag to change the arena size")}
        </svg>
      </div>

      <ul className="arena-editor__list">
        {tickets.map((ticket) => {
          const areas = layout.zones.filter((zone) => zone.key === ticket.key)
          const { area, fits } = categorySize(layout, ticket.key)
          const sold = capacityOf(ticket.key)
          const crowded = sold > fits
          return (
            <li key={ticket.key} className="arena-editor__group">
              <div className="arena-editor__group-head">
                <span className="arena-editor__dot" style={{ background: zoneColor(tickets, ticket.key) }} />
                <strong>{nameOf(ticket.key)}</strong>
                <span className={crowded ? "arena-editor__warn" : "arena-editor__ok"}>
                  {Math.round(area)} m² · {sold} tickets · fits ~{fits}
                  {crowded && " · too crowded"}
                </span>
                <button
                  type="button"
                  className="arena-editor__add"
                  onClick={() => {
                    const next = addArea(layout, ticket.key)
                    onChange(next)
                    setSelected(next.zones[next.zones.length - 1].id)
                  }}
                >
                  + Add area
                </button>
              </div>
              <div className="arena-editor__areas">
                {areas.map((zone) => (
                  <span key={zone.id} className="arena-editor__area">
                    <button
                      type="button"
                      className="arena-editor__item"
                      aria-pressed={zone.id === selectedId}
                      onClick={() => setSelected(zone.id)}
                    >
                      {areaName(zone)} · {fmt(zone.w)} × {fmt(zone.h)} m
                    </button>
                    {areas.length > 1 && (
                      <button
                        type="button"
                        className="arena-editor__remove"
                        aria-label={`Remove ${areaName(zone)}`}
                        onClick={() => onChange(removeArea(layout, zone.id))}
                      >
                        ×
                      </button>
                    )}
                  </span>
                ))}
              </div>
            </li>
          )
        })}
      </ul>

      {clash.length > 0 && (
        <p className="arena-editor__warn" role="status">
          These areas overlap: {clash.map(([a, b]) => `${areaNameById(a)} & ${areaNameById(b)}`).join(", ")}. Drag them apart.
        </p>
      )}
      <p className="arena-editor__note">
        Each ticket type can have several areas: use "+ Add area", then drag the new area anywhere. "Fits" counts{" "}
        {PEOPLE_PER_M2} people per m² (a comfortable standing crowd). {totalTickets.toLocaleString("en-GB")}{" "}
        tickets in total. The {PIT} m strip under the stage is the security pit.
      </p>

      <div className="arena-editor__tools">
        <button type="button" onClick={() => onChange(splitIntoBands(layout, tickets))}>
          Split the floor by price
        </button>
        <button type="button" className="arena-editor__preview-btn" aria-expanded={preview} onClick={() => setPreview(!preview)}>
          {preview ? "Hide 3D preview" : "Preview in 3D"}
        </button>
      </div>

      {preview && arena3d && (
        <div className="arena-editor__preview">
          <Suspense fallback={<div className="arena-view3d--loading">Loading 3D view…</div>}>
            <ArenaView3D
              className="arena-editor__view"
              arena={arena3d}
              title={title || "Your event"}
              selected={selectedId}
              mode={camera}
              onZoneClick={setSelected}
            />
          </Suspense>
          <div className="arena-editor__cams" role="group" aria-label="Camera">
            <button type="button" aria-pressed={camera === "map"} onClick={() => setCamera("map")}>
              Whole arena
            </button>
            <button type="button" aria-pressed={camera === "zone"} onClick={() => setCamera("zone")}>
              Stand in {selectedZone ? areaName(selectedZone) : "an area"}
            </button>
          </div>
        </div>
      )}
    </div>
  )
}

export default ArenaEditor
