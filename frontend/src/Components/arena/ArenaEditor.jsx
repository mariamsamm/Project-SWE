import { lazy, Suspense, useEffect, useMemo, useRef, useState } from "react"
import { listArenaMaps } from "../../services/arenaService"
import {
  addArea,
  addObject,
  categorySize,
  duplicateItem,
  findItem,
  floorTop,
  fromArenaPayload,
  LIMITS,
  moveItem,
  OBJECT_TYPES,
  overlaps,
  pasteItem,
  pasteSize,
  PEOPLE_PER_M2,
  PIT,
  removeItem,
  renameItem,
  resizeArena,
  resizeRunway,
  resizeStage,
  setStageShape,
  setZoneShape,
  splitIntoBands,
  STAGE_SHAPES,
  syncZones,
  zoneColor,
} from "./arenaModel"
import "./ArenaEditor.css"

const ArenaView3D = lazy(() => import("./ArenaView3D"))

const M = 3 // margin around the arena in the drawing (metres), room for the handles
const EDGE = 0.9 // how thick the invisible "grab here to resize" strips are (metres)
const HISTORY = 60 // how many steps Undo remembers
const CURSORS = { n: "ns-resize", s: "ns-resize", e: "ew-resize", w: "ew-resize", ne: "nesw-resize", sw: "nesw-resize", nw: "nwse-resize", se: "nwse-resize" }
const fmt = (value) => (Number.isInteger(value) ? value : value.toFixed(1))
const isMac = typeof navigator !== "undefined" && /Mac|iPhone|iPad/.test(navigator.platform)
const MOD = isMac ? "⌘" : "Ctrl"

/** Outline of the stage seen from above (straight or with a rounded front). */
function stagePath(layout) {
  const { width: w, depth: d, shape } = layout.stage
  const x0 = (layout.width - w) / 2
  const x1 = x0 + w
  if (shape !== "round") return `M${x0} 0H${x1}V${d}H${x0}Z`
  const side = d * 0.6
  return `M${x0} 0H${x1}V${side}A${w / 2} ${d - side} 0 0 1 ${x0} ${side}Z`
}

/**
 * The organizer draws the standing arena seen from above, with the mouse:
 *   drag the arena's edges to change its size, the stage's edges to change the stage,
 *   drag an area or a venue object to move it, drag its edges or corners to resize it,
 *   double-click an area or object to give it its own name.
 * Keyboard: Ctrl+Z / Ctrl+Y undo and redo, Ctrl+C / Ctrl+V copy and paste, Ctrl+D duplicate,
 * Delete removes, F2 renames, arrows move (Shift + arrows resize).
 */
