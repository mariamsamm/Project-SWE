import { useEffect, useRef } from "react"
import ArenaScene from "../venue3d/ArenaScene"

/**
 * 3D standing arena.
 * arena: { width, depth, stage: { width, depth, shape, runway }, zones: [{ key, name, label, shape, color, capacity, x, y, w, h }], objects }
 * mode "map": the whole arena from above. mode "zone": standing in `selected` looking at the stage.
 */
function ArenaView3D({ arena, selected, mode = "map", onZoneClick, onZoneHover, className = "" }) {
  const hostRef = useRef(null)
  const sceneRef = useRef(null)
  const handlers = useRef({ onZoneClick, onZoneHover })
  useEffect(() => {
    handlers.current = { onZoneClick, onZoneHover }
  })

  useEffect(() => {
    const scene = new ArenaScene(hostRef.current, {
      onZoneClick: (key) => handlers.current.onZoneClick?.(key),
      onZoneHover: (key) => handlers.current.onZoneHover?.(key),
    })
    sceneRef.current = scene
    return () => {
      scene.dispose()
      sceneRef.current = null
    }
  }, [])

  useEffect(() => {
    sceneRef.current?.setLayout(arena)
  }, [arena])

  useEffect(() => {
    sceneRef.current?.setSelected(selected)
  }, [selected])

  useEffect(() => {
    sceneRef.current?.setMode(mode)
  }, [mode])

  const zone = arena.zones.find((item) => item.key === selected)
  return (
    <div
      ref={hostRef}
      className={`arena-view3d ${className}`}
      role="img"
      aria-label={
        mode === "zone" && zone
          ? `3D view of the stage from the ${zone.name} area`
          : "3D view of the standing arena. Use the area buttons to choose an area with the keyboard."
      }
    />
  )
}

export default ArenaView3D
