import { lazy, Suspense, useState } from "react"
import { formatPrice } from "../../utils/format"
import "./ArenaEditor.css"
import "./ArenaPreview.css"

const ArenaView3D = lazy(() => import("./ArenaView3D"))

/**
 * Event page of a standing arena: the arena in 3D with its ticket areas.
 * Click an area (in 3D or in the list) to stand there and see the stage.
 * The tickets themselves are booked with the normal ticket counter below it.
 */
function ArenaPreview({ arena, title }) {
  const [selected, setSelected] = useState(arena.zones[0]?.key ?? null)
  const [mode, setMode] = useState("map")

  // "Golden Circle 2" when a ticket type has several areas
  const label = (zone) => {
    const same = arena.zones.filter((item) => item.categoryId === zone.categoryId)
    return same.length > 1 ? `${zone.name} ${same.indexOf(zone) + 1}` : zone.name
  }

  function standIn(key) {
    setSelected(key)
    setMode("zone")
  }

  return (
    <section className="arena-preview" aria-labelledby="arena-preview-title">
      <div className="arena-preview__head">
        <h2 id="arena-preview-title">The arena</h2>
        <p>Standing tickets: each ticket type has its own area(s) on the floor. Pick an area to see the stage from there.</p>
      </div>

      <div className="arena-preview__stage">
        <Suspense fallback={<div className="arena-view3d--loading">Loading 3D view…</div>}>
          <ArenaView3D arena={arena} title={title} selected={selected} mode={mode} onZoneClick={standIn} />
        </Suspense>
        <div className="arena-preview__cams" role="group" aria-label="Camera">
          <button type="button" aria-pressed={mode === "map"} onClick={() => setMode("map")}>
            Whole arena
          </button>
          <button type="button" aria-pressed={mode === "zone"} onClick={() => setMode("zone")}>
            View from area
          </button>
        </div>
      </div>

      <ul className="arena-preview__zones" aria-label="Areas">
        {arena.zones.map((zone) => (
          <li key={zone.key}>
            <button
              type="button"
              aria-pressed={zone.key === selected && mode === "zone"}
              onClick={() => standIn(zone.key)}
            >
              <span className="arena-preview__dot" style={{ background: zone.color }} aria-hidden="true" />
              <strong>{label(zone)}</strong>
              <span>{zone.price > 0 ? formatPrice(zone.price) : "Free"}</span>
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default ArenaPreview