function ArenaEditor({ layout: stored, tickets, title, onChange }) {
  const layout = useMemo(() => syncZones(stored, tickets), [stored, tickets])
  const [selected, setSelected] = useState(null)
  const [editing, setEditing] = useState(null) // { id, value, left, top, width } while naming an area
  const [copied, setCopied] = useState(null) // { kind, item }
  const [history, setHistory] = useState({ past: [], future: [] })
  const [trace, setTrace] = useState(null) // floor-plan photo: { url, ratio, opacity } (only in this browser, never saved)
  const [pastArenas, setPastArenas] = useState([])
  const [preview, setPreview] = useState(false)
  const [camera, setCamera] = useState("map")
  const svgRef = useRef(null)
  const canvasRef = useRef(null)
  const drag = useRef(null)
  const lastPressed = useRef(null) // area / object under the last press (the drawing catches the double-click itself)

  const found = findItem(layout, selected)
  const selectedId = found ? selected : null
  const selectedZone = found?.kind === "zone" ? found.item : null
  const cameraZone = selectedZone ?? layout.zones[0]

  /* ----- names ----- */

  const nameOf = (key) => tickets.find((ticket) => ticket.key === key)?.name.trim() || "Unnamed"
  const capacityOf = (key) => Number(tickets.find((ticket) => ticket.key === key)?.capacity) || 0
  // own name if it has one, otherwise "Golden Circle 2" when a ticket type has several areas
  const defaultZoneName = (zone) => {
    const same = layout.zones.filter((item) => item.key === zone.key)
    return same.length > 1 ? `${nameOf(zone.key)} ${same.indexOf(zone) + 1}` : nameOf(zone.key)
  }
  const defaultObjectName = (object) => {
    const same = layout.objects.filter((item) => item.type === object.type)
    const name = OBJECT_TYPES[object.type].name
    return same.length > 1 ? `${name} ${same.indexOf(object) + 1}` : name
  }
  const defaultName = (id) => {
    const item = findItem(layout, id)
    if (!item) return ""
    return item.kind === "zone" ? defaultZoneName(item.item) : defaultObjectName(item.item)
  }
  const itemName = (id) => findItem(layout, id)?.item.label || defaultName(id)

  const clash = useMemo(() => overlaps(layout), [layout])
  const top = floorTop(layout)
  const stageX = (layout.width - layout.stage.width) / 2
  const runway = layout.stage.shape === "thrust" ? layout.stage.runway : null

  const arena3d = useMemo(
    () =>
      preview
        ? {
            ...layout,
            zones: layout.zones.map((zone) => ({
              ...zone,
              key: zone.id, // the 3D view picks areas, not ticket types
              name: zone.label || defaultZoneName(zone),
              label: "",
              color: zoneColor(tickets, zone.key),
              capacity: capacityOf(zone.key),
            })),
          }
        : null,
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [preview, layout, tickets]
  )

  /* ----- reuse an arena from another event (hidden when there is none, or the server doesn't have it yet) ----- */

  useEffect(() => {
    let alive = true
    listArenaMaps()
      .then((list) => alive && setPastArenas(Array.isArray(list) ? list.filter((item) => item?.layout?.zones) : []))
      .catch(() => alive && setPastArenas([]))
    return () => {
      alive = false
    }
  }, [])

  // forget the floor-plan photo when leaving the page
  const traceUrl = trace?.url
  useEffect(() => () => traceUrl && URL.revokeObjectURL(traceUrl), [traceUrl])

  /* ----- changes with undo / redo ----- */

  function commit(next) {
    if (next === layout) return
    setHistory((h) => ({ past: [...h.past, layout].slice(-HISTORY), future: [] }))
    onChange(next)
  }

  function undo() {
    if (!history.past.length) return
    const previous = history.past[history.past.length - 1]
    setHistory({ past: history.past.slice(0, -1), future: [layout, ...history.future] })
    onChange(previous)
  }

  function redo() {
    if (!history.future.length) return
    const [next, ...rest] = history.future
    setHistory({ past: [...history.past, layout].slice(-HISTORY), future: rest })
    onChange(next)
  }

  /* ----- copy / paste / duplicate / delete / rename ----- */

  function copy() {
    if (found) setCopied({ kind: found.kind, item: found.item })
  }

  function paste() {
    const { layout: next, id } = pasteItem(layout, copied)
    if (!id) return
    commit(next)
    setSelected(id)
    setCopied({ ...copied, item: findItem(next, id).item }) // pasting again puts the next copy a bit further
  }

  function duplicate() {
    const { layout: next, id } = duplicateItem(layout, selectedId)
    if (!id) return
    commit(next)
    setSelected(id)
  }

  function remove() {
    if (!selectedId) return
    const next = removeItem(layout, selectedId)
    if (next !== layout) {
      commit(next)
      setSelected(null)
    }
  }

  const canRemove = found && (found.kind === "object" || layout.zones.filter((zone) => zone.key === found.item.key).length > 1)

  function startRename(id) {
    const box = svgRef.current?.querySelector(`[data-id="${id}"][data-drag$=":move"]`)
    if (!box) return
    const r = box.getBoundingClientRect()
    const host = canvasRef.current.getBoundingClientRect()
    setSelected(id)
    setEditing({
      id,
      value: itemName(id),
      left: r.left - host.left + r.width / 2,
      top: r.top - host.top + r.height / 2,
      width: Math.max(150, Math.min(260, r.width)),
    })
  }

  function finishRename(save) {
    if (!editing) return
    if (save) {
      const value = editing.value.trim()
      commit(renameItem(layout, editing.id, value === defaultName(editing.id) ? "" : value))
    }
    setEditing(null)
    svgRef.current?.focus({ preventScroll: true })
  }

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
    if (event.button !== undefined && event.button !== 0) return
    svgRef.current.focus({ preventScroll: true })
    const handle = event.target.closest("[data-drag]")
    lastPressed.current = handle?.dataset.drag.endsWith(":move") ? handle.dataset.id : null
    if (!handle) {
      setSelected(null)
      return
    }
    event.preventDefault()
    const { drag: kind, id } = handle.dataset
    if (id) setSelected(id)
    const matrix = svgRef.current.getScreenCTM().inverse()
    drag.current = { kind, id, matrix, from: toMetres(event, matrix), start: layout, last: layout }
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
    const sideways = side.includes("e") ? 2 * dx : side.includes("w") ? -2 * dx : 0
    let next = L

    if (what === "arena") {
      next = resizeArena(L, L.width + sideways, L.depth + (side.includes("s") ? dy : 0))
    } else if (what === "stage") {
      next = resizeStage(L, L.stage.width + sideways, L.stage.depth + (side.includes("s") ? dy : 0))
    } else if (what === "runway") {
      const { width, length } = L.stage.runway
      next = resizeRunway(L, width + sideways, length + (side.includes("s") ? dy : 0))
    } else {
      const item = findItem(L, d.id)?.item
      if (!item) return
      const min = what === "zone" ? LIMITS.zone : LIMITS.object
      if (side === "move") {
        next = moveItem(L, d.id, { x: item.x + dx, y: item.y + dy })
      } else {
        // move one or two edges; the opposite edges stay where they are
        let { x, y, w, h } = item
        const right = item.x + item.w
        const bottom = item.y + item.h
        if (side.includes("e")) w = item.w + dx
        if (side.includes("s")) h = item.h + dy
        if (side.includes("w")) {
          x = Math.min(item.x + dx, right - min)
          w = right - x
        }
        if (side.includes("n")) {
          y = Math.min(item.y + dy, bottom - min)
          h = bottom - y
        }
        next = moveItem(L, d.id, { x, y, w, h })
      }
    }
    if (JSON.stringify(next) !== JSON.stringify(d.last)) {
      d.last = next
      onChange(next)
    }
  }

  function up() {
    const d = drag.current
    drag.current = null
    // one whole drag = one Undo step
    if (d && d.last !== d.start) setHistory((h) => ({ past: [...h.past, d.start].slice(-HISTORY), future: [] }))
  }

  /* ----- keyboard (anywhere in the editor except in text boxes) ----- */

  function onKey(event) {
    if (editing || event.target.closest("input, select, textarea")) return
    const mod = event.ctrlKey || event.metaKey
    const key = event.key.toLowerCase()
    const done = () => event.preventDefault()

    if (mod && key === "z") return done(), event.shiftKey ? redo() : undo()
    if (mod && key === "y") return done(), redo()
    if (mod && key === "v") return done(), paste()
    if (!found) return
    if (mod && key === "c") return done(), copy()
    if (mod && key === "d") return done(), duplicate()

    // the rest only when the drawing itself has focus (so Enter / arrows still work on buttons)
    if (!event.target.closest("svg")) return
    if (key === "delete" || key === "backspace") return done(), remove()
    if (key === "f2" || key === "enter") return done(), startRename(selectedId)
    const steps = { arrowleft: [-1, 0], arrowright: [1, 0], arrowup: [0, -1], arrowdown: [0, 1] }
    const step = steps[key]
    if (!step) return
    done()
    const [sx, sy] = step
    const item = found.item
    const change = event.shiftKey ? { w: item.w + sx * 0.5, h: item.h + sy * 0.5 } : { x: item.x + sx * 0.5, y: item.y + sy * 0.5 }
    commit(moveItem(layout, selectedId, change))
  }

  /* ----- floor-plan photo to trace over ----- */

  function pickPhoto(event) {
    const file = event.target.files?.[0]
    event.target.value = ""
    if (!file || !file.type.startsWith("image/")) return
    const url = URL.createObjectURL(file)
    const image = new Image()
    image.onload = () => setTrace({ url, ratio: image.naturalHeight / image.naturalWidth, opacity: 0.5 })
    image.onerror = () => URL.revokeObjectURL(url)
    image.src = url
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

  const shared = (id, label) => ({
    "data-id": id,
    tabIndex: -1,
    role: "button",
    "aria-pressed": id === selectedId,
    "aria-label": label,
  })

  const totalTickets = tickets.reduce((sum, ticket) => sum + (Number(ticket.capacity) || 0), 0)
  const numberInput = (value, min, onValue) => (
    <input type="number" min={min} step="0.5" value={value} onChange={(event) => onValue(Number(event.target.value) || 0)} />
  )

  return (
    <div className="arena-editor" onKeyDown={onKey}>
      <div className="arena-editor__sizes">
        <fieldset>
          <legend>Arena</legend>
          <label>
            Width {numberInput(layout.width, LIMITS.arenaW[0], (v) => commit(resizeArena(layout, v, layout.depth)))} m
          </label>
          <label>
            Length {numberInput(layout.depth, LIMITS.arenaD[0], (v) => commit(resizeArena(layout, layout.width, v)))} m
          </label>
        </fieldset>
        <fieldset>
          <legend>Stage</legend>
          <label>
            Shape
            <select value={layout.stage.shape} onChange={(event) => commit(setStageShape(layout, event.target.value))}>
              {STAGE_SHAPES.map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          <label>
            Width {numberInput(layout.stage.width, LIMITS.stageW[0], (v) => commit(resizeStage(layout, v, layout.stage.depth)))} m
          </label>
          <label>
            Depth {numberInput(layout.stage.depth, LIMITS.stageD[0], (v) => commit(resizeStage(layout, layout.stage.width, v)))} m
          </label>
          {runway && (
            <>
              <label>
                Runway {numberInput(runway.length, 2, (v) => commit(resizeRunway(layout, runway.width, v)))} m long
              </label>
              <label>
                {numberInput(runway.width, 2, (v) => commit(resizeRunway(layout, v, runway.length)))} m wide
              </label>
            </>
          )}
        </fieldset>
      </div>

      <p className="arena-editor__help">
        <strong>Drag the edges</strong> of the arena, the stage or an area to resize them, <strong>drag an area</strong> to
        move it, and <strong>double-click</strong> an area to name it. {MOD}+Z undo · {MOD}+Y redo · {MOD}+C / {MOD}+V copy
        and paste · {MOD}+D duplicate · Delete removes · arrows move (Shift + arrows resize).
      </p>

      <div className="arena-editor__toolbar" role="toolbar" aria-label="Arena tools">
        <div className="arena-editor__group-btns">
          <button type="button" onClick={undo} disabled={!history.past.length} title={`Undo (${MOD}+Z)`}>
            ↶ Undo
          </button>
          <button type="button" onClick={redo} disabled={!history.future.length} title={`Redo (${MOD}+Y)`}>
            ↷ Redo
          </button>
        </div>
        <div className="arena-editor__group-btns" aria-label="Add a venue object">
          <span className="arena-editor__label">Add</span>
          {Object.entries(OBJECT_TYPES).map(([type, kind]) => (
            <button
              key={type}
              type="button"
              className={`arena-editor__obj-btn is-${type}`}
              onClick={() => {
                const next = addObject(layout, type)
                commit(next)
                setSelected(next.objects[next.objects.length - 1].id)
              }}
            >
              + {kind.name}
            </button>
          ))}
        </div>
      </div>

      {/* always there (so the drawing doesn't jump when something gets selected) */}
      <div className="arena-editor__selection" role="group" aria-label="Selected area or object">
        {found ? (
          <>
            <strong>{itemName(selectedId)}</strong>
            <span className="arena-editor__muted">
              {fmt(found.item.w)} × {fmt(found.item.h)} m
            </span>
            <button type="button" onClick={() => startRename(selectedId)}>
              Rename
            </button>
            {selectedZone && (
              <button
                type="button"
                onClick={() => commit(setZoneShape(layout, selectedId, selectedZone.shape === "ellipse" ? "rect" : "ellipse"))}
              >
                {selectedZone.shape === "ellipse" ? "Make square" : "Make round"}
              </button>
            )}
            <button type="button" onClick={copy} title={`Copy (${MOD}+C)`}>
              Copy
            </button>
            {copied && copied.item.id !== selectedId && (
              <button type="button" onClick={() => commit(pasteSize(layout, selectedId, copied))} title="Same width and length as the copied one">
                Paste size ({fmt(copied.item.w)} × {fmt(copied.item.h)} m)
              </button>
            )}
            <button type="button" onClick={duplicate} title={`Duplicate (${MOD}+D)`}>
              Duplicate
            </button>
            {canRemove && (
              <button type="button" className="arena-editor__danger" onClick={remove}>
                Delete
              </button>
            )}
          </>
        ) : (
          <span className="arena-editor__muted">Click an area or object to select it.</span>
        )}
        {copied && (
          <button type="button" onClick={paste} title={`Paste a copy (${MOD}+V)`}>
            Paste {copied.item.label || (copied.kind === "zone" ? nameOf(copied.item.key) : OBJECT_TYPES[copied.item.type].name)}
          </button>
        )}
      </div>

      <div className="arena-editor__canvas" ref={canvasRef}>
        <svg
          ref={svgRef}
          tabIndex={0}
          viewBox={`${-M} ${-M} ${layout.width + 2 * M} ${layout.depth + 2 * M}`}
          onPointerDown={down}
          onPointerMove={move}
          onPointerUp={up}
          onPointerCancel={up}
          onDoubleClick={() => lastPressed.current && startRename(lastPressed.current)}
          role="group"
          aria-label={`Arena ${fmt(layout.width)} by ${fmt(layout.depth)} metres, stage at the top. Tab to the list below to pick an area, then use the keyboard here.`}
        >
          {/* arena floor */}
          <rect className="arena-editor__floor" x={0} y={0} width={layout.width} height={layout.depth} rx={0.6} />
          {trace && (
            <image
              href={trace.url}
              x={0}
              y={0}
              width={layout.width}
              height={layout.depth}
              preserveAspectRatio="none"
              opacity={trace.opacity}
              pointerEvents="none"
            />
          )}
          <line className="arena-editor__pit" x1={0} x2={layout.width} y1={top} y2={top} />

          {/* stage (and runway) */}
          {runway && (
            <rect
              className="arena-editor__stage"
              x={(layout.width - runway.width) / 2}
              y={layout.stage.depth - 0.2}
              width={runway.width}
              height={runway.length + 0.2}
              rx={0.3}
            />
          )}
          <path className="arena-editor__stage" d={stagePath(layout)} />
          <text className="arena-editor__stage-text" x={layout.width / 2} y={layout.stage.depth / 2}>
            STAGE {fmt(layout.stage.width)} × {fmt(layout.stage.depth)} m
          </text>

          {/* ticket areas */}
          {layout.zones.map((zone) => {
            const color = zoneColor(tickets, zone.key)
            const isSelected = zone.id === selectedId
            const small = Math.min(zone.w, zone.h) < 5
            const name = zone.label || defaultZoneName(zone)
            const props = {
              ...shared(zone.id, `${name}: ${fmt(zone.w)} by ${fmt(zone.h)} metres`),
              className: "arena-editor__zone-box",
              "data-drag": "zone:move",
              style: { "--zone": color },
            }
            return (
              <g key={zone.id} className={isSelected ? "arena-editor__zone is-selected" : "arena-editor__zone"}>
                {zone.shape === "ellipse" ? (
                  <ellipse {...props} cx={zone.x + zone.w / 2} cy={zone.y + zone.h / 2} rx={zone.w / 2} ry={zone.h / 2} />
                ) : (
                  <rect {...props} x={zone.x} y={zone.y} width={zone.w} height={zone.h} rx={0.3} />
                )}
                {isSelected && zone.shape === "ellipse" && (
                  <rect className="arena-editor__bounds" x={zone.x} y={zone.y} width={zone.w} height={zone.h} />
                )}
                <text className="arena-editor__zone-name" x={zone.x + zone.w / 2} y={zone.y + zone.h / 2 - (small ? 0 : 0.7)}>
                  {name}
                </text>
                {!small && (
                  <text className="arena-editor__zone-size" x={zone.x + zone.w / 2} y={zone.y + zone.h / 2 + 1.1}>
                    {fmt(zone.w)} × {fmt(zone.h)} m
                  </text>
                )}
                {grips("zone", zone, ["n", "s", "e", "w", "nw", "ne", "sw", "se"], zone.id)}
              </g>
            )
          })}

          {/* venue objects: bar, toilets, entrance, exit, merch, first aid */}
          {layout.objects.map((object) => {
            const isSelected = object.id === selectedId
            const name = object.label || defaultObjectName(object)
            return (
              <g key={object.id} className={`arena-editor__object is-${object.type}${isSelected ? " is-selected" : ""}`}>
                <rect
                  {...shared(object.id, `${name}: ${fmt(object.w)} by ${fmt(object.h)} metres`)}
                  className="arena-editor__object-box"
                  data-drag="object:move"
                  x={object.x}
                  y={object.y}
                  width={object.w}
                  height={object.h}
                  rx={0.25}
                />
                <text
                  className="arena-editor__object-name"
                  x={object.x + object.w / 2}
                  y={object.y + object.h / 2}
                  style={{ fontSize: `${Math.max(0.55, Math.min(1.1, object.h * 0.45, (object.w / name.length) * 1.6))}px` }}
                >
                  {name}
                </text>
                {isSelected && grips("object", object, ["n", "s", "e", "w", "nw", "ne", "sw", "se"], object.id)}
              </g>
            )
          })}

          {/* stage + arena grips go last so they are on top */}
          {grips("stage", { x: stageX, y: 0, w: layout.stage.width, h: layout.stage.depth }, ["s", "e", "w"])}
          {grips("arena", { x: 0, y: 0, w: layout.width, h: layout.depth }, ["s", "e", "w", "se", "sw"], undefined, true)}

          {handleDot(layout.width / 2 + (runway ? runway.width / 2 + 1.2 : 0), layout.stage.depth, "stage", "s", "Drag to change the stage depth")}
          {handleDot(stageX + layout.stage.width, layout.stage.depth / 2, "stage", "e", "Drag to change the stage width")}
          {runway && handleDot(layout.width / 2, layout.stage.depth + runway.length, "runway", "s", "Drag to change the runway length")}
          {runway &&
            handleDot((layout.width + runway.width) / 2, layout.stage.depth + runway.length / 2, "runway", "e", "Drag to change the runway width")}
          {handleDot(layout.width + EDGE / 2, layout.depth / 2, "arena", "e", "Drag to change the arena width")}
          {handleDot(layout.width / 2, layout.depth + EDGE / 2, "arena", "s", "Drag to change the arena length")}
          {handleDot(layout.width + EDGE / 2, layout.depth + EDGE / 2, "arena", "se", "Drag to change the arena size")}
        </svg>

        {editing && (
          <input
            className="arena-editor__rename"
            style={{ left: editing.left, top: editing.top, width: editing.width }}
            aria-label="Area name"
            maxLength={40}
            autoFocus
            onFocus={(event) => event.target.select()}
            value={editing.value}
            onChange={(event) => setEditing({ ...editing, value: event.target.value })}
            onKeyDown={(event) => {
              if (event.key === "Enter") finishRename(true)
              if (event.key === "Escape") finishRename(false)
              event.stopPropagation()
            }}
            onBlur={() => finishRename(true)}
          />
        )}
      </div>

      <div className="arena-editor__extras">
        <div className="arena-editor__trace">
          <label className="arena-editor__file">
            {trace ? "Change floor plan photo" : "Upload a floor plan photo to trace over"}
            <input type="file" accept="image/*" onChange={pickPhoto} />
          </label>
          {trace && (
            <>
              <label>
                Visible
                <input
                  type="range"
                  min="0.1"
                  max="0.9"
                  step="0.05"
                  value={trace.opacity}
                  onChange={(event) => setTrace({ ...trace, opacity: Number(event.target.value) })}
                />
              </label>
              <button
                type="button"
                onClick={() => commit(resizeArena(layout, layout.width, layout.width * trace.ratio))}
                title="Change the arena length so the photo isn't stretched"
              >
                Match the photo's shape
              </button>
              <button type="button" onClick={() => setTrace(null)}>
                Remove photo
              </button>
            </>
          )}
        </div>
        {pastArenas.length > 0 && (
          <label className="arena-editor__reuse">
            Reuse an arena from
            <select
              value=""
              onChange={(event) => {
                const chosen = pastArenas.find((item) => String(item.eventId) === event.target.value)
                if (chosen) commit(fromArenaPayload({ layout: chosen.layout }, tickets))
              }}
            >
              <option value="">another event…</option>
              {pastArenas.map((item) => (
                <option key={item.eventId} value={item.eventId}>
                  {item.eventName}
                  {item.startDateTime ? ` (${new Date(item.startDateTime).toLocaleDateString("en-GB")})` : ""}
                </option>
              ))}
            </select>
          </label>
        )}
      </div>
      {trace && (
        <p className="arena-editor__note">
          The photo is only shown here to help you draw (it isn't saved). It is stretched over the arena, so set the arena
          to the real size first.
        </p>
      )}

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
                    commit(next)
                    setSelected(next.zones[next.zones.length - 1].id)
                  }}
                >
                  + Add area
                </button>
              </div>
              <div className="arena-editor__areas">
                {areas.map((zone) => (
                  <button
                    key={zone.id}
                    type="button"
                    className="arena-editor__item"
                    aria-pressed={zone.id === selectedId}
                    onClick={() => setSelected(zone.id)}
                    onDoubleClick={() => startRename(zone.id)}
                  >
                    {zone.shape === "ellipse" ? "◯ " : ""}
                    {zone.label || defaultZoneName(zone)} · {fmt(zone.w)} × {fmt(zone.h)} m
                  </button>
                ))}
              </div>
            </li>
          )
        })}
        {layout.objects.length > 0 && (
          <li className="arena-editor__group">
            <div className="arena-editor__group-head">
              <strong>Venue objects</strong>
              <span className="arena-editor__ok">shown to buyers in 3D</span>
            </div>
            <div className="arena-editor__areas">
              {layout.objects.map((object) => (
                <button
                  key={object.id}
                  type="button"
                  className="arena-editor__item"
                  aria-pressed={object.id === selectedId}
                  onClick={() => setSelected(object.id)}
                  onDoubleClick={() => startRename(object.id)}
                >
                  {object.label || defaultObjectName(object)}
                </button>
              ))}
            </div>
          </li>
        )}
      </ul>

      {clash.length > 0 && (
        <p className="arena-editor__warn" role="status">
          These areas overlap: {clash.map(([a, b]) => `${itemName(a)} & ${itemName(b)}`).join(", ")}. Drag them apart.
        </p>
      )}
      <p className="arena-editor__note">
        "Fits" counts {PEOPLE_PER_M2} people per m² (a comfortable standing crowd). {totalTickets.toLocaleString("en-GB")}{" "}
        tickets in total. The {PIT} m strip under the stage is the security pit.
      </p>

      <div className="arena-editor__tools">
        <button type="button" onClick={() => commit(splitIntoBands(layout, tickets))}>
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
              selected={cameraZone?.id}
              mode={camera}
              onZoneClick={setSelected}
            />
          </Suspense>
          <div className="arena-editor__cams" role="group" aria-label="Camera">
            <button type="button" aria-pressed={camera === "map"} onClick={() => setCamera("map")}>
              Whole arena
            </button>
            <button type="button" aria-pressed={camera === "zone"} onClick={() => setCamera("zone")}>
              Stand in {cameraZone ? cameraZone.label || defaultZoneName(cameraZone) : "an area"}
            </button>
          </div>
        </div>
      )}
    </div>
  )
}

export default ArenaEditor
